package com.luckylakecatch.lakecatchgame.oxbow

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.luckylakecatch.lakecatchgame.oxbow.face.OxbowShoreView
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowDrop
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowKeep
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowReach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class OxbowShoreActivity : ComponentActivity() {

    private lateinit var link: OxbowReach
    private lateinit var shoreView: OxbowShoreView
    private var resumeUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        link = OxbowReach(this)
        resumeUrl = intent.getStringExtra(EXTRA_RESUME_URL)
        shoreView = OxbowShoreView(this) {
            if (!shoreView.busy) {
                shoreView.busy = true
                lifecycleScope.launch {
                    if (!attemptResume()) shoreView.busy = false
                }
            }
        }
        setContentView(shoreView)
        lifecycleScope.launch {
            link.statusStream().collect { status ->
                if (status == OxbowReach.Status.Online) attemptResume()
            }
        }
    }

    private suspend fun attemptResume(): Boolean {
        if (!link.isReachable()) return false
        withTimeoutOrNull(2_800L) { OxbowDrop.fetchToken() }
            ?.also { OxbowKeep(this).writePushToken(it) }
        val saved = resumeUrl
        val next = if (!saved.isNullOrEmpty()) {
            Intent(this, OxbowGlassActivity::class.java)
                .putExtra(OxbowGlassActivity.EXTRA_TARGET_URL, saved)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } else {
            Intent(this, OxbowBootActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(next)
        finish()
        return true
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

    companion object {
        const val EXTRA_RESUME_URL = "ox_shore_href"
    }
}
