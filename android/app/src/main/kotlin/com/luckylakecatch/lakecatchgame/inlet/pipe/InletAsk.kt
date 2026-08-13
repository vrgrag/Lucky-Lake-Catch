package com.luckylakecatch.lakecatchgame.inlet.pipe

import android.content.Context
import android.net.Uri
import android.util.Log
import com.luckylakecatch.lakecatchgame.BuildConfig
import com.luckylakecatch.lakecatchgame.inlet.guard.InletUrlGate
import com.luckylakecatch.lakecatchgame.inlet.kind.InletReply
import com.luckylakecatch.lakecatchgame.inlet.mark.InletMark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

/**
 * Single POST that asks whether this install sees the WebView.
 */
class InletAsk {

    suspend fun query(body: JSONObject): InletReply = withContext(Dispatchers.IO) {
        val endpoint = InletMark.configEndpoint
        if (endpoint.isEmpty()) {
            return@withContext InletReply.silence("no endpoint packed")
        }
        val serialized = body.toString()
        debug { "request (${body.length()} fields): $serialized" }

        val request = Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .post(serialized.toRequestBody(JSON))
            .build()

        val outcome = withTimeoutOrNull(InletMark.GATE_TIMEOUT_MS) {
            runCatching {
                InletAgent.http.newCall(request).execute().use { resp ->
                    val payload = resp.body?.string().orEmpty()
                    debug { "response ${resp.code}: $payload" }
                    interpret(resp.code, payload).also {
                        debug { "verdict: allowed=${it.allowed} note=${it.note}" }
                    }
                }
            }.getOrElse { InletReply.silence("io: ${it.message}") }
        }
        outcome ?: InletReply.silence("timeout")
    }

    suspend fun decorate(
        body: JSONObject,
        ctx: Context,
        tracker: InletTrack,
        forcedToken: String? = null,
    ) {
        body.put("af_id", tracker.deviceId().orEmpty())
        body.put("bundle_id", InletMark.PACKAGE_ID)
        body.put("os", "Android")
        body.put("store_id", InletMark.PACKAGE_ID)
        body.put("locale", localeTag())

        val vault = InletVault(ctx)
        val token = forcedToken?.takeIf { it.isNotEmpty() }
            ?: vault.readPushToken()
            ?: withTimeoutOrNull(InletMark.TOKEN_WAIT_MS) { InletBeacon.fetchToken() }
                ?.also(vault::writePushToken)
        val project = InletMark.messagingProject
        if (!token.isNullOrEmpty() && project.isNotEmpty()) {
            body.put("push_token", token)
            body.put("firebase_project_id", project)
        }

        applyQa(body)
    }

    private fun interpret(code: Int, payload: String): InletReply {
        if (code !in 200..299) return InletReply.verdict("http $code")
        if (payload.isBlank()) return InletReply.verdict("empty body")

        val parsed = InletReply.parse(payload)
        if (!parsed.allowed || !parsed.hasLink) return InletReply.verdict(parsed.note ?: "ok=false")

        if (!InletUrlGate.accepts(parsed.link)) {
            debug { "endpoint returned a non-web destination — ignoring it" }
            return InletReply.verdict("destination rejected by url gate")
        }
        return parsed
    }

    private fun applyQa(body: JSONObject) {
        if (!BuildConfig.DEBUG) return

        val status = BuildConfig.FORCE_AF_STATUS
        if (status.isNotEmpty()) body.put("af_status", status)

        var injected = 0
        for (pair in BuildConfig.FORCE_PARAMS.split('&')) {
            val cut = pair.indexOf('=')
            if (cut <= 0) continue
            val key = pair.substring(0, cut).trim()
            if (key.isEmpty()) continue
            val value = runCatching {
                Uri.decode(pair.substring(cut + 1))
            }.getOrNull() ?: continue
            body.put(key, value)
            injected++
        }

        if (status.isNotEmpty() || injected > 0) {
            debug { "QA overrides applied: af_status=$status, $injected campaign fields" }
        }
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
        const val TAG = "InletAsk"
    }
}
