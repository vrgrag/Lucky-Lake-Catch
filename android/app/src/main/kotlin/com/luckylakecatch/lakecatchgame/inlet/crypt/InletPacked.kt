package com.luckylakecatch.lakecatchgame.inlet.crypt

/**
 * Packed credentials. Never store plaintext here.
 * Refresh via `python tools/pack_secrets.py` after changing [InletCodec].
 *
 * AppsFlyer key + Firebase packed via tools/pack_secrets.py.
 */
internal object InletPacked {

    val CONFIG_ENDPOINT_BYTES = intArrayOf(
        74, 65, 131, 171, 240, 72, 128, 92, 109, 114, 82, 206, 45, 153, 80, 26,
        188, 65, 98, 120, 49, 27, 192, 174, 205, 114, 220, 123, 247, 252, 53, 84,
        115, 250, 138, 204, 35,
    )

    val ATTRIBUTION_KEY_BYTES = intArrayOf(
        76, 90, 146, 137, 194, 19, 201, 71, 67, 116, 100, 230, 39, 205, 96, 22,
        137, 79, 68, 79, 6, 26,
    )

    val MESSAGING_PROJECT_BYTES = intArrayOf(
        26, 7, 198, 235, 187, 74, 155, 64, 48, 52, 6, 150,
    )

    val CHROME_VERSION_BYTES = intArrayOf(
        19, 6, 197, 245, 179, 92, 153, 75, 50, 51, 31, 148, 102, 199,
    )

    val WEBKIT_VERSION_BYTES = intArrayOf(
        23, 6, 192, 245, 176, 68,
    )

    fun configEndpoint(): String = InletCodec.unveil(CONFIG_ENDPOINT_BYTES)
    fun attributionKey(): String = InletCodec.unveil(ATTRIBUTION_KEY_BYTES)
    fun messagingProject(): String = InletCodec.unveil(MESSAGING_PROJECT_BYTES)
    fun chromeVersion(): String = InletCodec.unveil(CHROME_VERSION_BYTES)
    fun webkitVersion(): String = InletCodec.unveil(WEBKIT_VERSION_BYTES)
}
