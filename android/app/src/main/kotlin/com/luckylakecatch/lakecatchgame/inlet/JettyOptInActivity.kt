package com.luckylakecatch.lakecatchgame.inlet

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import com.luckylakecatch.lakecatchgame.inlet.pane.CoveInvitePane
import com.luckylakecatch.lakecatchgame.inlet.pane.CoveShellTheme
import com.luckylakecatch.lakecatchgame.inlet.pane.handoff
import com.luckylakecatch.lakecatchgame.inlet.pane.hideSystemBars
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletVault

class JettyOptInActivity : ComponentActivity() {

    private lateinit var vault: InletVault
    private var targetUrl: String? = null

    private val askOs = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) vault.markPushAllowed(true) else vault.markPushBlockedByOs()
        proceed()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        vault = InletVault(this)
        targetUrl = intent.getStringExtra(EXTRA_TARGET_URL)

        setContent {
            CoveShellTheme {
                CoveInvitePane(
                    onAccept = ::onAccept,
                    onSkip = {
                        vault.armInviteCooldown()
                        proceed()
                    },
                )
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

    private fun onAccept() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            vault.markPushAllowed(true)
            proceed()
            return
        }
        if (vault.osGranted()) {
            vault.markPushAllowed(true)
            proceed()
            return
        }
        vault.markOsAsked()
        askOs.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun proceed() {
        handoff(
            Intent(this, JettyBrowseActivity::class.java)
                .putExtra(JettyBrowseActivity.EXTRA_TARGET_URL, targetUrl)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
        )
    }

    companion object {
        const val EXTRA_TARGET_URL = "jetty_invite_target"
    }
}
