package com.luckylakecatch.lakecatchgame.inlet

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.MainActivity
import com.luckylakecatch.lakecatchgame.inlet.guard.InletUrlGate
import com.luckylakecatch.lakecatchgame.inlet.kind.InletMode
import com.luckylakecatch.lakecatchgame.inlet.kind.InletReply
import com.luckylakecatch.lakecatchgame.inlet.mark.InletMark
import com.luckylakecatch.lakecatchgame.inlet.pane.CoveLoadPane
import com.luckylakecatch.lakecatchgame.inlet.pane.CoveShellTheme
import com.luckylakecatch.lakecatchgame.inlet.pane.hideSystemBars
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletAsk
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletBeacon
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletHandoff
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletLink
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletTrack
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Launcher / router.
 *
 * Pending + no adapter → offline on frame one.
 * Pending + online → ignite AF → config POST → web | game.
 * Web returning → push URL > config POST > cached URL > offline.
 * Native → game immediately, zero network.
 *
 * Native is persisted only when the endpoint answered AND attribution
 * was non-empty.
 */
class InletPortalActivity : ComponentActivity() {

    private lateinit var vault: InletVault
    private lateinit var link: InletLink
    private lateinit var gate: InletAsk

    private val tracker: InletTrack
        get() = (application as InletBoot).tracker

    private var progress by mutableFloatStateOf(0.05f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        vault = InletVault(this)
        link = InletLink(this)
        gate = InletAsk()
        InletBeacon.ensureChannel(this)

        val mode = resolveMode()
        val pushUrl = InletBeacon.extractUrl(intent)

        if (pushUrl != null && mode == InletMode.Web && InletHandoff.offer(pushUrl)) {
            info("warm push handed to the live shell")
            finish()
            return
        }

        if (mode == InletMode.Pending && pushUrl == null && !link.hasAnyAdapter()) {
            info("first run with no link, offline first frame")
            startActivity(Intent(this, InletOfflineActivity::class.java))
            finish()
            return
        }

        if (pushUrl != null && mode != InletMode.Native) vault.stashPushLink(pushUrl)

        setContent {
            CoveShellTheme {
                CoveLoadPane(progress = progress)
            }
        }

        lifecycleScope.launch { route(mode) }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hideSystemBars()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val pushUrl = InletBeacon.extractUrl(intent) ?: return

        when (vault.readMode()) {
            InletMode.Native -> info("push tap while native, game stays")
            InletMode.Web -> {
                if (InletHandoff.offer(pushUrl)) {
                    finish()
                } else {
                    openShell(pushUrl)
                }
            }
            InletMode.Pending -> vault.stashPushLink(pushUrl)
        }
    }

    private fun resolveMode(): InletMode {
        val stored = vault.readMode()
        if (stored != InletMode.Native) return stored
        if (BuildConfig.DEBUG && !BuildConfig.STICKY_VERDICT) {
            vault.writeMode(InletMode.Pending)
            info("native verdict cleared for this QA build")
            return InletMode.Pending
        }
        return stored
    }

    private suspend fun route(mode: InletMode) {
        if (BuildConfig.DEBUG && BuildConfig.PROBE_LINK.isNotEmpty()) {
            info("probe link configured, shell forced")
            progress = 1f
            openShell(BuildConfig.PROBE_LINK)
            return
        }

        if (mode == InletMode.Native) {
            openGame()
            return
        }
        progress = 0.12f

        if (!awaitConnection(mode)) return

        when (mode) {
            InletMode.Web -> resolveReturning()
            else -> resolveFirstLaunch()
        }
    }

    private suspend fun awaitConnection(mode: InletMode): Boolean {
        if (link.hasAnyAdapter()) return true

        val arrived = withTimeoutOrNull(InletMark.CONNECT_GRACE_MS) {
            link.statusStream().first { it == InletLink.Status.Online }
        } != null
        if (arrived) return true

        val resume = if (mode == InletMode.Web && vault.hasUsableLink()) {
            vault.readCachedLink()
        } else {
            null
        }
        startActivity(
            Intent(this, InletOfflineActivity::class.java).apply {
                if (!resume.isNullOrEmpty()) {
                    putExtra(InletOfflineActivity.EXTRA_RESUME_URL, resume)
                }
            },
        )
        finish()
        return false
    }

    private suspend fun resolveFirstLaunch() {
        tracker.ignite(this)
        tracker.retrace(this)
        progress = 0.35f

        val reply = askBackend(firstLaunch = true)
        progress = 0.95f

        if (reply.allowed && reply.hasLink) {
            commitWeb(reply)
            progress = 1f
            openShell(reply.link)
            return
        }

        when {
            !reply.answered ->
                info("endpoint unreachable, game for now, decision left open")
            !tracker.hasAttributionData() ->
                info("nothing behind the answer, game for now, decision left open")
            !BuildConfig.STICKY_VERDICT ->
                info("backend ruled native; not persisted (QA build)")
            else -> {
                vault.writeMode(InletMode.Native)
                info("backend ruled native (${reply.note})")
            }
        }
        progress = 1f
        openGame()
    }

    private suspend fun resolveReturning() {
        val pushed = InletUrlGate.sanitize(vault.takePushLink())
        if (pushed != null) {
            openShell(pushed)
            return
        }

        tracker.ignite(this)
        tracker.retrace(this)
        progress = 0.45f

        val reply = askBackend(firstLaunch = false)
        progress = 0.95f

        val cached = vault.readCachedLink()
        when {
            reply.allowed && reply.hasLink -> {
                commitWeb(reply)
                progress = 1f
                openShell(reply.link)
            }
            !cached.isNullOrEmpty() -> {
                progress = 1f
                openShell(cached)
            }
            else -> {
                startActivity(Intent(this, InletOfflineActivity::class.java))
                finish()
            }
        }
    }

    private suspend fun askBackend(firstLaunch: Boolean): InletReply {
        val body = withContext(Dispatchers.IO) {
            tracker.collectBody(firstLaunch)
        }
        gate.decorate(body, this, tracker)
        progress = if (firstLaunch) 0.7f else 0.75f
        return gate.query(body)
    }

    private fun commitWeb(reply: InletReply) {
        vault.writeMode(InletMode.Web)
        reply.link?.let(vault::writeCachedLink)
        vault.writeLinkTtl(reply.ttl ?: 0L)
    }

    private fun openShell(url: String?) {
        val target = InletUrlGate.sanitize(url)
        if (target == null) {
            openGame()
            return
        }
        val offerInvite = (BuildConfig.DEBUG && BuildConfig.FORCE_INVITE) ||
            vault.shouldOfferInvite(this)

        val next = if (offerInvite) {
            Intent(this, InletInviteActivity::class.java)
                .putExtra(InletInviteActivity.EXTRA_TARGET_URL, target)
        } else {
            Intent(this, InletShellActivity::class.java)
                .putExtra(InletShellActivity.EXTRA_TARGET_URL, target)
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

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    private companion object {
        const val TAG = "InletPortal"
    }
}
