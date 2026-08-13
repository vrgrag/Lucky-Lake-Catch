package com.luckylakecatch.lakecatchgame.inlet.mark

import com.luckylakecatch.lakecatchgame.inlet.crypt.InletPacked

/**
 * Identity + timing knobs for the dual-mode shell.
 *
 * [FINGERPRINT] PACKAGE_ID / MARKET_ID / DISPLAY_NAME must stay unique.
 */
object InletMark {

    const val PACKAGE_ID: String = "com.luckylakecatch.lakecatchgame"
    const val MARKET_ID: String = "com.luckylakecatch.lakecatchgame"
    const val DISPLAY_NAME: String = "Lucky Lake Catch"

    val configEndpoint: String get() = InletPacked.configEndpoint()
    val attributionKey: String get() = InletPacked.attributionKey()
    val messagingProject: String get() = InletPacked.messagingProject()

    const val INVITE_COOLDOWN_SECONDS: Long = 3L * 24 * 60 * 60

    const val REACH_PROBE_TIMEOUT_MS: Int = 2_400
    const val OFFLINE_DEBOUNCE_MS: Long = 700L
    const val CONNECT_GRACE_MS: Long = 3_200L

    const val ATTRIBUTION_TIMEOUT_MS: Long = 30_000L
    const val ATTRIBUTION_TIMEOUT_MS_RESUME: Long = 10_000L
    const val ATTRIBUTION_TIMEOUT_MS_RETRACE: Long = 8_000L
    const val DEEP_LINK_TIMEOUT_MS: Long = 5_000L
    const val GATE_TIMEOUT_MS: Long = 15_000L

    /** Wait for a first FCM token during the config POST. */
    const val TOKEN_WAIT_MS: Long = 8_000L

    /** Offline Retry prefetch budget before the router restarts. */
    const val TOKEN_PREFETCH_MS: Long = 3_000L

    const val HEARTBEAT_MS: Long = 5_400L
    const val CHAIN_SETTLE_MS: Long = 720L
    const val COVER_MAX_MS: Long = 18_000L
    const val REDIRECT_RETRY_MAX: Int = 5
    const val RENDERER_RECOVERY_MAX: Int = 3
    const val SAFE_AREA_DELAY_MS: Long = 850L
}
