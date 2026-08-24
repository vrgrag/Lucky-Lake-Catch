package com.luckylakecatch.lakecatchgame.oxbow.core

import com.luckylakecatch.lakecatchgame.oxbow.mix.OxbowHidden

internal object OxbowIds {

    const val PACKAGE_ID: String = "com.luckylakecatch.lakecatchgame"
    const val DISPLAY_NAME: String = "Lucky Lake Catch"

    val configEndpoint: String get() = OxbowHidden.configEndpoint()
    val attributionKey: String get() = OxbowHidden.attributionKey()
    val messagingProject: String get() = OxbowHidden.messagingProject()

    const val INVITE_COOLDOWN_SECONDS: Long = 3L * 24L * 60L * 60L

    const val REACH_PROBE_TIMEOUT_MS: Int = 2_450
    const val OFFLINE_DEBOUNCE_MS: Long = 910L
    const val CONNECT_GRACE_MS: Long = 2_720L

    const val ATTRIBUTION_TIMEOUT_MS: Long = 30_400L
    const val ATTRIBUTION_TIMEOUT_MS_RESUME: Long = 10_200L
    const val ATTRIBUTION_TIMEOUT_MS_RETRACE: Long = 8_200L
    const val DEEP_LINK_TIMEOUT_MS: Long = 4_850L
    const val GATE_TIMEOUT_MS: Long = 15_200L
    const val TOKEN_WAIT_MS: Long = 7_850L
    const val ORGANIC_GCD_PAUSE_MS: Long = 5_200L
    const val GCD_TIMEOUT_MS: Long = 8_200L

    const val HEARTBEAT_MS: Long = 6_350L
    const val CHAIN_SETTLE_MS: Long = 770L
    const val COVER_MAX_MS: Long = 17_400L
    const val REDIRECT_RETRY_MAX: Int = 6
    const val RENDERER_RECOVERY_MAX: Int = 2
    const val SAFE_AREA_DELAY_MS: Long = 860L
}
