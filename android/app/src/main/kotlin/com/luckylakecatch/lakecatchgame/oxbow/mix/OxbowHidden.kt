package com.luckylakecatch.lakecatchgame.oxbow.mix

/**
 * Packed credentials. Plaintext must never appear in this file.
 * Rebuild with: python tools/pack_secrets.py
 */
internal object OxbowHidden {

    val CONFIG_ENDPOINT_BYTES = intArrayOf(
        96, 64, 237, 26, 224, 209, 151, 169, 147, 80, 144, 2,
        143, 46, 111, 250, 60, 29, 244, 63, 18, 182, 1, 51,
        73, 26, 100, 223, 15, 218, 74, 92, 216, 255, 92, 114,
        75,
    )

    val ATTRIBUTION_KEY_BYTES = intArrayOf(
        102, 91, 252, 56, 210, 138, 222, 178, 189, 86, 166, 42,
        133, 122, 95, 246, 9, 19, 210, 8, 37, 183,
    )

    val MESSAGING_PROJECT_BYTES = intArrayOf(
        48, 6, 168, 90, 171, 211, 140, 181, 206, 22, 196, 90,
    )

    val CHROME_VERSION_BYTES = intArrayOf(
        57, 0, 160, 68, 163, 197, 143, 190, 204, 17, 221, 95,
        199,
    )

    val WEBKIT_VERSION_BYTES = intArrayOf(
        61, 7, 174, 68, 160, 221,
    )

    fun configEndpoint(): String = OxbowMix.unveil(CONFIG_ENDPOINT_BYTES)
    fun attributionKey(): String = OxbowMix.unveil(ATTRIBUTION_KEY_BYTES)
    fun messagingProject(): String = OxbowMix.unveil(MESSAGING_PROJECT_BYTES)
    fun chromeVersion(): String = OxbowMix.unveil(CHROME_VERSION_BYTES)
    fun webkitVersion(): String = OxbowMix.unveil(WEBKIT_VERSION_BYTES)
}
