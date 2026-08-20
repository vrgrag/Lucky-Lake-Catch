package com.luckylakecatch.lakecatchgame.inlet

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.luckylakecatch.lakecatchgame.inlet.mark.InletMark
import com.luckylakecatch.lakecatchgame.inlet.pane.CoveOfflinePane
import com.luckylakecatch.lakecatchgame.inlet.pane.CoveShellTheme
import com.luckylakecatch.lakecatchgame.inlet.pane.handoff
import com.luckylakecatch.lakecatchgame.inlet.pane.hideSystemBars
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletBeacon
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletLink
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletVault
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class JettyLostActivity : ComponentActivity() {

    private lateinit var link: InletLink
    private var resumeUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        link = InletLink(this)
        resumeUrl = intent.getStringExtra(EXTRA_RESUME_URL)

        setContent {
            CoveShellTheme {
                var busy by remember { mutableStateOf(false) }
                CoveOfflinePane(
                    busy = busy,
                    onRetry = {
                        if (!busy) {
                            busy = true
                            lifecycleScope.launch {
                                if (!attemptResume()) busy = false
                            }
                        }
                    },
                )
            }
        }

        lifecycleScope.launch {
            link.statusStream().collect { status ->
                if (status == InletLink.Status.Online) attemptResume()
            }
        }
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

    private suspend fun attemptResume(): Boolean {
        if (!link.isReachable()) return false
        if (resumeUrl.isNullOrEmpty()) {
            withTimeoutOrNull(InletMark.TOKEN_PREFETCH_MS) { InletBeacon.fetchToken() }
                ?.let { InletVault(this).writePushToken(it) }
        }
        val saved = resumeUrl
        val next = if (!saved.isNullOrEmpty()) {
            Intent(this, JettyBrowseActivity::class.java)
                .putExtra(JettyBrowseActivity.EXTRA_TARGET_URL, saved)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } else {
            Intent(this, JettyLaunchActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        handoff(next)
        return true
    }

    companion object {
        const val EXTRA_RESUME_URL = "jetty_resume_url"
    }
}
