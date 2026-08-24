package com.luckylakecatch.lakecatchgame.oxbow

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.oxbow.wire.OxbowAf

class OxbowApp : Application() {

    lateinit var tracker: OxbowAf
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
            .onFailure { if (BuildConfig.DEBUG) Log.w(TAG, "Firebase unavailable: ${it.message}") }
        tracker = OxbowAf(this)
        tracker.prime()
    }

    private companion object {
        const val TAG = "OxbowApp"
    }
}
