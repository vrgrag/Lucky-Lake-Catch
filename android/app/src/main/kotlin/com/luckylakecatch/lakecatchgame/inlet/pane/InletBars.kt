package com.luckylakecatch.lakecatchgame.inlet.pane

import android.app.Activity
import android.content.Intent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Status and navigation bars both hidden. A swipe from either edge
 * brings them back transiently, so nothing the OS offers is taken away.
 *
 * Re-apply from onCreate, onResume, onWindowFocusChanged and
 * onConfigurationChanged — OEM shells and every transient swipe put the
 * bars back.
 */
fun Activity.hideSystemBars() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
}

/** Instant hand-off so the dark windowBackground never flashes between panes. */
fun Activity.handoff(intent: Intent, finishSelf: Boolean = true) {
    startActivity(intent)
    overridePendingTransition(0, 0)
    if (finishSelf) finish()
}

fun Activity.quietLaunch(intent: Intent) {
    startActivity(intent)
    overridePendingTransition(0, 0)
}
