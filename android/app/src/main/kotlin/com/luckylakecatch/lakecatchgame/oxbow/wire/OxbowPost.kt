package com.luckylakecatch.lakecatchgame.oxbow.wire

import android.content.Context
import android.util.Log
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowIds
import com.luckylakecatch.lakecatchgame.oxbow.core.OxbowVerdict
import com.luckylakecatch.lakecatchgame.oxbow.lock.OxbowHref
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

internal class OxbowPost {

    suspend fun query(body: JSONObject): OxbowVerdict = withContext(Dispatchers.IO) {
        val endpoint = OxbowIds.configEndpoint
        if (endpoint.isEmpty()) return@withContext OxbowVerdict.mute("no endpoint")
        val serialized = body.toString()
        debug { "request (${body.length()} fields): $serialized" }

        val request = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .post(serialized.toRequestBody(JSON))
            .build()

        val outcome = withTimeoutOrNull(OxbowIds.GATE_TIMEOUT_MS) {
            runCatching {
                OxbowChrome.http.newCall(request).execute().use { resp ->
                    val payload = resp.body?.string().orEmpty()
                    debug { "response ${resp.code}: $payload" }
                    interpret(resp.code, payload)
                }
            }.getOrElse { OxbowVerdict.mute("io: ${it.message}") }
        }
        outcome ?: OxbowVerdict.mute("timeout")
    }

    suspend fun decorate(
        body: JSONObject,
        ctx: Context,
        tracker: OxbowAf,
        forcedToken: String? = null,
    ) {
        body.put("af_id", tracker.deviceId().orEmpty())
        body.put("bundle_id", OxbowIds.PACKAGE_ID)
        body.put("os", "Android")
        body.put("store_id", OxbowIds.PACKAGE_ID)
        body.put("locale", localeTag())

        val vault = OxbowKeep(ctx)
        val token = forcedToken?.takeIf { it.isNotEmpty() }
            ?: vault.readPushToken()
            ?: withTimeoutOrNull(OxbowIds.TOKEN_WAIT_MS) { OxbowDrop.fetchToken() }
                ?.also(vault::writePushToken)
        val project = OxbowIds.messagingProject
        if (!token.isNullOrEmpty() && project.isNotEmpty()) {
            body.put("push_token", token)
            body.put("firebase_project_id", project)
        }
    }

    /**
     * 404 / ok:false = real "no". Timeout / DNS / 403 / 5xx = silence.
     */
    private fun interpret(code: Int, payload: String): OxbowVerdict {
        when (code) {
            404 -> return OxbowVerdict.locked("http 404")
            in 200..299 -> Unit
            403, 408, 429 -> return OxbowVerdict.mute("http $code")
            in 500..599 -> return OxbowVerdict.mute("http $code")
            else -> return OxbowVerdict.mute("http $code")
        }
        if (payload.isBlank()) return OxbowVerdict.locked("empty body")
        val parsed = OxbowVerdict.parse(payload)
        if (!parsed.allowed || !parsed.hasLink) {
            return OxbowVerdict.locked(parsed.note ?: "ok=false")
        }
        if (!OxbowHref.accepts(parsed.link)) {
            debug { "url rejected by href guard" }
            return OxbowVerdict.mute("destination rejected")
        }
        return parsed
    }

    private fun localeTag(): String {
        val tag = Locale.getDefault().toLanguageTag()
        if (tag.isEmpty() || tag == "und") return "en"
        return tag.replace('-', '_')
    }

    private inline fun debug(message: () -> String) {
        if (BuildConfig.DEBUG) Log.d(TAG, message())
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
        const val TAG = "OxbowPost"
    }
}
