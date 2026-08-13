package com.luckylakecatch.lakecatchgame.inlet.kind

import org.json.JSONObject

/**
 * Config endpoint outcome.
 *
 * [answered] is independent of [allowed]: a timeout is not a native
 * verdict, a 404 / `{ok:false}` is.
 */
data class InletReply(
    val allowed: Boolean,
    val link: String? = null,
    val note: String? = null,
    val ttl: Long? = null,
    val answered: Boolean = true,
) {
    val hasLink: Boolean get() = !link.isNullOrEmpty()

    companion object {
        fun parse(body: String): InletReply = try {
            val raw = JSONObject(body)
            val ttl: Long? = if (!raw.has("expires") || raw.isNull("expires")) {
                null
            } else {
                when (val v = raw.opt("expires")) {
                    is Number -> v.toLong()
                    is String -> v.toLongOrNull()
                    else -> null
                }
            }
            InletReply(
                allowed = raw.optBoolean("ok", false),
                link = raw.optString("url").takeIf { it.isNotEmpty() },
                note = raw.optString("message").takeIf { it.isNotEmpty() },
                ttl = ttl,
                answered = true,
            )
        } catch (t: Throwable) {
            verdict("parse: ${t.message}")
        }

        fun verdict(note: String): InletReply =
            InletReply(allowed = false, note = note, answered = true)

        fun silence(note: String): InletReply =
            InletReply(allowed = false, note = note, answered = false)
    }
}
