package com.bgaudio.recorder

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Message
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bgaudio.recorder.databinding.ActivityWebHubBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch
import org.json.JSONArray

class WebHubActivity : AppCompatActivity() {

    private data class SiteTile(
        val label: String,
        val url: String,
        val colorHex: String,
        val isAdultGate: Boolean = false
    )

    companion object {
        private const val PREFS_ADULT = "recdio_adult_bookmarks"
        private const val KEY_ADULT_LIST = "adult_urls_json"
        private const val CHROME_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }

    private lateinit var binding: ActivityWebHubBinding
    private lateinit var siteAdapter: SiteGridAdapter
    private val popupWebViews = mutableSetOf<WebView>()
    private var lastDetectedDownloadUrl: String? = null
    private var lastDetectedMime: String? = null
    private var lastRadioPlaybackError: String? = null
    private var lastNonGooglePageUrl: String? = null

    private val categories: List<Pair<String, List<SiteTile>>> = listOf(
        "Social & Media" to listOf(
            SiteTile("▶\nYouTube", "https://m.youtube.com", "#D32F2F"),
            SiteTile("f\nFacebook", "https://m.facebook.com", "#1877F2"),
            SiteTile("♪\nTikTok", "https://www.tiktok.com/explore", "#111111"),
            SiteTile("𝕏\nX (Twitter)", "https://x.com", "#222222"),
            SiteTile("📷\nInstagram", "https://www.instagram.com", "#C13584"),
            SiteTile("☁\nSoundCloud", "https://m.soundcloud.com", "#EF6C00"),
            SiteTile("🎬\nVimeo", "https://vimeo.com", "#0288D1"),
            SiteTile("🌐\nSearch Web", "https://www.google.com", "#1E3A8A"),
            SiteTile("🔞\n18+ Bookmarks", "", "#880E4F", isAdultGate = true)
        ),
        "Business & Podcasts" to listOf(
            SiteTile("💼\nBloomberg", "https://www.bloomberg.com", "#111111"),
            SiteTile("📈\nReuters Biz", "https://www.reuters.com/business/", "#EF6C00"),
            SiteTile("🏛\nForbes", "https://www.forbes.com", "#1B5E20"),
            SiteTile("🎙\nPodcast Station", "recdio://podcasts", "#5E35B1"),
            SiteTile("🎙\nListen Notes", "https://www.listennotes.com", "#5E35B1"),
            SiteTile("🎧\nArchive Audio", "https://archive.org/details/audio", "#00695C"),
            SiteTile("📰\nSubstack", "https://substack.com", "#FF6D00"),
            SiteTile("📢\nRumble", "https://rumble.com", "#2E7D32"),
            SiteTile("🌀\nOdysee", "https://odysee.com", "#AD1457")
        ),
        "Viral & News" to listOf(
            SiteTile("🌍\nWorld Viral", "https://news.google.com", "#B71C1C"),
            SiteTile("🔥\nReddit Popular", "https://www.reddit.com/r/popular/", "#E65100"),
            SiteTile("📰\nProPublica", "https://www.propublica.org", "#283593"),
            SiteTile("🔎\nAfrica Check", "https://africacheck.org", "#00695C"),
            SiteTile("🌐\nThe Conversation", "https://theconversation.com", "#1565C0"),
            SiteTile("🗞\nAssociated Press", "https://apnews.com", "#0277BD")
        ),
        "Education" to listOf(
            SiteTile("📘\nKhan Academy", "https://www.khanacademy.org", "#00695C"),
            SiteTile("🎓\nCoursera", "https://www.coursera.org", "#1565C0"),
            SiteTile("🏛\nMIT OCW", "https://ocw.mit.edu", "#4A148C"),
            SiteTile("🎤\nTED Talks", "https://www.ted.com", "#C62828"),
            SiteTile("📚\nWikipedia", "https://en.wikipedia.org", "#37474F"),
            SiteTile("🔬\nGoogle Scholar", "https://scholar.google.com", "#1E3A8A"),
            SiteTile("📖\nVocabulary", "recdio://vocabulary", "#E65100")
        ),
        "Hidden Websites" to listOf(
            SiteTile("⏳\nWayback Machine", "https://web.archive.org", "#311B92"),
            SiteTile("📄\narXiv Papers", "https://arxiv.org", "#B71C1C"),
            SiteTile("📖\nDOAJ Journals", "https://doaj.org", "#00695C"),
            SiteTile("📚\nGutenberg", "https://www.gutenberg.org", "#4E342E"),
            SiteTile("🌍\nRadio Garden", "https://radio.garden", "#1B5E20"),
            SiteTile("✈\nFlightradar24", "https://www.flightradar24.com", "#0277BD"),
            SiteTile("🔬\nCORE Research", "https://core.ac.uk", "#283593"),
            SiteTile("🇪🇺\nEuropeana", "https://www.europeana.eu", "#1565C0"),
            SiteTile("🌎\nSciELO", "https://scielo.org", "#AD1457"),
            SiteTile("🖼\nWikimedia", "https://commons.wikimedia.org", "#37474F"),
            SiteTile("📕\nOpenLibrary", "https://openlibrary.org", "#5D4037"),
            SiteTile("🌐\nWorldCat", "https://www.worldcat.org", "#004D40"),
            SiteTile("📊\nOur World in Data", "https://ourworldindata.org", "#00695C"),
            SiteTile("✅\nFull Fact", "https://fullfact.org", "#1565C0"),
            SiteTile("🧭\nPoynter MediaWise", "https://www.poynter.org/mediawise/", "#5E35B1")
        )
    )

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

