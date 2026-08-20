package com.luckylakecatch.lakecatchgame.inlet

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.R
import com.luckylakecatch.lakecatchgame.inlet.guard.InletUrlGate
import com.luckylakecatch.lakecatchgame.inlet.mark.InletMark
import com.luckylakecatch.lakecatchgame.inlet.pane.hideSystemBars
import com.luckylakecatch.lakecatchgame.inlet.pane.quietLaunch
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletAgent
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletHandoff
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletLink
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletVault
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen WebView shell. Cutout-only padding, immersive bars,
 * pin-to-preland back, cookie flush, file chooser, redirect recovery.
 */
class JettyBrowseActivity : ComponentActivity() {

    private lateinit var container: FrameLayout
    private lateinit var web: WebView
    private lateinit var vault: InletVault
    private lateinit var link: InletLink

    private var settledUrl: String? = null
    private var landingUrl: String? = null
    private var deepestHop: String? = null
    private var redirectRetries = 0
    private var entryPointRetried = false
    private var rendererRecoveries = 0
    private var loadFailed = false
    private var chainSettled = false
    private var pageFinished = false
    private var progressDone = false
    private var revealGeneration = 0

    private var cover: View? = null
    private var coverTimer: Job? = null
    private var revealJob: Job? = null
    private var coverIsArt = false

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
        overridePendingTransition(0, 0)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        allowCutoutArea()

        vault = InletVault(this)
        link = InletLink(this)
        InletHandoff.shellAlive = true

        container = FrameLayout(this)
        container.setBackgroundColor(COVER_ABYSS)
        container.fitsSystemWindows = false
        setContentView(container)
        installInsetRule()
        goFullscreen()

