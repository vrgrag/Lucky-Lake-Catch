package com.luckylakecatch.lakecatchgame.inlet.pane

import android.app.Activity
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