        setupWebView()
        setupSiteGrid()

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

        binding.btnWebPopup.setOnClickListener { launchFloatingCapture() }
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
            openCurrentSiteInBrowser()
        }
        binding.btnWebRadioBackground.setOnClickListener { playRadioGardenStation() }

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

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AudioPlaybackService.state.collect { state ->
                    val error = state.errorMessage
                    if (error.isNullOrBlank()) {
                        lastRadioPlaybackError = null
                    } else if (
                        error != lastRadioPlaybackError &&
                        state.currentUri.contains("radio.garden/api/ara/content/listen/")
                    ) {
                        lastRadioPlaybackError = error
                        Toast.makeText(this@WebHubActivity, error, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webView.settings.apply {
            javaScriptEnabled = true
            javaScriptCanOpenWindowsAutomatically = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true)
            userAgentString = CHROME_MOBILE_UA
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(binding.webView, true)
        }
        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                if (!isUserGesture) return false
                val message = resultMsg ?: return false
                val transport = message.obj as? WebView.WebViewTransport ?: return false
                lateinit var popup: WebView
                var openedInBrowser = false

                fun openPopupUrl(url: String) {
                    if (openedInBrowser) return
                    openedInBrowser = true
                    openInChromeCustomTab(url)
                    Toast.makeText(
                        this@WebHubActivity,
                        "The sign-in pop-up is opening in your browser. Finish there; the site session stays in the browser.",
                        Toast.LENGTH_LONG
                    ).show()
                    popup.post { closePopupWebView(popup) }
                }

                popup = WebView(this@WebHubActivity).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            if (uri.scheme == "about") return false
                            if (uri.scheme != "http" && uri.scheme != "https") return true
                            openPopupUrl(uri.toString())
                            return true
                        }

                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: android.graphics.Bitmap?
                        ) {
                            val uri = url?.let { Uri.parse(it) } ?: return
                            if (uri.scheme == "http" || uri.scheme == "https") {
                                openPopupUrl(uri.toString())
                            }
                        }
                    }
                    alpha = 0f
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                popupWebViews.add(popup)
                binding.webContainer.addView(popup, FrameLayout.LayoutParams(1, 1))
                transport.webView = popup
                message.sendToTarget()
                return true
            }
        }
        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                val scheme = request.url?.scheme?.lowercase() ?: ""
                // Block external app redirects ("Use the App" / Play Store / intent://)
                if (scheme != "http" && scheme != "https") {
                    return true
                }
                if (isGoogleAccountsUrl(url)) {
                    openGoogleSignInInBrowser(url)
                    return true
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                url?.let {
                    binding.etWebUrl.setText(it)
                    if (!isGoogleAccountsUrl(it)) lastNonGooglePageUrl = it
                }
                updateRadioBackgroundVisibility(url)
                lastDetectedDownloadUrl = null
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                updateRadioBackgroundVisibility(url)
            }
        }
        binding.webView.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            lastDetectedDownloadUrl = url
            lastDetectedMime = mimeType
            val suggested = URLUtil.guessFileName(url, contentDisposition, mimeType)
            showDownloadSheet(url, suggested, mimeType, isDirectFile = true)
        }
    }

    private fun setupSiteGrid() {
        siteAdapter = SiteGridAdapter { tile ->
            if (tile.isAdultGate) {
                promptAdultGate()
            } else if (tile.url == "recdio://vocabulary") {
                startActivity(
                    Intent(this, FunActivity::class.java).apply {
                        putExtra(FunActivity.EXTRA_INITIAL_MODE, FunActivity.MODE_WORD_BUILDER)
                    }
                )
            } else if (tile.url == "recdio://podcasts") {
                startActivity(Intent(this, PodcastStationActivity::class.java))
            } else {
                openSite(tile.url)
            }
        }
        binding.rvWebSites.layoutManager = GridLayoutManager(this, 3)
        binding.rvWebSites.adapter = siteAdapter

        categories.forEach { (title, _) ->
            binding.webCategoryTabs.addTab(binding.webCategoryTabs.newTab().setText(title))
        }
        binding.webCategoryTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                siteAdapter.submitList(categories[tab.position].second)
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
        siteAdapter.submitList(categories[0].second)
    }

    private fun openInChromeCustomTab(url: String) {
        runCatching {
            CustomTabsIntent.Builder().build().launchUrl(this, Uri.parse(url))
        }.onFailure {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun openGoogleSignInInBrowser(url: String) {
        openInChromeCustomTab(url)
        Toast.makeText(
            this,
            "Google sign-in is continuing in your browser. Finish it there, then use Browser to continue on the site.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun closePopupWebView(webView: WebView) {
        popupWebViews.remove(webView)
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.destroy()
    }

    override fun onDestroy() {
        popupWebViews.toList().forEach(::closePopupWebView)
        super.onDestroy()
    }

    private fun openCurrentSiteInBrowser() {
        val currentUrl = binding.webView.url
        val browserUrl = currentUrl?.takeIf { !isGoogleAccountsUrl(it) }
            ?: lastNonGooglePageUrl
            ?: currentUrl
            ?: "https://accounts.google.com"

        lifecycleScope.launch {
            val pickedEmail = runCatching {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId("797145610690-nsd0jmcbp8f3sj0bo2s66qdjqh5n5qla.apps.googleusercontent.com")
                    .setAutoSelectEnabled(true)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = CredentialManager.create(this@WebHubActivity)
                    .getCredential(this@WebHubActivity, request)
                val cred = result.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    GoogleIdTokenCredential.createFrom(cred.data).id
                } else {
                    null
                }
            }.getOrNull()

            if (!pickedEmail.isNullOrBlank()) {
                Toast.makeText(
                    this@WebHubActivity,
                    "Selected Google account: $pickedEmail",
                    Toast.LENGTH_SHORT
                ).show()
            }
            openInChromeCustomTab(browserUrl)
        }
    }

    private fun isGoogleAccountsUrl(url: String): Boolean {
        return Uri.parse(url).host.equals("accounts.google.com", ignoreCase = true)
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
            .setItems(items) { _, which -> navigateTo(items[which]) }
            .setPositiveButton("+ Add Site") { _, _ -> promptAddAdultBookmark() }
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
            tvStatus.text = "Protected/encrypted stream detected (e.g. YouTube/TikTok). Tap below to capture internal audio with Floating Recorder."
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
        if (!isGoogleAccountsUrl(url)) lastNonGooglePageUrl = url
        updateRadioBackgroundVisibility(url)
        binding.webView.loadUrl(url)
    }

    private fun updateRadioBackgroundVisibility(rawUrl: String?) {
        val uri = rawUrl?.let(Uri::parse)
        val host = uri?.host.orEmpty()
        val isRadioGardenHost = host.equals("radio.garden", ignoreCase = true) ||
            host.endsWith(".radio.garden", ignoreCase = true)
        val isRadioStation = isRadioGardenHost &&
            uri?.path.orEmpty().contains("/listen/")
        binding.btnWebRadioBackground.visibility = if (isRadioStation) View.VISIBLE else View.GONE
    }

    private fun playRadioGardenStation() {
        val currentUrl = binding.webView.url ?: return
        val path = Uri.parse(currentUrl).path.orEmpty()
        val stationId = Regex("/listen/[^/]+/([A-Za-z0-9_-]+)")
            .find(path)
            ?.groupValues
            ?.getOrNull(1)
        if (stationId == null) {
            Toast.makeText(this, "Open a Radio Garden station first.", Toast.LENGTH_SHORT).show()
            return
        }

        val stationName = binding.webView.title
            ?.substringBefore(" | Radio Garden")
            ?.substringBefore(" - Radio Garden")
            ?.takeIf(String::isNotBlank)
            ?: "Radio Garden station"
        val streamUrl = "https://radio.garden/api/ara/content/listen/$stationId/channel.mp3"
        AudioPlaybackService.playQueue(this, listOf(streamUrl), listOf(stationName), 0)
        Toast.makeText(
            this,
            "Starting $stationName. Use the media notification for background controls.",
            Toast.LENGTH_LONG
        ).show()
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

    private class SiteGridAdapter(
        private val onClick: (SiteTile) -> Unit
    ) : RecyclerView.Adapter<SiteGridAdapter.VH>() {

        private var items: List<SiteTile> = emptyList()

        fun submitList(newItems: List<SiteTile>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val density = parent.context.resources.displayMetrics.density
            val tv = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (86 * density).toInt()
                ).apply {
                    val m = (4 * density).toInt()
                    setMargins(m, m, m, m)
                }
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.tv.text = item.label
            holder.tv.setBackgroundColor(Color.parseColor(item.colorHex))
            holder.tv.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size

        class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)
    }
}
