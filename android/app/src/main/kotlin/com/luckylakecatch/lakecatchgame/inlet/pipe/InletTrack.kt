package com.luckylakecatch.lakecatchgame.inlet.pipe

import android.app.Activity
import android.content.Context
import android.util.Log
import com.appsflyer.AppsFlyerConversionListener
import com.appsflyer.AppsFlyerLib
import com.appsflyer.deeplink.DeepLinkListener
import com.appsflyer.deeplink.DeepLinkResult
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.inlet.mark.InletMark
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AppsFlyer split: [prime] in Application (no network), [ignite] after
 * connectivity. No GCD v4.0 re-check — the 6.x conversion map already
 * is that result.
 */
class InletTrack(private val ctx: Context) {

    private val primed = AtomicBoolean(false)
    private val started = AtomicBoolean(false)

    @Volatile private var conversion = CompletableDeferred<Map<String, Any?>>()
    @Volatile private var settled: Map<String, Any?>? = null
    @Volatile private var retraced = false

    private val deepLinkBag = linkedMapOf<String, Any?>()
    private val deepLink = CompletableDeferred<Unit>()

    fun prime() {
        if (!primed.compareAndSet(false, true)) return

        val key = InletMark.attributionKey
        if (key.isEmpty()) {
            warn("no attribution key packed — map stays empty")
            resolveEmpty()
            return
        }

        val wired = runCatching {
            val af = AppsFlyerLib.getInstance()
            af.setDebugLog(BuildConfig.DEBUG)
            af.subscribeForDeepLink(deepLinkListener)
            af.init(key, conversionListener, ctx.applicationContext)
        }
        if (wired.isFailure) {
            warn("SDK refused to wire: ${wired.exceptionOrNull()?.message}")
            resolveEmpty()
        }
    }

    fun ignite(host: Activity) {
        prime()
        if (InletMark.attributionKey.isEmpty()) return
        if (!started.compareAndSet(false, true)) return

        val lit = runCatching { AppsFlyerLib.getInstance().start(host) }
        if (lit.isFailure) {
            warn("SDK refused to start: ${lit.exceptionOrNull()?.message}")
            resolveEmpty()
        }
    }

    fun retrace(host: Activity) {
        if (!started.get()) {
            ignite(host)
            return
        }
        val last = settled ?: return
        if (last.isNotEmpty()) return

        settled = null
        retraced = true
        conversion = CompletableDeferred()
        runCatching { AppsFlyerLib.getInstance().start(host) }
        info("attribution re-asked now that the link is up")
    }

    suspend fun collectBody(firstLaunch: Boolean): JSONObject = coroutineScope {
        val budget = when {
            retraced -> InletMark.ATTRIBUTION_TIMEOUT_MS_RETRACE
            firstLaunch -> InletMark.ATTRIBUTION_TIMEOUT_MS
            else -> InletMark.ATTRIBUTION_TIMEOUT_MS_RESUME
        }

        val linkWait = async {
            withTimeoutOrNull(InletMark.DEEP_LINK_TIMEOUT_MS) { deepLink.await() }
        }
        val dataWait = async {
            withTimeoutOrNull(budget) { conversion.await() } ?: emptyMap()
        }
        linkWait.await()
        val install = dataWait.await()

        JSONObject().apply {
            install.forEach { (k, v) -> if (v != null) put(k, v.toString()) }
            deepLinkBag.forEach { (k, v) -> if (v != null && !has(k)) put(k, v.toString()) }
        }
    }

    fun hasAttributionData(): Boolean = settled?.isNotEmpty() == true

    fun deviceId(): String? = runCatching {
        AppsFlyerLib.getInstance().getAppsFlyerUID(ctx)
    }.getOrNull()

    private val conversionListener = object : AppsFlyerConversionListener {
        override fun onConversionDataSuccess(data: MutableMap<String, Any>?) {
            val payload: Map<String, Any?> = data.orEmpty().toMap()
            info("conversion arrived, af_status=${payload["af_status"]}")
            settle(payload)
        }

        override fun onConversionDataFail(err: String?) {
            warn("conversion failed: $err")
            settle(emptyMap())
        }

        override fun onAppOpenAttribution(map: MutableMap<String, String>?) {
            map?.forEach { (k, v) -> deepLinkBag[k] = v }
        }

        override fun onAttributionFailure(err: String?) {
            warn("open attribution failed: $err")
        }
    }

    private val deepLinkListener = DeepLinkListener { result ->
        if (result.status != DeepLinkResult.Status.FOUND) {
            if (!deepLink.isCompleted) deepLink.complete(Unit)
            return@DeepLinkListener
        }
        runCatching {
            val click = result.deepLink.clickEvent
            click.keys().forEach { key -> deepLinkBag[key] = click.opt(key) }
        }
        if (!deepLink.isCompleted) deepLink.complete(Unit)
    }

    private fun settle(data: Map<String, Any?>) {
        settled = data
        if (!conversion.isCompleted) conversion.complete(data)
    }

    private fun resolveEmpty() {
        settle(emptyMap())
        if (!deepLink.isCompleted) deepLink.complete(Unit)
    }

    private fun info(message: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    private fun warn(message: String) {
        if (BuildConfig.DEBUG) Log.w(TAG, message)
    }

    private companion object {
        const val TAG = "InletTrack"
    }
}