        buildWebView()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    retreatTowardLanding()
                }
            },
        )

        val initial = resolveInitialUrl()
        if (initial == null) {
            info("no URL to load, finishing")
            finish()
            return
        }

        raiseCover()
        web.loadUrl(initial)

        watchConnectivity()
        startHeartbeat()

        lifecycleScope.launch {
            delay(InletMark.SAFE_AREA_DELAY_MS)
            injectSafeAreaKill()
        }
    }

    private fun resolveInitialUrl(): String? {
        val fromIntent = intent.getStringExtra(EXTRA_TARGET_URL)
        val pushed = vault.takePushLink()
        return InletUrlGate.sanitize(pushed)
            ?: InletUrlGate.sanitize(fromIntent)
            ?: InletUrlGate.sanitize(vault.readCachedLink())
    }

    override fun onStart() {
        super.onStart()
        leftForOffline = false
        InletHandoff.attach { url ->
            runOnUiThread { runCatching { web.loadUrl(url) } }
        }
        InletHandoff.drain()?.let { url ->
            info("parked push URL delivered")
            runCatching { web.loadUrl(url) }
        }
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        goFullscreen()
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
        if (hasFocus) goFullscreen()
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    override fun onStop() {
        InletHandoff.detach()
        super.onStop()
    }

    override fun onDestroy() {
        InletHandoff.detach()
        InletHandoff.shellAlive = false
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

        val pushed = InletUrlGate.sanitize(vault.takePushLink())
            ?: InletUrlGate.sanitize(intent.getStringExtra(EXTRA_TARGET_URL))
            ?: return

        val current = web.url
        if (current.isNullOrEmpty() || current == BLANK || current != pushed) {
            info("new intent, loading target")
            landingUrl = null
            chainSettled = false
            raiseCover()
            web.loadUrl(pushed)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun buildWebView() {
        val view = WebView(this)
        val s: WebSettings = view.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.allowFileAccess = true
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
        s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        s.userAgentString = InletAgent.value
        s.setSupportMultipleWindows(false)
        s.javaScriptCanOpenWindowsAutomatically = true

        view.setBackgroundColor(Color.BLACK)
        view.visibility = View.INVISIBLE
        view.isHorizontalScrollBarEnabled = false
        view.isVerticalScrollBarEnabled = false
        view.webViewClient = pageClient
        view.webChromeClient = chromeClient

        web = view
        container.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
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

    private fun raiseCover() {
        coverTimer?.cancel()
        coverTimer = null
        revealJob?.cancel()
        revealJob = null
        pageFinished = false
        progressDone = false
        revealGeneration++

        if (::web.isInitialized) {
            web.visibility = View.INVISIBLE
        }

        val wantArt = !chainSettled
        cover?.let { existing ->
            if (coverIsArt == wantArt) {
                existing.animate().cancel()
                existing.alpha = 1f
                existing.visibility = View.VISIBLE
                return
            }
            existing.animate().cancel()
            coverHost().removeView(existing)
            cover = null
        }

        val frame = FrameLayout(this)
        frame.isClickable = true
        if (wantArt) {
            frame.setBackgroundColor(COVER_ABYSS)
            val art = ImageView(this)
            art.setImageResource(coverArt())
            art.scaleType = ImageView.ScaleType.CENTER_CROP
            frame.addView(
                art,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        } else {
            frame.setBackgroundColor(Color.BLACK)
        }

        val spinner = ProgressBar(this)
        spinner.isIndeterminate = true
        spinner.indeterminateTintList = ColorStateList.valueOf(COVER_ACCENT)
        val spinnerParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            if (wantArt) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.CENTER,
        )
        if (wantArt) {
            spinnerParams.bottomMargin = (56f * resources.displayMetrics.density).toInt()
        }
        frame.addView(spinner, spinnerParams)

        coverIsArt = wantArt
        cover = frame
        coverHost().addView(
            frame,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )

        coverTimer = lifecycleScope.launch {
            delay(InletMark.COVER_MAX_MS)
            if (cover === frame) {
                info("loading cover timed out")
                revealPage(immediate = true)
            }
        }
    }

    /**
     * Keep the black cover up through the whole redirect chain. Only peel it
     * off once the final document has both finished and reached 100%, and no
     * further main-frame hop has started for [CHAIN_SETTLE_MS].
     */
    private fun armReveal() {
        if (loadFailed || !pageFinished || !progressDone) return
        val generation = revealGeneration
        revealJob?.cancel()
        revealJob = lifecycleScope.launch {
            delay(InletMark.CHAIN_SETTLE_MS)
            if (generation != revealGeneration) return@launch
            if (loadFailed || !pageFinished || !progressDone) return@launch
            revealPage(immediate = false)
        }
    }

    private fun revealPage(immediate: Boolean) {
        val frame = cover
        coverTimer?.cancel()
        revealJob?.cancel()
        coverTimer = null
        revealJob = null
        sealChain()

        if (::web.isInitialized) {
            web.visibility = View.VISIBLE
        }

        if (frame == null) return
        cover = null
        if (immediate) {
            coverHost().removeView(frame)
            return
        }
        frame.animate().alpha(0f).setDuration(150L).withEndAction {
            coverHost().removeView(frame)
        }.start()
    }

    private fun dropCover(after: Long = 0L) {
        // Legacy entry point used by error / offline paths — force reveal.
        if (after <= 0L) {
            revealPage(immediate = true)
            return
        }
        val generation = revealGeneration
        revealJob?.cancel()
        revealJob = lifecycleScope.launch {
            delay(after)
            if (generation == revealGeneration) revealPage(immediate = false)
        }
    }

    private fun sealChain() {
        if (chainSettled) return
        chainSettled = true
        if (::web.isInitialized) pinLandingPane(web)
    }

    private fun coverHost(): FrameLayout = findViewById(android.R.id.content)

    private fun coverArt(): Int =
        if (isLandscape()) R.drawable.cove_boot_land else R.drawable.cove_boot_port

    private val pageClient = object : WebViewClient() {

        override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
            val target = req.url?.toString() ?: return false
            val scheme = target.substringBefore(':').lowercase()

            if (req.isForMainFrame && req.hasGesture()) sealChain()

            return when {
                scheme in WEB_SCHEMES -> {
                    val upgraded = InletUrlGate.sanitize(target)
                    if (req.isForMainFrame && upgraded != null && upgraded != target) {
                        info("cleartext hop upgraded to https")
                        deepestHop = upgraded
                        view.post { if (!isFinishing && !isDestroyed) view.loadUrl(upgraded) }
                        true
                    } else {
                        if (req.isForMainFrame) deepestHop = target
                        false
                    }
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
            pageFinished = false
            progressDone = false
            if (url != BLANK) deepestHop = url
            // Keep the previous document hidden for the whole redirect chain —
            // intermediate hops never paint, only the black spinner cover does.
            if (url != BLANK) raiseCover()
        }

        override fun onPageFinished(view: WebView, url: String) {
            if (loadFailed || url == BLANK) return
            redirectRetries = 0
            entryPointRetried = false
            settledUrl = url
            deepestHop = url
            CookieManager.getInstance().flush()
            injectSafeAreaKill()
            injectKeyboardScrollFix()
            pageFinished = true
            armReveal()
        }

        override fun onReceivedError(
            view: WebView,
            req: WebResourceRequest,
            err: WebResourceError,
        ) {
            if (!req.isForMainFrame) return
            loadFailed = true

            val code = err.errorCode
            val description = runCatching { err.description?.toString() }.getOrNull().orEmpty()
            info("main-frame error $code on ${req.url?.host}")

            if (code == ERROR_UNSUPPORTED_SCHEME) {
                dropCover(0L)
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

            dropCover(0L)
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            info("render process gone, crashed=${detail.didCrash()}")
            if (isFinishing || view !== web) {
                runCatching { view.destroy() }
                return true
            }
            if (rendererRecoveries >= InletMark.RENDERER_RECOVERY_MAX) {
                goOffline("renderer recovery budget exhausted")
                return true
            }
            rendererRecoveries++
            replaceWebView()
            return true
        }
    }

    private val chromeClient = object : WebChromeClient() {

        override fun onProgressChanged(view: WebView, newProgress: Int) {
            if (newProgress < 100 || view.url == BLANK) return
            progressDone = true
            armReveal()
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            request.grant(request.resources)
        }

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
        if (redirectRetries < InletMark.REDIRECT_RETRY_MAX) {
            redirectRetries++
            info("redirect loop, resume attempt $redirectRetries")
            queueLoad(view, deepestHop ?: failedUrl)
            return
        }

        val entryPoint = vault.readCachedLink()
        if (!entryPointRetried && !entryPoint.isNullOrEmpty() && entryPoint != deepestHop) {
            entryPointRetried = true
            info("redirect budget spent, retrying the configured entry point")
            queueLoad(view, entryPoint)
            return
        }

        info("redirect chain unresolvable, handing the page back")
        dropCover(0L)
    }

    private fun queueLoad(view: WebView, url: String) {
        view.postDelayed({
            if (!isFinishing && !isDestroyed) view.loadUrl(url)
        }, RETRY_PAUSE_MS)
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
        InletUrlGate.sanitize(fallback)?.let { web.loadUrl(it) }
    }

    private fun launchOrIgnore(intent: Intent): Boolean =
        runCatching { startActivity(intent) }.isSuccess

    private fun watchConnectivity() {
        lifecycleScope.launch {
            link.statusStream().collect { status ->
                if (status == InletLink.Status.Offline) goOffline("default network lost")
            }
        }
    }

    private fun startHeartbeat() {
        lifecycleScope.launch {
            while (true) {
                delay(InletMark.HEARTBEAT_MS)
                if (!resumed || leftForOffline) continue
                if (!link.isReachable()) goOffline("network unreachable")
            }
        }
    }

    private fun goOffline(why: String) {
        if (leftForOffline) return
        if (!resumed) {
            offlineDeferred = true
            info("offline while backgrounded ($why), deferred to resume")
            return
        }
        leftForOffline = true
        info("offline ($why)")

        val resumeAt = settledUrl ?: web.url
        runCatching {
            web.stopLoading()
            web.loadUrl(BLANK)
        }
        quietLaunch(
            Intent(this, JettyLostActivity::class.java).apply {
                if (!resumeAt.isNullOrEmpty() && resumeAt != BLANK) {
                    putExtra(JettyLostActivity.EXTRA_RESUME_URL, resumeAt)
                }
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
        )
    }

    private fun restoreAfterLoss() {
        val current = web.url
        if (!current.isNullOrEmpty() && current != BLANK) return
        val resumeAt = settledUrl ?: deepestHop ?: vault.readCachedLink() ?: return
        info("link back after a loss, reloading")
        web.loadUrl(resumeAt)
    }

    private fun allowCutoutArea() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun goFullscreen() {
        hideSystemBars()
        if (::container.isInitialized) container.requestApplyInsets()
    }

    private fun pinLandingPane(view: WebView) {
        val current = view.url ?: return
        val siteDomain = registeredDomain(current) ?: return
        val list = view.copyBackForwardList()
        for (i in 0 until list.size) {
            val candidate = list.getItemAtIndex(i)?.url ?: continue
            if (registeredDomain(candidate) == siteDomain) {
                landingUrl = candidate
                info("landing pinned: $candidate")
                return
            }
        }
        landingUrl = current
        info("landing pinned (no tracker match): $current")
    }

    private fun retreatTowardLanding() {
        if (!::web.isInitialized) return
        val home = landingUrl
        val current = web.url
        if (current.isNullOrEmpty() || current == BLANK) return
        if (home != null && samePage(current, home)) return

        val list = web.copyBackForwardList()
        val idx = list.currentIndex
        var homeIdx = -1
        if (home != null) {
            for (i in 0 until list.size) {
                val item = list.getItemAtIndex(i)?.url ?: continue
                if (samePage(item, home)) {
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
        if (home != null && !samePage(current, home)) {
            web.loadUrl(home)
        }
    }

    private fun registeredDomain(url: String): String? {
        val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return null
        val parts = host.trimEnd('.').split('.')
        return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else host
    }

    private fun samePage(a: String, b: String): Boolean {
        val cutA = a.indexOf('#').let { if (it >= 0) a.substring(0, it) else a }
        val cutB = b.indexOf('#').let { if (it >= 0) b.substring(0, it) else b }
        return cutA == cutB
    }

    private fun installInsetRule() {
        container.setOnApplyWindowInsetsListener { view, insets ->
            val safe = safeArea(insets)
            view.setPadding(safe[0], safe[1], safe[2], safe[3])
            insets
        }
        container.requestApplyInsets()
    }

    private fun safeArea(insets: WindowInsets): IntArray {
        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            insets.displayCutout
        } else {
            null
        }
        return intArrayOf(
            cutout?.safeInsetLeft ?: 0,
            cutout?.safeInsetTop ?: 0,
            cutout?.safeInsetRight ?: 0,
            cutout?.safeInsetBottom ?: 0,
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        goFullscreen()
        container.requestApplyInsets()
        if (coverIsArt) {
            ((cover as? FrameLayout)?.getChildAt(0) as? ImageView)?.setImageResource(coverArt())
        }
    }

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun injectSafeAreaKill() {
        val js = """(function () {
          if (window.__dockFit) return; window.__dockFit = true;
          var ID = '__dock_fit';
          var CSS = ':root{' +
              '--safe-area-inset-top:0px!important;' +
              '--safe-area-inset-right:0px!important;' +
              '--safe-area-inset-bottom:0px!important;' +
              '--safe-area-inset-left:0px!important;' +
              '--sat:0px!important;--sar:0px!important;' +
              '--sab:0px!important;--sal:0px!important;' +
              '--safe-top:0px!important;--safe-bottom:0px!important;' +
              '--safe-left:0px!important;--safe-right:0px!important;' +
            '}' +
            '.gameview-mobile-header,.app-header,.js-safe-top{' +
              'padding-top:0!important;margin-top:0!important;' +
            '}';
          function kbOpen(){
            if (!window.visualViewport) return false;
            return window.visualViewport.height < window.innerHeight * 0.75;
          }
          function apply(){
            if (kbOpen()) return;
            var head = document.head || document.documentElement; if (!head) return;
            var m = document.querySelector('meta[name="viewport"]');
            if (!m) {
              m = document.createElement('meta');
              m.setAttribute('name','viewport');
              m.setAttribute('content','width=device-width, initial-scale=1, viewport-fit=contain');
              head.appendChild(m);
            } else if (!/viewport-fit\s*=\s*contain/i.test(m.getAttribute('content')||'')) {
              var c = (m.getAttribute('content')||'').replace(/,?\s*viewport-fit\s*=\s*\w+/ig,'').trim();
              m.setAttribute('content', c + (c ? ', ' : '') + 'viewport-fit=contain');
            }
            var s = document.getElementById(ID);
            if (!s) { s = document.createElement('style'); s.id = ID; head.appendChild(s); }
            if (s.textContent !== CSS) s.textContent = CSS;
            if (head.lastElementChild !== s) head.appendChild(s);
          }
          apply();
          ['pushState','replaceState'].forEach(function (fn) {
            var o = history[fn]; history[fn] = function () {
              var r = o.apply(this, arguments);
              setTimeout(apply, 80); setTimeout(apply, 400); return r;
            };
          });
          window.addEventListener('popstate', function(){ setTimeout(apply, 80); });
          setInterval(apply, 2500);
        })();""".trimIndent()
        runCatching { web.evaluateJavascript(js, null) }
    }

    private fun injectKeyboardScrollFix() {
        val js = """(function(){
          if (window.__dockKb) return; window.__dockKb = true;
          document.addEventListener('focusin', function(e){
            var el = e.target;
            if (!el || (el.tagName !== 'INPUT' && el.tagName !== 'TEXTAREA')) return;
            setTimeout(function(){
              try { el.scrollIntoView({behavior:'auto',block:'center',inline:'nearest'}); } catch(_){}
            }, 350);
          });
        })();""".trimIndent()
        runCatching { web.evaluateJavascript(js, null) }
    }

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    companion object {
        const val EXTRA_TARGET_URL = "jetty_target_url"

        private const val TAG = "JettyBrowse"
        private const val BLANK = "about:blank"
        private const val RETRY_PAUSE_MS = 70L
        private const val COVER_ACCENT = 0xFFFFC53D.toInt()
        private const val COVER_ABYSS = 0xFF05243D.toInt()

        private val WEB_SCHEMES =
            setOf("http", "https", "about", "data", "blob", "file", "javascript")

        private val NETWORK_ERRORS = setOf(-2, -6, -7, -8, -11)
    }
}
