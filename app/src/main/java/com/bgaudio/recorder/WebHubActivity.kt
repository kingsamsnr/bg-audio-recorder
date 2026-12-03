package com.bgaudio.recorder

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityWebHubBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.json.JSONArray

class WebHubActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_ADULT = "recdio_adult_bookmarks"
        private const val KEY_ADULT_LIST = "adult_urls_json"
    }

    private lateinit var binding: ActivityWebHubBinding
    private var lastDetectedDownloadUrl: String? = null
    private var lastDetectedMime: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebHubBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePadding = (10 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.webHubRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.web_hub_title)

        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(binding.webView, true)
        }
        binding.webView.webChromeClient = WebChromeClient()
        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                url?.let { binding.etWebUrl.setText(it) }
                lastDetectedDownloadUrl = null
            }
        }
        binding.webView.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            lastDetectedDownloadUrl = url
            lastDetectedMime = mimeType
            val suggested = URLUtil.guessFileName(url, contentDisposition, mimeType)
            showDownloadSheet(url, suggested, mimeType, isDirectFile = true)
        }

        binding.btnWebHome.setOnClickListener { showHomeGrid() }
        binding.btnWebGo.setOnClickListener { navigateTo(binding.etWebUrl.text.toString()) }
        binding.btnOpenDownloads.setOnClickListener {
            startActivity(Intent(this, DownloadsActivity::class.java))
        }
        binding.etWebUrl.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                navigateTo(binding.etWebUrl.text.toString())
                true
            } else false
        }

        // Social & Media
        binding.tileYoutube.setOnClickListener { openSite("https://m.youtube.com") }
        binding.tileFacebook.setOnClickListener { openSite("https://m.facebook.com") }
        binding.tileTikTok.setOnClickListener { openSite("https://www.tiktok.com") }
        binding.tileX.setOnClickListener { openSite("https://x.com") }
        binding.tileInstagram.setOnClickListener { openSite("https://www.instagram.com") }
        binding.tileSoundCloud.setOnClickListener { openSite("https://m.soundcloud.com") }
        binding.tileArchive.setOnClickListener { openSite("https://archive.org/details/audio") }
        binding.tilePixabay.setOnClickListener { openSite("https://pixabay.com/music/") }
        binding.tileVimeo.setOnClickListener { openSite("https://vimeo.com") }

        // Viral & World News
        binding.tileViralNews.setOnClickListener { openSite("https://news.google.com") }
        binding.tileRedditPopular.setOnClickListener { openSite("https://www.reddit.com/r/popular/") }
        binding.tileBbcNews.setOnClickListener { openSite("https://www.bbc.com/news") }

        // Educational Sites
        binding.tileKhan.setOnClickListener { openSite("https://www.khanacademy.org") }
        binding.tileCoursera.setOnClickListener { openSite("https://www.coursera.org") }
        binding.tileMitOcw.setOnClickListener { openSite("https://ocw.mit.edu") }
        binding.tileTed.setOnClickListener { openSite("https://www.ted.com") }
        binding.tileWiki.setOnClickListener { openSite("https://en.wikipedia.org") }
        binding.tileScholar.setOnClickListener { openSite("https://scholar.google.com") }

        // Search & 18+ Bookmarks
        binding.tileGoogle.setOnClickListener { openSite("https://www.google.com") }
        binding.tileAdult.setOnClickListener { promptAdultGate() }

        binding.btnWebPopup.setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                FloatingOverlayController.show(this, RecordingMode.INTERNAL_ONLY, false)
                Toast.makeText(this, "Floating recorder active", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        binding.btnWebAudioLib.setOnClickListener {
            startActivity(Intent(this, AudioLibraryActivity::class.java))
        }
        binding.btnWebShare.setOnClickListener {
            val url = binding.webView.url ?: return@setOnClickListener
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }, getString(R.string.action_share)))
        }

        binding.btnWebChromeLogin.setOnClickListener {
            val url = binding.webView.url ?: "https://accounts.google.com"
            runCatching {
                CustomTabsIntent.Builder().build().launchUrl(this, Uri.parse(url))
            }.onFailure {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }

        val openDownload = { scanPageMediaAndOpenSheet() }
        binding.btnWebDownload.setOnClickListener { openDownload() }
        binding.fabWebDownload.setOnClickListener { openDownload() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webContainer.visibility == View.VISIBLE && binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else if (binding.webContainer.visibility == View.VISIBLE) {
                    showHomeGrid()
                } else {
                    finish()
                }
            }
        })
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun promptAdultGate() {
        AlertDialog.Builder(this)
            .setTitle("18+ Age Verification")
            .setMessage("Confirm you are 18+ to open your custom 18+ Bookmarks directory.")
            .setPositiveButton("I am 18+") { _, _ -> showAdultBookmarksDialog() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun getAdultBookmarks(): MutableList<String> {
        val raw = getSharedPreferences(PREFS_ADULT, Context.MODE_PRIVATE)
            .getString(KEY_ADULT_LIST, null) ?: return mutableListOf()
        return runCatching {
            val arr = JSONArray(raw)
            MutableList(arr.length()) { i -> arr.getString(i) }
        }.getOrDefault(mutableListOf())
    }

    private fun saveAdultBookmarks(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        getSharedPreferences(PREFS_ADULT, Context.MODE_PRIVATE)
            .edit().putString(KEY_ADULT_LIST, arr.toString()).apply()
    }

    private fun showAdultBookmarksDialog() {
        val list = getAdultBookmarks()
        if (list.isEmpty()) {
            promptAddAdultBookmark()
            return
        }
        val items = list.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("18+ Bookmarks (${list.size})")
            .setItems(items) { _, which ->
                navigateTo(items[which])
            }
            .setPositiveButton("+ Add Site") { _, _ ->
                promptAddAdultBookmark()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun promptAddAdultBookmark() {
        val urlInput = EditText(this).apply {
            hint = "Enter 18+ site URL (e.g. https://...)"
        }
        AlertDialog.Builder(this)
            .setTitle("Add 18+ Site Bookmark")
            .setView(urlInput)
            .setPositiveButton("Save & Open") { _, _ ->
                val raw = urlInput.text.toString().trim()
                if (raw.isNotEmpty()) {
                    val list = getAdultBookmarks()
                    if (!list.contains(raw)) {
                        list.add(0, raw)
                        saveAdultBookmarks(list)
                    }
                    navigateTo(raw)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun scanPageMediaAndOpenSheet() {
        val currentUrl = binding.webView.url ?: ""
        if (lastDetectedDownloadUrl != null) {
            val name = URLUtil.guessFileName(lastDetectedDownloadUrl, null, lastDetectedMime)
            showDownloadSheet(lastDetectedDownloadUrl, name, lastDetectedMime, isDirectFile = true)
            return
        }
        val js = """
            (function(){
                var v = document.querySelector('video,audio');
                if (v) {
                    var s = v.currentSrc || v.src || '';
                    if (!s) {
                        var srcEl = v.querySelector('source');
                        if (srcEl) s = srcEl.src || '';
                    }
                    if (s) return s;
                }
                var links = document.querySelectorAll('a[href]');
                for (var i = 0; i < links.length; i++) {
                    var h = links[i].href || '';
                    if (/\.(mp4|mp3|m4a|webm|wav|aac|pdf)(\?.*)?$/i.test(h)) return h;
                }
                return '';
            })()
        """.trimIndent()
        binding.webView.evaluateJavascript(js) { raw ->
            val mediaSrc = raw?.trim('"')?.takeIf {
                (it.startsWith("http://") || it.startsWith("https://")) && !it.startsWith("blob:")
            }
            val title = binding.webView.title ?: "media_download"
            val guessedName = if (mediaSrc != null) {
                URLUtil.guessFileName(mediaSrc, null, null)
            } else {
                title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32)
            }
            showDownloadSheet(mediaSrc ?: currentUrl, guessedName, null, isDirectFile = mediaSrc != null)
        }
    }

    private fun showDownloadSheet(
        mediaUrl: String?,
        suggestedName: String,
        mimeType: String?,
        isDirectFile: Boolean
    ) {
        val dialog = BottomSheetDialog(this)
        val sheetView = LayoutInflater.from(this).inflate(R.layout.sheet_download_options, null)
        dialog.setContentView(sheetView)

        val tvTitle = sheetView.findViewById<TextView>(R.id.tvSheetTitle)
        val etFileName = sheetView.findViewById<EditText>(R.id.etSheetFileName)
        val rgFormat = sheetView.findViewById<RadioGroup>(R.id.rgFormatPicker)
        val tvStatus = sheetView.findViewById<TextView>(R.id.tvSheetStatus)
        val btnDirect = sheetView.findViewById<Button>(R.id.btnSheetDownloadDirect)
        val btnFloatRec = sheetView.findViewById<Button>(R.id.btnSheetFloatRecord)

        tvTitle.text = binding.webView.title ?: "Media Download"
        val baseName = suggestedName.substringBeforeLast('.')
        etFileName.setText(baseName)

        val downloadable = isDirectFile && !mediaUrl.isNullOrBlank() && !mediaUrl.startsWith("blob:")
        if (downloadable) {
            tvStatus.text = "Direct media link detected and ready to download."
            btnDirect.text = "DOWNLOAD"
        } else {
            tvStatus.text = "This site uses a protected/encrypted stream (e.g. YouTube/TikTok). Tap below to capture internal audio with Floating Recorder."
            btnDirect.text = "CAPTURE WITH FLOATING RECORDER"
        }

        btnDirect.setOnClickListener {
            if (downloadable) {
                val url = mediaUrl ?: return@setOnClickListener
                val ext = when (rgFormat.checkedRadioButtonId) {
                    R.id.rbAudio128M4a -> ".m4a"
                    R.id.rbAudio128Mp3, R.id.rbAudio256Mp3 -> ".mp3"
                    else -> ".mp4"
                }
                val rawName = etFileName.text.toString().trim().ifEmpty { baseName }
                val finalName = if (rawName.endsWith(ext, ignoreCase = true)) rawName else "$rawName$ext"
                enqueueDownload(url, finalName, mimeType)
                dialog.dismiss()
            } else {
                dialog.dismiss()
                launchFloatingCapture()
            }
        }

        btnFloatRec.setOnClickListener {
            dialog.dismiss()
            launchFloatingCapture()
        }

        dialog.show()
    }

    private fun launchFloatingCapture() {
        if (Settings.canDrawOverlays(this)) {
            FloatingOverlayController.show(this, RecordingMode.INTERNAL_ONLY, false)
            Toast.makeText(this, "Tap Rec on the floating bar to record!", Toast.LENGTH_SHORT).show()
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun enqueueDownload(url: String, fileName: String, mimeType: String?) {
        val cookie = CookieManager.getInstance().getCookie(url)
        val userAgent = binding.webView.settings.userAgentString
        val referer = binding.webView.url
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            if (mimeType != null) setMimeType(mimeType)
            if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
            if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
            if (!referer.isNullOrBlank()) addRequestHeader("Referer", referer)
            setTitle(fileName)
            setDescription("Downloading via RECDIO APP")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "RECDIO/$fileName")
        }
        val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        runCatching { dm.enqueue(request) }
        Toast.makeText(this, getString(R.string.download_started, fileName), Toast.LENGTH_SHORT).show()
    }

    private fun openSite(url: String) {
        binding.siteGridContainer.visibility = View.GONE
        binding.webContainer.visibility = View.VISIBLE
        binding.webActionBar.visibility = View.VISIBLE
        binding.etWebUrl.setText(url)
        binding.webView.loadUrl(url)
    }

    private fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val url = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else if (trimmed.contains(".") && !trimmed.contains(" ")) {
            "https://$trimmed"
        } else {
            "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
        openSite(url)
    }

    private fun showHomeGrid() {
        binding.webContainer.visibility = View.GONE
        binding.webActionBar.visibility = View.GONE
        binding.siteGridContainer.visibility = View.VISIBLE
    }
}
