package com.bgaudio.recorder

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.util.Log
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.bgaudio.recorder.databinding.ActivityPdfReaderBinding
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.math.sqrt

class PdfReaderActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityPdfReaderBinding
    private var currentPdfUri: Uri? = null
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentPageIndex = 0
    private var totalPages = 0
    private var currentBitmap: Bitmap? = null
    private var isTextFitMode = false
    private var isScannedPdf = false
    private var extractedPdfText: String? = null
    private var isRestoringPosition = false
    private var shouldRestoreTextFit = false
    private var pendingRestoreScrollY = 0
    private var canPersistCurrentPdf = false

    private val readerPreferences by lazy {
        getSharedPreferences("pdf_reader_progress", MODE_PRIVATE)
    }

    private val zoomLevels = floatArrayOf(1.0f, 1.5f, 2.0f, 2.5f)
    private var zoomIdx = 0

    private var autoScrollSeconds = 0
    private val autoHandler = Handler(Looper.getMainLooper())
    private val savePositionRunnable = Runnable { saveReadingPosition() }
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
            val canPersistPermission = try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (error: SecurityException) {
                Log.w("PdfReaderActivity", "PDF provider did not grant persistent access", error)
                Toast.makeText(
                    this,
                    "This PDF provider does not allow remembering the file between sessions.",
                    Toast.LENGTH_LONG
                ).show()
                false
            }
            openPdf(uri, persistablePermission = canPersistPermission)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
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
        binding.btnPdfZoom.setOnClickListener {
            zoomIdx = (zoomIdx + 1) % zoomLevels.size
            val scale = zoomLevels[zoomIdx]
            binding.btnPdfZoom.text = "Zoom: ${scale}x"
            if (isTextFitMode) {
                updateTextFitFontSize()
            } else if (totalPages > 0) {
                renderPage(currentPageIndex)
            }
        }
        binding.btnPdfTextFit.setOnClickListener { toggleTextFitMode() }
        binding.btnPdfReadAloud.setOnClickListener { toggleReadAloud() }
        binding.pdfScrollView.setOnScrollChangeListener { _, _, _, _, _ ->
            if (!isRestoringPosition && currentPdfUri != null) {
                autoHandler.removeCallbacks(savePositionRunnable)
                autoHandler.postDelayed(savePositionRunnable, 250)
            }
        }

        readerPreferences.getString(KEY_PDF_URI, null)?.let { savedUri ->
            openPdf(Uri.parse(savedUri), restoreReadingPosition = true)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.UK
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
        val uri = currentPdfUri
        if (uri == null || totalPages == 0) {
            Toast.makeText(this, "Please import a PDF first", Toast.LENGTH_SHORT).show()
            return
        }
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

        val pageInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Optional: page number (1–$totalPages), leave blank for current page ${currentPageIndex + 1}"
        }
        AlertDialog.Builder(this)
            .setTitle("Auto Reader (${if (isFemaleVoice) "Female" else "Male"} • ${speeds[speedIdx]}x)")
            .setMessage("Reads text directly from your imported PDF. Leave blank to read Page ${currentPageIndex + 1}:")
            .setView(pageInput)
            .setPositiveButton("🔊 Read Now") { _, _ ->
                val typed = pageInput.text.toString().trim().toIntOrNull()
                val targetPage = if (typed != null && typed in 1..totalPages) typed - 1 else currentPageIndex
                if (targetPage != currentPageIndex) {
                    currentPageIndex = targetPage
                    if (!isTextFitMode) renderPage(currentPageIndex)
                }
                readPdfPage(uri, targetPage + 1)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun readPdfPage(uri: Uri, oneBasedPage: Int) {
        Toast.makeText(this, "Extracting text from page $oneBasedPage…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val extracted = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        PDDocument.load(stream).use { doc ->
                            val stripper = PDFTextStripper().apply {
                                startPage = oneBasedPage
                                endPage = oneBasedPage
                            }
                            stripper.getText(doc).trim()
                        }
                    }.orEmpty()
                }.getOrDefault("")
            }
            if (extracted.isBlank()) {
                Toast.makeText(
                    this@PdfReaderActivity,
                    "No selectable text on page $oneBasedPage (may be a scanned image).",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            applyTtsSettings()
            isSpeaking = true
            binding.btnPdfReadAloud.text = "⏹ Stop"
            tts?.speak(extracted, TextToSpeech.QUEUE_FLUSH, null, "pdf_tts")
        }
    }

    private fun pickAutoScrollSeconds() {
        val labels = arrayOf("Off", "Every 10 seconds", "Every 20 seconds", "Every 30 seconds", "Every 60 seconds", "Custom seconds...")
        val secs = intArrayOf(0, 10, 20, 30, 60, -1)
        AlertDialog.Builder(this)
            .setTitle("Auto-Scroll Interval")
            .setItems(labels) { _, which ->
                val chosen = secs[which]
                if (chosen == -1) {
                    val input = EditText(this).apply {
                        inputType = InputType.TYPE_CLASS_NUMBER
                        hint = "Enter seconds (e.g. 15, 45, 90)"
                    }
                    AlertDialog.Builder(this)
                        .setTitle("Custom Auto-Scroll Seconds")
                        .setView(input)
                        .setPositiveButton("Set") { _, _ ->
                            val custom = input.text.toString().trim().toIntOrNull() ?: 0
                            applyAutoScroll(custom.coerceAtLeast(1))
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                } else {
                    applyAutoScroll(chosen)
                }
            }
            .show()
    }

    private fun applyAutoScroll(seconds: Int) {
        autoScrollSeconds = seconds
        autoHandler.removeCallbacks(autoScrollRunnable)
        if (autoScrollSeconds > 0) {
            binding.btnPdfAutoScroll.text = "⏱ Auto: ${autoScrollSeconds}s"
            autoHandler.postDelayed(autoScrollRunnable, autoScrollSeconds * 1000L)
        } else {
            binding.btnPdfAutoScroll.text = "⏱ Auto: Off"
        }
    }

    private fun openPdf(
        uri: Uri,
        restoreReadingPosition: Boolean = false,
        persistablePermission: Boolean = false
    ) {
        closePdf()
        currentPdfUri = uri
        canPersistCurrentPdf = restoreReadingPosition || persistablePermission
        if (!restoreReadingPosition && !canPersistCurrentPdf) {
            readerPreferences.edit().clear().apply()
        }
        isTextFitMode = false
        isScannedPdf = false
        extractedPdfText = null
        isRestoringPosition = restoreReadingPosition
        shouldRestoreTextFit = restoreReadingPosition &&
            readerPreferences.getBoolean(KEY_TEXT_FIT, false)
        pendingRestoreScrollY = if (restoreReadingPosition) {
            readerPreferences.getInt(KEY_SCROLL_Y, 0).coerceAtLeast(0)
        } else {
            0
        }
        if (restoreReadingPosition) {
            zoomIdx = readerPreferences.getInt(KEY_ZOOM_INDEX, 0)
                .coerceIn(zoomLevels.indices)
            binding.btnPdfZoom.text = "Zoom: ${zoomLevels[zoomIdx]}x"
        } else {
            zoomIdx = 0
            binding.btnPdfZoom.text = "Zoom: ${zoomLevels[zoomIdx]}x"
        }
        binding.tvPdfTextPage.visibility = android.view.View.GONE
        binding.ivPdfPage.visibility = android.view.View.VISIBLE
        binding.btnPdfTextFit.text = "Text Fit"
        binding.pdfPageNavigation.visibility = android.view.View.VISIBLE
        binding.pdfHorizontalScrollView.isEnabled = true
        runCatching {
            fileDescriptor = contentResolver.openFileDescriptor(uri, "r")
            val fd = fileDescriptor ?: throw IllegalStateException("Cannot open PDF")
            pdfRenderer = PdfRenderer(fd)
            totalPages = pdfRenderer?.pageCount ?: 0
            currentPageIndex = if (restoreReadingPosition) {
                readerPreferences.getInt(KEY_PAGE_INDEX, 0).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
            } else {
                0
            }
            if (totalPages > 0) {
                renderPage(currentPageIndex)
                if (shouldRestoreTextFit) {
                    toggleTextFitMode()
                } else {
                    restoreScrollPositionAfterLayout()
                }
            } else {
                binding.tvPdfStatus.text = "PDF has 0 pages"
                isRestoringPosition = false
            }
        }.onFailure { err ->
            isRestoringPosition = false
            shouldRestoreTextFit = false
            Toast.makeText(this, "Could not open PDF: ${err.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun renderPage(index: Int) {
        val renderer = pdfRenderer ?: return
        if (index !in 0 until renderer.pageCount) return
        renderer.openPage(index).use { page ->
            val scale = zoomLevels[zoomIdx]
            val fittedWidth = binding.pdfHorizontalScrollView.width
                .takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels
            val targetW = (fittedWidth * scale).toInt()
                .coerceAtLeast(fittedWidth)
                .coerceAtMost(3200.coerceAtLeast(fittedWidth))
            val targetH = (targetW.toFloat() * page.height / page.width.coerceAtLeast(1)).toInt()
            val pixelCount = targetW.toLong() * targetH.toLong()
            val renderScale = if (pixelCount > 12_000_000L) {
                sqrt(12_000_000.0 / pixelCount.toDouble()).toFloat()
            } else {
                1f
            }
            val bitmapW = (targetW * renderScale).toInt().coerceAtLeast(1)
            val bitmapH = (targetH * renderScale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(bitmapW, bitmapH, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            currentBitmap?.recycle()
            currentBitmap = bmp
            binding.ivPdfPage.visibility = android.view.View.VISIBLE
            binding.tvPdfTextPage.visibility = android.view.View.GONE
            binding.pdfHorizontalScrollView.isEnabled = true
            binding.ivPdfPage.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            binding.ivPdfPage.layoutParams = FrameLayout.LayoutParams(targetW, targetH)
            binding.pdfPageContainer.layoutParams = binding.pdfPageContainer.layoutParams.apply {
                width = targetW
                height = targetH
            }
            binding.ivPdfPage.setImageBitmap(bmp)
            binding.pdfScrollView.scrollTo(0, 0)
            binding.pdfHorizontalScrollView.scrollTo(0, 0)
            binding.tvPdfStatus.text = if (isScannedPdf) {
                val fitStatus = if (zoomIdx == 0) " • Fit to width" else ""
                "Scanned PDF • Page ${index + 1} of $totalPages$fitStatus"
            } else {
                "Page ${index + 1} of $totalPages"
            }
        }
    }

    private fun toggleTextFitMode() {
        if (isTextFitMode) {
            isTextFitMode = false
            binding.btnPdfTextFit.text = "Text Fit"
            binding.pdfPageNavigation.visibility = android.view.View.VISIBLE
            binding.ivPdfPage.visibility = android.view.View.VISIBLE
            binding.tvPdfTextPage.visibility = android.view.View.GONE
            binding.pdfHorizontalScrollView.isEnabled = true
            renderPage(currentPageIndex)
            return
        }
        if (isScannedPdf) {
            fitScannedPageToWidth()
            return
        }

        val uri = currentPdfUri
        if (uri == null || totalPages == 0) {
            Toast.makeText(this, "Please import a PDF first", Toast.LENGTH_SHORT).show()
            return
        }
        val cachedText = extractedPdfText
        if (cachedText != null) {
            showTextFitMode()
            return
        }

        binding.btnPdfTextFit.isEnabled = false
        binding.btnPdfTextFit.text = "Loading…"
        binding.tvPdfStatus.text = "Extracting selectable text from the PDF…"
        lifecycleScope.launch {
            try {
                val extracted = withContext(Dispatchers.IO) {
                    val stream = contentResolver.openInputStream(uri)
                        ?: throw IOException("Could not read the selected PDF.")
                    stream.use {
                        PDDocument.load(it).use { document ->
                            PDFTextStripper().apply {
                                sortByPosition = true
                                pageStart = "\n\n"
                                pageEnd = "\n\n"
                            }.getText(document).trim()
                        }
                    }
                }
                if (uri != currentPdfUri) return@launch
                extractedPdfText = extracted
                if (extractedPdfText.isNullOrBlank()) {
                    extractedPdfText = null
                    fitScannedPageToWidth()
                    return@launch
                }
                showTextFitMode()
            } catch (error: IOException) {
                binding.tvPdfStatus.text = "Text Fit failed: ${error.message ?: "could not read PDF text"}"
                Toast.makeText(
                    this@PdfReaderActivity,
                    "Could not read PDF text: ${error.message ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            } catch (error: IllegalStateException) {
                binding.tvPdfStatus.text = error.message ?: "Text Fit is unavailable for this PDF."
                Toast.makeText(this@PdfReaderActivity, error.message, Toast.LENGTH_LONG).show()
            } finally {
                binding.btnPdfTextFit.isEnabled = true
                if (!isTextFitMode && !isScannedPdf) binding.btnPdfTextFit.text = "Text Fit"
                if (isRestoringPosition && !isTextFitMode) {
                    restoreScrollPositionAfterLayout()
                }
            }
        }
    }

    private fun fitScannedPageToWidth() {
        isScannedPdf = true
        shouldRestoreTextFit = false
        zoomIdx = 0
        binding.btnPdfZoom.text = "Zoom: ${zoomLevels[zoomIdx]}x"
        binding.btnPdfTextFit.text = "Fit Width"
        binding.pdfPageNavigation.visibility = android.view.View.VISIBLE
        binding.pdfHorizontalScrollView.isEnabled = true
        binding.ivPdfPage.visibility = android.view.View.VISIBLE
        binding.tvPdfTextPage.visibility = android.view.View.GONE
        renderPage(currentPageIndex)
    }

    private fun showTextFitMode() {
        val text = extractedPdfText ?: return
        isTextFitMode = true
        shouldRestoreTextFit = false
        autoHandler.removeCallbacks(autoScrollRunnable)
        autoScrollSeconds = 0
        binding.btnPdfAutoScroll.text = "⏱ Auto: Off"
        binding.btnPdfTextFit.text = "Page View"
        binding.pdfPageNavigation.visibility = android.view.View.GONE
        binding.ivPdfPage.visibility = android.view.View.GONE
        binding.tvPdfTextPage.apply {
            this.text = text
            setTextColor(Color.rgb(33, 33, 33))
            textSize = 20f * zoomLevels[zoomIdx]
            setLineSpacing(dp(6).toFloat(), 1.1f)
            setPadding(dp(20), dp(20), dp(20), dp(28))
            setTextIsSelectable(true)
            visibility = android.view.View.VISIBLE
            layoutParams = FrameLayout.LayoutParams(
                binding.pdfScrollView.width
                    .takeIf { it > 0 }
                    ?: resources.displayMetrics.widthPixels,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        binding.pdfPageContainer.layoutParams = FrameLayout.LayoutParams(
            binding.pdfScrollView.width
                .takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
        binding.pdfHorizontalScrollView.isEnabled = false
        binding.tvPdfStatus.text = "Text Fit • All $totalPages pages • Scroll vertically"
        restoreScrollPositionAfterLayout()
    }

    private fun updateTextFitFontSize() {
        binding.tvPdfTextPage.textSize = 20f * zoomLevels[zoomIdx]
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun restoreScrollPositionAfterLayout() {
        binding.pdfScrollView.post {
            binding.pdfScrollView.scrollTo(0, pendingRestoreScrollY)
            pendingRestoreScrollY = 0
            isRestoringPosition = false
            saveReadingPosition()
        }
    }

    private fun saveReadingPosition() {
        val uri = currentPdfUri ?: return
        if (isRestoringPosition || !canPersistCurrentPdf) return
        readerPreferences.edit()
            .putString(KEY_PDF_URI, uri.toString())
            .putInt(KEY_PAGE_INDEX, currentPageIndex)
            .putInt(KEY_SCROLL_Y, binding.pdfScrollView.scrollY)
            .putInt(KEY_ZOOM_INDEX, zoomIdx)
            .putBoolean(KEY_TEXT_FIT, isTextFitMode)
            .apply()
    }

    private fun closePdf() {
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        currentBitmap?.recycle()
        currentBitmap = null
        totalPages = 0
        currentPageIndex = 0
        isScannedPdf = false
    }

    override fun onDestroy() {
        autoHandler.removeCallbacks(autoScrollRunnable)
        autoHandler.removeCallbacks(savePositionRunnable)
        saveReadingPosition()
        tts?.stop()
        tts?.shutdown()
        closePdf()
        super.onDestroy()
    }

    override fun onPause() {
        autoHandler.removeCallbacks(savePositionRunnable)
        saveReadingPosition()
        super.onPause()
    }

    companion object {
        private const val KEY_PDF_URI = "last_pdf_uri"
        private const val KEY_PAGE_INDEX = "page_index"
        private const val KEY_SCROLL_Y = "scroll_y"
        private const val KEY_ZOOM_INDEX = "zoom_index"
        private const val KEY_TEXT_FIT = "text_fit"
    }
}
