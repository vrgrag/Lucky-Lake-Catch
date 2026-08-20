package com.luckylakecatch.lakecatchgame.inlet.crypt

/**
 * Packed credentials. Never store plaintext here.
 * Refresh via `python tools/pack_secrets.py` after changing [InletCodec].
 *
 * AppsFlyer key + Firebase packed via tools/pack_secrets.py.
 */
internal object InletPacked {

    val CONFIG_ENDPOINT_BYTES = intArrayOf(
        133, 42, 56, 205, 153, 248, 253, 196, 239, 196, 79, 131, 6, 211, 88, 169,
        43, 71, 243, 45, 154, 105, 139, 39, 247, 120, 181, 224, 20, 182, 209, 104,
        39, 170, 154, 199, 53,
    )

    val ATTRIBUTION_KEY_BYTES = intArrayOf(
        131, 49, 41, 239, 171, 163, 180, 223, 193, 194, 121, 171, 12, 135, 104, 165,
        30, 73, 213, 26, 173, 104,
    )

    val MESSAGING_PROJECT_BYTES = intArrayOf(
        213, 108, 125, 141, 210, 250, 230, 216, 178, 130, 27, 219,
    )

    val CHROME_VERSION_BYTES = intArrayOf(
        220, 106, 123, 147, 218, 236, 229, 220, 177, 134, 2, 217, 76, 136,
    )

    val WEBKIT_VERSION_BYTES = intArrayOf(
        216, 109, 123, 147, 217, 244,
    )

    fun configEndpoint(): String = InletCodec.unveil(CONFIG_ENDPOINT_BYTES)
    fun attributionKey(): String = InletCodec.unveil(ATTRIBUTION_KEY_BYTES)
    fun messagingProject(): String = InletCodec.unveil(MESSAGING_PROJECT_BYTES)
    fun chromeVersion(): String = InletCodec.unveil(CHROME_VERSION_BYTES)
    fun webkitVersion(): String = InletCodec.unveil(WEBKIT_VERSION_BYTES)
}
