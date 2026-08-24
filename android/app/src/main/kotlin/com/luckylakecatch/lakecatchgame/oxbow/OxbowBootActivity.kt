package com.luckylakecatch.lakecatchgame.oxbow

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowInsets
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.MainActivity
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowIds
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowLane
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowVerdict
import com.luckylakecatch.lakecatchgame.oxbow.face.OxbowLoadView
import com.luckylakecatch.lakecatchgame.oxbow.lock.OxbowHref
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowAf
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowDrop
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowKeep
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowPass
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowPost
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowReach
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class OxbowBootActivity : ComponentActivity() {

    private lateinit var vault: OxbowKeep
    private lateinit var link: OxbowReach
    private lateinit var gate: OxbowPost
    private lateinit var loadView: OxbowLoadView

    private val tracker: OxbowAf
        get() = (application as OxbowApp).tracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()

        vault = OxbowKeep(this)
        link = OxbowReach(this)
        gate = OxbowPost()
        OxbowDrop.ensureChannel(this)

        val lane = vault.readLane()
        val pushUrl = OxbowDrop.extractUrl(intent)

        if (pushUrl != null && lane == OxbowLane.Web && OxbowPass.offer(pushUrl)) {
            info("warm push handed to live shell")
            finish()
            return
        }

        if (lane == OxbowLane.Pending && pushUrl == null && !link.hasAnyAdapter()) {
            info("first run offline, still screen first frame")
            startActivity(Intent(this, OxbowShoreActivity::class.java))
            finish()
            return
        }

        if (pushUrl != null && lane != OxbowLane.Native) vault.stashPushLink(pushUrl)

        loadView = OxbowLoadView(this)
        setContentView(loadView)
        lifecycleScope.launch { route(lane) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val pushUrl = OxbowDrop.extractUrl(intent) ?: return
        when (vault.readLane()) {
            OxbowLane.Native -> info("push tap while native, game stays")
            OxbowLane.Web -> {
                if (OxbowPass.offer(pushUrl)) finish()
                else openShell(pushUrl)
            }
            OxbowLane.Pending -> vault.stashPushLink(pushUrl)
        }
    }

    private suspend fun route(lane: OxbowLane) {
        if (lane == OxbowLane.Native) {
            openGame()
            return
        }
        loadView.progress = 0.14f
        if (!awaitConnection(lane)) return
        when (lane) {
            OxbowLane.Web -> resolveReturning()
            else -> resolveFirstLaunch()
        }
    }

    private suspend fun awaitConnection(lane: OxbowLane): Boolean {
        if (link.hasAnyAdapter()) return true
        val arrived = withTimeoutOrNull(OxbowIds.CONNECT_GRACE_MS) {
            link.statusStream().first { it == OxbowReach.Status.Online }
        } != null
        if (arrived) return true
        val resume = if (lane == OxbowLane.Web && vault.hasUsableLink()) {
            vault.readCachedLink()
        } else {
            null
        }
        startActivity(
            Intent(this, OxbowShoreActivity::class.java).apply {
                if (!resume.isNullOrEmpty()) putExtra(OxbowShoreActivity.EXTRA_RESUME_URL, resume)
            },
        )
        finish()
        return false
    }

    private suspend fun resolveFirstLaunch() {
        tracker.ignite(this)
        tracker.retrace(this)
        loadView.progress = 0.4f
        val reply = askBackend(firstLaunch = true)
        loadView.progress = 0.96f
        if (reply.allowed && reply.hasLink) {
            commitWeb(reply)
            loadView.progress = 1f
            openShell(reply.link)
            return
        }
        when {
            !reply.answered -> info("endpoint unreachable, game for now, lane left open")
            !tracker.hasAttributionData() -> info("empty attribution, game for now, lane left open")
            else -> {
                vault.writeLane(OxbowLane.Native)
                info("backend ruled native (${reply.note})")
            }
        }
        loadView.progress = 1f
        openGame()
    }

    private suspend fun resolveReturning() {
        val pushed = OxbowHref.pick(vault.takePushLink())
        if (pushed != null) {
            openShell(pushed)
            return
        }
        tracker.ignite(this)
        tracker.retrace(this)
        loadView.progress = 0.5f
        val reply = askBackend(firstLaunch = false)
        loadView.progress = 0.96f
        val cached = vault.readCachedLink()
        when {
            reply.allowed && reply.hasLink -> {
                commitWeb(reply)
                loadView.progress = 1f
                openShell(reply.link)
            }
            !cached.isNullOrEmpty() -> {
                loadView.progress = 1f
                openShell(cached)
            }
            else -> {
                startActivity(Intent(this, OxbowShoreActivity::class.java))
                finish()
            }
        }
    }

    private suspend fun askBackend(firstLaunch: Boolean): OxbowVerdict {
        val body = withContext(Dispatchers.IO) {
            tracker.collectBody(firstLaunch).also { gate.decorate(it, this@OxbowBootActivity, tracker) }
        }
        loadView.progress = if (firstLaunch) 0.74f else 0.8f
        return gate.query(body)
    }

    private fun commitWeb(reply: OxbowVerdict) {
        vault.writeLane(OxbowLane.Web)
        reply.link?.let(vault::writeCachedLink)
        vault.writeLinkTtl(reply.ttl ?: 0L)
    }

    private fun openShell(url: String?) {
        val target = OxbowHref.pick(url)
        if (target == null) {
            openGame()
            return
        }
        val next = if (vault.shouldOfferInvite(this)) {
            Intent(this, OxbowRippleActivity::class.java)
                .putExtra(OxbowRippleActivity.EXTRA_TARGET_URL, target)
        } else {
            Intent(this, OxbowGlassActivity::class.java)
                .putExtra(OxbowGlassActivity.EXTRA_TARGET_URL, target)
        }
        startActivity(next.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    private fun openGame() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.setDecorFitsSystemWindows(false)
        window.decorView.windowInsetsController?.hide(WindowInsets.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    private companion object {
        const val TAG = "OxbowBoot"
    }
}
