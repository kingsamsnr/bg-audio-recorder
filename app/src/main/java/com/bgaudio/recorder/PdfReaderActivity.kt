package com.bgaudio.recorder

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityPdfReaderBinding
import java.util.Locale

class PdfReaderActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityPdfReaderBinding
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentPageIndex = 0
    private var totalPages = 0
    private var currentBitmap: Bitmap? = null

    private var autoScrollSeconds = 0
    private val autoHandler = Handler(Looper.getMainLooper())
    private val autoScrollRunnable = object : Runnable {
        override fun run() {
            if (autoScrollSeconds > 0 && totalPages > 0) {
                if (currentPageIndex < totalPages - 1) {
                    currentPageIndex++
                    renderPage(currentPageIndex)
                    autoHandler.postDelayed(this, autoScrollSeconds * 1000L)
                } else {
                    autoScrollSeconds = 0
                    binding.btnPdfAutoScroll.text = "⏱ Auto: Off"
                    Toast.makeText(this@PdfReaderActivity, "Reached end of PDF", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isSpeaking = false
    private var isFemaleVoice = true
    private val speeds = floatArrayOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    private var speedIdx = 1

    private val pickPdfLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            openPdf(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPdfReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePad = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.pdfRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "PDF Reader"

        tts = TextToSpeech(this, this)

        binding.btnPdfImport.setOnClickListener {
            pickPdfLauncher.launch(arrayOf("application/pdf"))
        }
        binding.btnPdfPrev.setOnClickListener {
            if (totalPages > 0 && currentPageIndex > 0) {
                currentPageIndex--
                renderPage(currentPageIndex)
            }
        }
        binding.btnPdfNext.setOnClickListener {
            if (totalPages > 0 && currentPageIndex < totalPages - 1) {
                currentPageIndex++
                renderPage(currentPageIndex)
            }
        }
        binding.btnPdfAutoScroll.setOnClickListener { pickAutoScrollSeconds() }
        binding.btnPdfVoiceGender.setOnClickListener {
            isFemaleVoice = !isFemaleVoice
            binding.btnPdfVoiceGender.text = if (isFemaleVoice) "Voice: Female" else "Voice: Male"
            applyTtsSettings()
        }
        binding.btnPdfReadSpeed.setOnClickListener {
            speedIdx = (speedIdx + 1) % speeds.size
            binding.btnPdfReadSpeed.text = "Speed: ${speeds[speedIdx]}x"
            applyTtsSettings()
        }
        binding.btnPdfReadAloud.setOnClickListener { toggleReadAloud() }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ttsReady = true
            applyTtsSettings()
        }
    }

    private fun applyTtsSettings() {
        val engine = tts ?: return
        if (!ttsReady) return
        engine.setSpeechRate(speeds[speedIdx])
        engine.setPitch(if (isFemaleVoice) 1.15f else 0.78f)
        runCatching {
            val wanted = if (isFemaleVoice) "female" else "male"
            val match = engine.voices?.firstOrNull {
                it.locale.language == "en" && it.name.lowercase().contains(wanted)
            }
            if (match != null) engine.voice = match
        }
    }

    private fun toggleReadAloud() {
        val engine = tts ?: return
        if (!ttsReady) {
            Toast.makeText(this, "Voice engine initializing…", Toast.LENGTH_SHORT).show()
            return
        }
        if (isSpeaking) {
            engine.stop()
            isSpeaking = false
            binding.btnPdfReadAloud.text = "🔊 Read"
            return
        }
        val input = android.widget.EditText(this).apply {
            hint = "Paste or type text from this PDF page to read aloud..."
            minLines = 3
        }
        AlertDialog.Builder(this)
            .setTitle("Auto Reader (${if (isFemaleVoice) "Female" else "Male"} • ${speeds[speedIdx]}x)")
            .setMessage("Reading page ${currentPageIndex + 1} of ${totalPages.coerceAtLeast(1)}. Paste or enter text to read aloud:")
            .setView(input)
            .setPositiveButton("🔊 Start Reading") { _, _ ->
                val text = input.text.toString().trim()
                if (text.isNotEmpty()) {
                    applyTtsSettings()
                    isSpeaking = true
                    binding.btnPdfReadAloud.text = "⏹ Stop"
                    engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pdf_tts")
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun pickAutoScrollSeconds() {
        val labels = arrayOf("Off", "Every 3 seconds", "Every 5 seconds", "Every 10 seconds", "Every 15 seconds", "Every 30 seconds")
        val secs = intArrayOf(0, 3, 5, 10, 15, 30)
        AlertDialog.Builder(this)
            .setTitle("Auto-Scroll Interval")
            .setItems(labels) { _, which ->
                autoScrollSeconds = secs[which]
                autoHandler.removeCallbacks(autoScrollRunnable)
                if (autoScrollSeconds > 0) {
                    binding.btnPdfAutoScroll.text = "⏱ Auto: ${autoScrollSeconds}s"
                    autoHandler.postDelayed(autoScrollRunnable, autoScrollSeconds * 1000L)
                } else {
                    binding.btnPdfAutoScroll.text = "⏱ Auto: Off"
                }
            }
            .show()
    }

    private fun openPdf(uri: Uri) {
        closePdf()
        runCatching {
            fileDescriptor = contentResolver.openFileDescriptor(uri, "r")
            val fd = fileDescriptor ?: throw IllegalStateException("Cannot open PDF")
            pdfRenderer = PdfRenderer(fd)
            totalPages = pdfRenderer?.pageCount ?: 0
            currentPageIndex = 0
            if (totalPages > 0) {
                renderPage(0)
            } else {
                binding.tvPdfStatus.text = "PDF has 0 pages"
            }
        }.onFailure { err ->
            Toast.makeText(this, "Could not open PDF: ${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun renderPage(index: Int) {
        val renderer = pdfRenderer ?: return
        if (index !in 0 until renderer.pageCount) return
        renderer.openPage(index).use { page ->
            val targetW = resources.displayMetrics.widthPixels.coerceAtLeast(720)
            val targetH = (targetW.toFloat() * page.height / page.width.coerceAtLeast(1)).toInt()
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            currentBitmap?.recycle()
            currentBitmap = bmp
            binding.ivPdfPage.setImageBitmap(bmp)
            binding.pdfScrollView.scrollTo(0, 0)
            binding.tvPdfStatus.text = "Page ${index + 1} of $totalPages"
        }
    }

    private fun closePdf() {
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        currentBitmap?.recycle()
        currentBitmap = null
    }

    override fun onDestroy() {
        autoHandler.removeCallbacks(autoScrollRunnable)
        tts?.stop()
        tts?.shutdown()
        closePdf()
        super.onDestroy()
    }
}
