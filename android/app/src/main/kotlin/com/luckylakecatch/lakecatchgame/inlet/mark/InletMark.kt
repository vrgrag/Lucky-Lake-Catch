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

    const val INVITE_COOLDOWN_DAYS: Long = 3L

    const val REACH_PROBE_TIMEOUT_MS: Int = 2_650
    const val OFFLINE_DEBOUNCE_MS: Long = 860L
    const val CONNECT_GRACE_MS: Long = 2_850L

    const val ATTRIBUTION_TIMEOUT_MS: Long = 28_500L
    const val ATTRIBUTION_TIMEOUT_MS_RESUME: Long = 11_200L
    const val ATTRIBUTION_TIMEOUT_MS_RETRACE: Long = 7_400L
    const val DEEP_LINK_TIMEOUT_MS: Long = 4_600L
    const val GATE_TIMEOUT_MS: Long = 16_400L

    /** Wait for a first FCM token during the config POST. */
    const val TOKEN_WAIT_MS: Long = 7_200L

    /** Offline Retry prefetch budget before the router restarts. */
    const val TOKEN_PREFETCH_MS: Long = 2_600L

    const val HEARTBEAT_MS: Long = 6_100L
    const val CHAIN_SETTLE_MS: Long = 840L
    const val COVER_MAX_MS: Long = 16_500L
    const val REDIRECT_RETRY_MAX: Int = 4
    const val RENDERER_RECOVERY_MAX: Int = 2
    const val SAFE_AREA_DELAY_MS: Long = 780L
}
