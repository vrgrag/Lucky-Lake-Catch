package com.luckylakecatch.lakecatchgame.inlet.pipe

import android.os.Build
import com.luckylakecatch.lakecatchgame.inlet.crypt.InletPacked
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Shared Chrome-on-Android UA for OkHttp and the WebView.
 * No appid/appname suffix — this is not a Zeus/Magma slot wrapper.
 */
object InletAgent {

    val value: String by lazy(::build)

    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(11, TimeUnit.SECONDS)
            .readTimeout(16, TimeUnit.SECONDS)
            .callTimeout(22, TimeUnit.SECONDS)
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
        val chrome = InletPacked.chromeVersion().ifEmpty { "147.0.7727.137" }
        val webkit = InletPacked.webkitVersion().ifEmpty { "537.36" }
        val release = Build.VERSION.RELEASE ?: "14"
        val manufacturer = (Build.MANUFACTURER ?: "Google")
            .replaceFirstChar { it.uppercaseChar() }
        val model = Build.MODEL ?: "Pixel 8"
        val buildTag = (Build.ID ?: "UP1A").take(20)

        return "Mozilla/5.0 (Linux; Android $release; $manufacturer $model Build/$buildTag) " +
            "AppleWebKit/$webkit (KHTML, like Gecko) " +
            "Chrome/$chrome Mobile Safari/$webkit"
    }
}
