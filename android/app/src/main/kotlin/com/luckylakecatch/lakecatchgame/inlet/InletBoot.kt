package com.luckylakecatch.lakecatchgame.inlet

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.inlet.pipe.InletTrack

/**
 * Process entry. Firebase + AppsFlyer [InletTrack.prime] happen here so
 * the SDK sees the first Activity foreground. [InletTrack.ignite] waits
 * until the router has a live connection.
 */
class InletBoot : Application() {

    lateinit var tracker: InletTrack
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
            .onFailure { warn("Firebase unavailable: ${it.message}") }
        tracker = InletTrack(this)
        tracker.prime()
    }

    private fun warn(message: String) {
        if (BuildConfig.DEBUG) Log.w(TAG, message)
    }

    private companion object {
        const val TAG = "InletBoot"
    }
}
