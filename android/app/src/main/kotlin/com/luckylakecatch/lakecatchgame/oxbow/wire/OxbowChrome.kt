package com.luckylakecatch.lakecatchgame.oxbow.wire

import android.os.Build
import com.luckylakecatch.lakecatchgame.oxbow.mix.OxbowHidden
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * One Chrome-on-Android UA for config, GCD and WebView.
 * Chrome 149+, no `; wv`, no okhttp/Dart, no appid/appname.
 */
internal object OxbowChrome {

    val value: String by lazy(::build)

    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(16, TimeUnit.SECONDS)
            .callTimeout(21, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request: Request = chain.request()
                chain.proceed(
                    if (request.header("User-Agent") == null) {
                        request.newBuilder().header("User-Agent", value).build()
                    } else {
                        request
                    },
                )
            }
            .build()
    }

    private fun build(): String {
        val chrome = OxbowHidden.chromeVersion().ifEmpty { "149.0.7834.61" }
        val webkit = OxbowHidden.webkitVersion().ifEmpty { "537.36" }
        val release = Build.VERSION.RELEASE ?: "14"
        val manufacturer = (Build.MANUFACTURER ?: "Google").replaceFirstChar { it.uppercaseChar() }
        val model = Build.MODEL ?: "Pixel 8"
        val buildTag = (Build.ID ?: "AP3A").take(18)
        return "Mozilla/5.0 (Linux; Android $release; $manufacturer $model Build/$buildTag) " +
            "AppleWebKit/$webkit (KHTML, like Gecko) " +
            "Chrome/$chrome Mobile Safari/$webkit"
    }
}
