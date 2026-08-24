package com.luckylakecatch.lakecatchgame.oxbow

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowIds
import com.luckylakecatch.lakecatchgame.oxbow.lock.OxbowHref
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowChrome
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowKeep
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowPass
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowReach
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowTide
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OxbowGlassActivity : ComponentActivity() {

    private lateinit var container: FrameLayout
    private lateinit var web: WebView
    private lateinit var vault: OxbowKeep
    private lateinit var link: OxbowReach
    private lateinit var tide: OxbowTide

    private var settledUrl: String? = null
    private var deepestHop: String? = null
    private var landingUrl: String? = null
    private var redirectRetries = 0
    private var entryPointRetried = false
    private var rendererRecoveries = 0
    private var loadFailed = false
    private var chainSettled = false

    @Volatile private var resumed = false
    @Volatile private var leftForOffline = false
    @Volatile private var offlineDeferred = false

    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val filePicker = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = filePathCallback ?: return@registerForActivityResult
        filePathCallback = null
        callback.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
                ?: emptyArray(),
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setDecorFitsSystemWindows(false)
        allowCutoutArea()
        hideSystemBars()

        vault = OxbowKeep(this)
        link = OxbowReach(this)
        OxbowPass.shellAlive = true

        container = FrameLayout(this)
        container.setBackgroundColor(Color.BLACK)
        container.fitsSystemWindows = false
        setContentView(container)
        tide = OxbowTide(container)
        tide.install()

        buildWebView()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = retreatTowardLanding()
            },
        )

        val initial = resolveInitialUrl()
        if (initial == null) {
            finish()
            return
        }
        web.loadUrl(initial)
        watchConnectivity()
        startHeartbeat()
        lifecycleScope.launch {
            delay(OxbowIds.SAFE_AREA_DELAY_MS)
            injectCutSheet()
            injectTideSheet()
        }
    }

    private fun resolveInitialUrl(): String? {
        val fromIntent = intent.getStringExtra(EXTRA_TARGET_URL)
        val pushed = vault.takePushLink()
        return OxbowHref.pick(pushed)
            ?: OxbowHref.pick(fromIntent)
            ?: OxbowHref.pick(vault.readCachedLink())
    }

    override fun onStart() {
        super.onStart()
        leftForOffline = false
        OxbowPass.attach { url -> runOnUiThread { runCatching { web.loadUrl(url) } } }
        OxbowPass.drain()?.let { url ->
            info("parked push URL delivered")
            runCatching { web.loadUrl(url) }
        }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        hideSystemBars()
        val deferred = offlineDeferred
        offlineDeferred = false
        lifecycleScope.launch {
            val alive = link.isReachable()
            when {
                !alive -> goOffline("offline on resume")
                deferred -> restoreAfterLoss()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    override fun onStop() {
        OxbowPass.detach()
        super.onStop()
    }

    override fun onDestroy() {
        OxbowPass.detach()
        OxbowPass.shellAlive = false
        runCatching {
            web.stopLoading()
            container.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        leftForOffline = false
        val pushed = OxbowHref.pick(vault.takePushLink())
            ?: OxbowHref.pick(intent.getStringExtra(EXTRA_TARGET_URL))
            ?: return
        val current = web.url
        if (current.isNullOrEmpty() || current == BLANK || current != pushed) {
            landingUrl = null
            web.loadUrl(pushed)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun buildWebView() {
        val view = WebView(this)
        val s: WebSettings = view.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.allowFileAccess = false
        s.allowContentAccess = true
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.setSupportZoom(false)
        s.builtInZoomControls = false
        s.displayZoomControls = false
        s.mediaPlaybackRequiresUserGesture = false
        s.textZoom = 100
        s.loadsImagesAutomatically = true
        s.blockNetworkImage = false
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        s.userAgentString = OxbowChrome.value
        s.setSupportMultipleWindows(false)
        s.javaScriptCanOpenWindowsAutomatically = true

        view.setBackgroundColor(Color.BLACK)
        view.isHorizontalScrollBarEnabled = false
        view.isVerticalScrollBarEnabled = false
        view.webViewClient = pageClient
        view.webChromeClient = chromeClient
        web = view
        tide.bind(view)
        container.addView(
            view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(view, true)
    }

    private fun replaceWebView() {
        val resumeAt = settledUrl ?: deepestHop ?: vault.readCachedLink() ?: return
        val dead = web
        container.removeView(dead)
        runCatching { dead.destroy() }
        buildWebView()
        web.loadUrl(resumeAt)
    }

    private val pageClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
            val target = req.url?.toString() ?: return false
            val scheme = target.substringBefore(':').lowercase()
            if (req.isForMainFrame && req.hasGesture()) chainSettled = true
            return when {
                scheme in WEB_SCHEMES -> {
                    if (req.isForMainFrame) deepestHop = target
                    false
                }
                scheme == "intent" -> {
                    openIntentUri(target)
                    true
                }
                else -> {
                    openExternally(target)
                    true
                }
            }
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            loadFailed = false
            if (url != BLANK) deepestHop = url
            if (::tide.isInitialized) tide.wipe()
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (loadFailed || url == BLANK) return
            redirectRetries = 0
            entryPointRetried = false
            settledUrl = url
            deepestHop = url
            chainSettled = true
            pinLandingPane()
            CookieManager.getInstance().flush()
            injectCutSheet()
            injectTideSheet()
        }

        override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
            if (!req.isForMainFrame) return
            loadFailed = true
            val code = err.errorCode
            val description = runCatching { err.description?.toString() }.getOrNull().orEmpty()
            info("main-frame error $code on ${req.url?.host}")
            if (code == ERROR_UNSUPPORTED_SCHEME) {
                return
            }
            val looping = code == ERROR_REDIRECT_LOOP ||
                code == ERROR_TOO_MANY_REQUESTS ||
                code == -1007 ||
                description.contains("too_many", ignoreCase = true)
            if (looping) {
                resumeChain(view, req.url?.toString().orEmpty())
                return
            }
            if (code in NETWORK_ERRORS || !link.hasAnyAdapter()) {
                view.stopLoading()
                view.loadUrl(BLANK)
                goOffline("main-frame network error $code")
                return
            }
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            if (isFinishing || view !== web) {
                runCatching { view.destroy() }
                return true
            }
            if (rendererRecoveries >= OxbowIds.RENDERER_RECOVERY_MAX) {
                goOffline("renderer recovery budget exhausted")
                return true
            }
            rendererRecoveries++
            replaceWebView()
            return true
        }
    }

    private val chromeClient = object : WebChromeClient() {
        override fun onShowFileChooser(
            view: WebView,
            callback: ValueCallback<Array<Uri>>,
            params: FileChooserParams,
        ): Boolean {
            filePathCallback?.onReceiveValue(emptyArray())
            filePathCallback = callback
            return try {
                filePicker.launch(params.createIntent())
                true
            } catch (_: Throwable) {
                filePathCallback = null
                false
            }
        }
    }

    private fun resumeChain(view: WebView, failedUrl: String) {
        if (redirectRetries < OxbowIds.REDIRECT_RETRY_MAX) {
            redirectRetries++
            info("redirect loop, resume $redirectRetries")
            queueLoad(view, deepestHop ?: failedUrl)
            return
        }
        val entryPoint = vault.readCachedLink()
        if (!entryPointRetried && !entryPoint.isNullOrEmpty() && entryPoint != deepestHop) {
            entryPointRetried = true
            queueLoad(view, entryPoint)
            return
        }
    }

    private fun queueLoad(view: WebView, url: String) {
        view.postDelayed({
            if (!isFinishing && !isDestroyed) view.loadUrl(url)
        }, 90L)
    }

    private fun openExternally(url: String) {
        val intent = runCatching {
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull() ?: return
        launchOrIgnore(intent)
    }

    private fun openIntentUri(url: String) {
        val parsed = runCatching {
            Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
        }.getOrNull() ?: return
        val fallback = parsed.getStringExtra("browser_fallback_url")
        parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        parsed.addCategory(Intent.CATEGORY_BROWSABLE)
        parsed.component = null
        parsed.selector = null
        if (launchOrIgnore(parsed)) return
        parsed.`package` = null
        if (launchOrIgnore(parsed)) return
        OxbowHref.pick(fallback)?.let { web.loadUrl(it) }
    }

    private fun launchOrIgnore(intent: Intent): Boolean =
        runCatching { startActivity(intent) }.isSuccess

    private fun watchConnectivity() {
        lifecycleScope.launch {
            link.statusStream().collect { status ->
                if (status == OxbowReach.Status.Offline) goOffline("default network lost")
            }
        }
    }

    private fun startHeartbeat() {
        lifecycleScope.launch {
            while (true) {
                delay(OxbowIds.HEARTBEAT_MS)
                if (!resumed || leftForOffline) continue
                if (!link.isReachable()) goOffline("network unreachable")
            }
        }
    }

    private fun goOffline(why: String) {
        if (leftForOffline) return
        if (!resumed) {
            offlineDeferred = true
            info("offline while backgrounded ($why)")
            return
        }
        leftForOffline = true
        info("offline ($why)")
        val resumeAt = settledUrl ?: web.url
        runCatching {
            web.stopLoading()
            web.loadUrl(BLANK)
        }
        startActivity(
            Intent(this, OxbowShoreActivity::class.java).apply {
                if (!resumeAt.isNullOrEmpty() && resumeAt != BLANK) {
                    putExtra(OxbowShoreActivity.EXTRA_RESUME_URL, resumeAt)
                }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
        )
    }

    private fun restoreAfterLoss() {
        val current = web.url
        if (!current.isNullOrEmpty() && current != BLANK) return
        val resumeAt = settledUrl ?: deepestHop ?: vault.readCachedLink() ?: return
        web.loadUrl(resumeAt)
    }

    private fun allowCutoutArea() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun hideSystemBars() {
        window.decorView.windowInsetsController?.hide(WindowInsets.Type.systemBars())
        if (::container.isInitialized) container.requestApplyInsets()
    }

    private fun retreatTowardLanding() {
        if (!::web.isInitialized) return
        pinLandingPane()
        val home = landingUrl
        val current = web.url
        if (current.isNullOrEmpty() || current == BLANK) return
        if (home != null && samePane(current, home)) return
        val list = web.copyBackForwardList()
        val idx = list.currentIndex
        var homeIdx = -1
        if (home != null) {
            for (i in 0 until list.size) {
                val item = list.getItemAtIndex(i)?.url ?: continue
                if (samePane(item, home)) {
                    homeIdx = i
                    break
                }
            }
        }
        if (homeIdx >= 0 && idx > 0 && idx - 1 < homeIdx) {
            web.goBackOrForward(homeIdx - idx)
            return
        }
        if (web.canGoBack()) {
            web.goBack()
            return
        }
        if (home != null && !samePane(current, home)) web.loadUrl(home)
    }

    private fun pinLandingPane() {
        if (landingUrl != null) return
        if (!::web.isInitialized) return
        val now = settledUrl ?: web.url ?: return
        if (now.isEmpty() || now == BLANK) return
        val site = siteKey(now)
        val list = web.copyBackForwardList()
        var firstOnSite: String? = null
        for (i in 0 until list.size) {
            val item = list.getItemAtIndex(i)?.url ?: continue
            if (item == BLANK) continue
            if (siteKey(item) == site) {
                firstOnSite = item
                break
            }
        }
        landingUrl = firstOnSite ?: now
    }

    private fun siteKey(url: String): String {
        val host = runCatching { Uri.parse(url).host }.getOrNull()
            ?.lowercase()
            ?.removePrefix("www.")
            ?: return url
        val parts = host.split('.')
        return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else host
    }

    private fun samePane(a: String, b: String): Boolean {
        fun strip(raw: String): String {
            var s = raw
            val hash = s.indexOf('#')
            if (hash >= 0) s = s.substring(0, hash)
            if (s.endsWith('/') && s.count { it == '/' } > 2) s = s.dropLast(1)
            return s
        }
        return strip(a) == strip(b)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hideSystemBars()
        container.requestApplyInsets()
        if (::tide.isInitialized) tide.afterTurn()
    }

    /**
     * Cutout is applied natively on the shell. Do not rewrite viewport or
     * padding/margin on html/body/#app — that strips partner frames.
     */
    private fun injectCutSheet() {
        val js = """(function(){
          if(window.__oxCutBound) return; window.__oxCutBound=1;
        })();"""
        runCatching { web.evaluateJavascript(js, null) }
    }

    private fun injectTideSheet() {
        if (!::tide.isInitialized) return
        runCatching { web.evaluateJavascript(tide.sheet, null) }
    }

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    companion object {
        const val EXTRA_TARGET_URL = "ox_glass_href"
        private const val TAG = "OxbowGlass"
        private const val BLANK = "about:blank"
        private val WEB_SCHEMES = setOf("http", "https", "about", "data", "blob", "file", "javascript")
        private val NETWORK_ERRORS = setOf(-2, -6, -7, -8, -11)
    }
}
