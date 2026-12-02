package com.bgaudio.recorder

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.media.projection.MediaProjection
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

class AudioRecordingEngine(
    private val context: Context,
    private val mode: RecordingMode,
    private val mediaProjection: MediaProjection?,
    private val autoPauseOnSilence: Boolean = false,
    private val onSignalChanged: (Boolean) -> Unit = {},
    private val onAutoPauseChanged: (Boolean) -> Unit = {},
    private val onError: (String) -> Unit,
    private val onStopped: () -> Unit
) {
    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_COUNT = 1
        private const val BIT_RATE = 192_000
        private const val CHUNK_SHORTS = 1024
        private const val CODEC_TIMEOUT_US = 10_000L
        private const val SILENCE_THRESHOLD = 120
        private const val SILENCE_CHUNKS_TO_PAUSE = 130 // ~3 seconds at 44.1kHz / 1024
    }

    private val isRecording = AtomicBoolean(false)
    private val isManuallyPaused = AtomicBoolean(false)
    private val isAutoPaused = AtomicBoolean(false)
    private val isMicMuted = AtomicBoolean(false)

    private var workerThread: Thread? = null
    private var micThread: Thread? = null
    private var internalThread: Thread? = null

    private var micRecord: AudioRecord? = null
    private var internalRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null

    private val pcmByteBuffer = ByteBuffer.allocate(CHUNK_SHORTS * 2).order(ByteOrder.LITTLE_ENDIAN)

    @Volatile
    private var lastSignalActive = false
    private var silentChunkCount = 0

    fun start() {
        if (!isRecording.compareAndSet(false, true)) return
        isManuallyPaused.set(false)
        isAutoPaused.set(false)
        silentChunkCount = 0

        workerThread = Thread({
            runRecordingSession()
        }, "AudioEncoderThread").apply { start() }
    }

    fun pause() {
        isManuallyPaused.set(true)
        if (isAutoPaused.compareAndSet(true, false)) {
            onAutoPauseChanged(false)
        }
    }

    fun resume() {
        isManuallyPaused.set(false)
        isAutoPaused.set(false)
        silentChunkCount = 0
    }

    fun setMicMuted(muted: Boolean) {
        isMicMuted.set(muted)
    }

    fun stop() {
        isManuallyPaused.set(false)
        isAutoPaused.set(false)
        isRecording.set(false)
    }

    @SuppressLint("MissingPermission")
    private fun createMicRecord(minBufferBytes: Int): AudioRecord {
        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBufferBytes
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            throw IllegalStateException("Microphone AudioRecord failed to initialize")
        }
        val sessionId = record.audioSessionId
        if (NoiseSuppressor.isAvailable()) {
            noiseSuppressor = runCatching {
                NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }.getOrNull()
        }
        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = runCatching {
                AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }.getOrNull()
        }
        return record
    }

    @SuppressLint("MissingPermission")
    private fun createInternalRecord(minBufferBytes: Int): AudioRecord {
        val projection = mediaProjection
            ?: throw IllegalStateException("MediaProjection is required for internal audio")

        val captureConfig = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()

        return AudioRecord.Builder()
            .setAudioFormat(format)
            .setBufferSizeInBytes(minBufferBytes)
            .setAudioPlaybackCaptureConfig(captureConfig)
            .build().also {
                if (it.state != AudioRecord.STATE_INITIALIZED) {
                    it.release()
                    throw IllegalStateException("Internal AudioRecord failed to initialize")
                }
            }
    }

    private fun runRecordingSession() {
        var pending: PendingRecording? = null
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var wroteAudioData = false

        val micQueue = ArrayBlockingQueue<ShortArray>(32)
        val internalQueue = ArrayBlockingQueue<ShortArray>(32)

        try {
            val minBuffer = maxOf(
                AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ) * 2,
                CHUNK_SHORTS * 8
            )

            if (mode == RecordingMode.MIC_ONLY || mode == RecordingMode.BOTH) {
                micRecord = createMicRecord(minBuffer)
            }
            if (mode == RecordingMode.INTERNAL_ONLY || mode == RecordingMode.BOTH) {
                internalRecord = createInternalRecord(minBuffer)
            }

            pending = MediaStoreAudioHelper.createPendingRecording(context)

            val mediaFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                SAMPLE_RATE,
                CHANNEL_COUNT
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, CHUNK_SHORTS * 4)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(mediaFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            muxer = MediaMuxer(pending.pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            micRecord?.let { record ->
                record.startRecording()
                micThread = startReaderThread("MicReader", record, micQueue, isInternal = false)
            }
            internalRecord?.let { record ->
                record.startRecording()
                internalThread = startReaderThread("InternalReader", record, internalQueue, isInternal = true)
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var totalSamples = 0L

            while (isRecording.get()) {
                if (isManuallyPaused.get() || isAutoPaused.get()) {
                    micQueue.clear()
                    internalQueue.clear()
                    updateSignalState(false)
                    Thread.sleep(25)
                    continue
                }
                val pcmChunk = nextPcmChunk(micQueue, internalQueue) ?: continue
                updateSignalState(hasAudioSignal(pcmChunk))

                feedCodecInput(codec, pcmChunk, totalSamples)
                totalSamples += pcmChunk.size

                val result = drainCodecOutput(codec, muxer, bufferInfo, trackIndex, muxerStarted, endOfStream = false)
                trackIndex = result.first
                muxerStarted = result.second
                if (result.third) wroteAudioData = true
            }

            signalEndOfStream(codec, totalSamples)
            val finalResult = drainCodecOutput(codec, muxer, bufferInfo, trackIndex, muxerStarted, endOfStream = true)
            muxerStarted = finalResult.second
            if (finalResult.third) wroteAudioData = true
        } catch (t: Throwable) {
            onError(t.message ?: "Recording failed")
        } finally {
            isRecording.set(false)
            updateSignalState(false)
            runCatching { micRecord?.stop() }
            runCatching { internalRecord?.stop() }
            runCatching { micThread?.join(500) }
            runCatching { internalThread?.join(500) }
            runCatching { noiseSuppressor?.release() }
            runCatching { echoCanceler?.release() }
            runCatching { micRecord?.release() }
            runCatching { internalRecord?.release() }
            noiseSuppressor = null
            echoCanceler = null
            micRecord = null
            internalRecord = null

            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { pending?.pfd?.close() }

            pending?.let {
                if (muxerStarted && wroteAudioData) {
                    MediaStoreAudioHelper.finalizeRecording(context, it.uri)
                } else {
                    MediaStoreAudioHelper.deletePendingRecording(context, it.uri)
                }
            }
            onStopped()
        }
    }

    private fun startReaderThread(
        name: String,
        record: AudioRecord,
        queue: ArrayBlockingQueue<ShortArray>,
        isInternal: Boolean
    ): Thread {
        return Thread({
            val chunk = ShortArray(CHUNK_SHORTS)
            while (isRecording.get()) {
                var offset = 0
                while (offset < CHUNK_SHORTS && isRecording.get()) {
                    val read = record.read(chunk, offset, CHUNK_SHORTS - offset)
                    if (read > 0) {
                        offset += read
                    } else {
                        break
                    }
                }
                if (offset == CHUNK_SHORTS) {
                    if (autoPauseOnSilence && !isManuallyPaused.get()) {
                        val shouldTrack = isInternal || mode == RecordingMode.MIC_ONLY
                        if (shouldTrack) {
                            handleAutoPause(hasAudioSignal(chunk))
                        }
                    }

                    if (!isManuallyPaused.get() && !isAutoPaused.get()) {
                        val copy = chunk.copyOf()
                        if (!queue.offer(copy)) {
                            queue.poll()
                            queue.offer(copy)
                        }
                    }
                }
            }
        }, name).apply { start() }
    }

    private fun handleAutoPause(hasSignal: Boolean) {
        if (hasSignal) {
            silentChunkCount = 0
            if (isAutoPaused.compareAndSet(true, false)) {
                onAutoPauseChanged(false)
            }
        } else {
            silentChunkCount++
            if (silentChunkCount >= SILENCE_CHUNKS_TO_PAUSE && isAutoPaused.compareAndSet(false, true)) {
                onAutoPauseChanged(true)
            }
        }
    }

    private fun hasAudioSignal(samples: ShortArray): Boolean {
        for (i in samples.indices step 8) {
            if (abs(samples[i].toInt()) > SILENCE_THRESHOLD) return true
        }
        return false
    }

    private fun updateSignalState(active: Boolean) {
        if (lastSignalActive != active) {
            lastSignalActive = active
            onSignalChanged(active)
        }
    }

    private fun nextPcmChunk(
        micQueue: ArrayBlockingQueue<ShortArray>,
        internalQueue: ArrayBlockingQueue<ShortArray>
    ): ShortArray? {
        return when (mode) {
            RecordingMode.MIC_ONLY -> {
                val mic = micQueue.poll(50, TimeUnit.MILLISECONDS) ?: return null
                if (isMicMuted.get()) ShortArray(CHUNK_SHORTS) else mic
            }
            RecordingMode.INTERNAL_ONLY -> internalQueue.poll(50, TimeUnit.MILLISECONDS)
            RecordingMode.BOTH -> {
                while (micQueue.size > 6) micQueue.poll()
                while (internalQueue.size > 6) internalQueue.poll()

                val mic = micQueue.poll(50, TimeUnit.MILLISECONDS) ?: return null
                val internal = internalQueue.poll(25, TimeUnit.MILLISECONDS)
                when {
                    isMicMuted.get() && internal != null -> internal
                    isMicMuted.get() -> ShortArray(CHUNK_SHORTS)
                    internal == null -> mic
                    else -> mixAndClamp(mic, internal)
                }
            }
        }
    }

    private fun mixAndClamp(mic: ShortArray, internal: ShortArray): ShortArray {
        val out = ShortArray(CHUNK_SHORTS)
        for (i in 0 until CHUNK_SHORTS) {
            val mixed = mic[i].toInt() + internal[i].toInt()
            out[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun feedCodecInput(codec: MediaCodec, samples: ShortArray, totalSamples: Long) {
        val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
        if (inputIndex < 0) return

        val inputBuffer = codec.getInputBuffer(inputIndex) ?: return
        inputBuffer.clear()
        pcmByteBuffer.clear()
        pcmByteBuffer.asShortBuffer().put(samples)
        val byteCount = samples.size * 2
        inputBuffer.put(pcmByteBuffer.array(), 0, byteCount)

        val ptsUs = totalSamples * 1_000_000L / SAMPLE_RATE
        codec.queueInputBuffer(inputIndex, 0, byteCount, ptsUs, 0)
    }

    private fun signalEndOfStream(codec: MediaCodec, totalSamples: Long) {
        val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
        if (inputIndex >= 0) {
            val ptsUs = totalSamples * 1_000_000L / SAMPLE_RATE
            codec.queueInputBuffer(inputIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        }
    }

    private fun drainCodecOutput(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        currentTrackIndex: Int,
        currentMuxerStarted: Boolean,
        endOfStream: Boolean
    ): Triple<Int, Boolean, Boolean> {
        var trackIndex = currentTrackIndex
        var muxerStarted = currentMuxerStarted
        var wroteSample = false

        while (true) {
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outputIndex)
                    if (encodedData != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                            wroteSample = true
                        }
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return Triple(trackIndex, muxerStarted, wroteSample)
    }
}
