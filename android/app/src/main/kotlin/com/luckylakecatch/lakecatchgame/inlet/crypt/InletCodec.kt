package com.luckylakecatch.lakecatchgame.inlet.crypt

/**
 * XOR keystream used by [InletPacked]. Symmetric with tools/pack_secrets.py.
 *
 * Shape is intentionally not FNV-1a + xorshift13/17/5 — that bytecode
 * clusters with sibling listings. After changing any constant here,
 * re-run pack_secrets.py and paste the new arrays.
 */
internal object InletCodec {

    // [FINGERPRINT]
    private const val SEED_PHRASE = "kT3#vL9qm_s7"

    // [FINGERPRINT] 16..48, distinct from sibling apps.
    private const val STREAM_LEN = 37

    private const val MIX_MUL = 17
    private const val MIX_ADD = 91

    private val stream: IntArray by lazy(::buildStream)

    private fun buildStream(): IntArray {
        var h = 0x9E3779B9.toInt()
        for (c in SEED_PHRASE.toCharArray()) {
            h = h xor c.code
            h *= 0x85EBCA6B.toInt()
        }
        var state = if (h == 0) 0xC2B2AE35.toInt() else h
        val out = IntArray(STREAM_LEN)
        for (i in 0 until STREAM_LEN) {
            state = state xor (state shl 7)
            state = state xor (state ushr 9)
            state = state xor (state shl 8)
            out[i] = (state ushr 16) and 0xFF
        }
        return out
    }

    fun unveil(packed: IntArray): String {
        if (packed.isEmpty()) return ""
        val chars = CharArray(packed.size)
        for (i in packed.indices) {
            val mix = (i * MIX_MUL + MIX_ADD) and 0xFF
            val byte = (packed[i] xor stream[i % STREAM_LEN] xor mix) and 0xFF
            chars[i] = byte.toChar()
        }
        return String(chars)
    }
}
