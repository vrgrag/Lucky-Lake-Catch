package com.luckylakecatch.lakecatchgame.inlet.crypt

/**
 * XOR keystream used by [InletPacked]. Symmetric with tools/pack_secrets.py.
 *
 * [FINGERPRINT] Both constants must be unique per store listing.
 */
internal object InletCodec {

    // [FINGERPRINT]
    private const val SEED_PHRASE = "qR8!nW4kx_p2"

    // [FINGERPRINT] 16..48, distinct from sibling apps.
    private const val STREAM_LEN = 31

    private val stream: IntArray by lazy(::buildStream)

    private fun buildStream(): IntArray {
        var h = 0x811C9DC5.toInt()
        for (c in SEED_PHRASE.toCharArray()) {
            h = h xor c.code
            h *= 0x01000193
        }
        var state = if (h == 0) 0x9E3779B9.toInt() else h
        val out = IntArray(STREAM_LEN)
        for (i in 0 until STREAM_LEN) {
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            out[i] = (state ushr 16) and 0xFF
        }
        return out
    }

    fun unveil(packed: IntArray): String {
        if (packed.isEmpty()) return ""
        val chars = CharArray(packed.size)
        for (i in packed.indices) {
            val byte = (packed[i] xor stream[i % STREAM_LEN] xor (i and 0xFF)) and 0xFF
            chars[i] = byte.toChar()
        }
        return String(chars)
    }
}
