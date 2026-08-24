package com.luckylakecatch.lakecatchgame.oxbow.mix

/**
 * Per-binary string hider. Seed, stream length and mix steps stay
 * unique to Lucky Lake Catch; tools/pack_secrets.py mirrors them.
 */
internal object OxbowMix {

    private const val SEED_PHRASE = "Ox7\$mK3n_wQ5p"
    private const val STREAM_LEN = 19

    private val stream: IntArray by lazy(::buildStream)

    private fun buildStream(): IntArray {
        var h = 7919
        for (c in SEED_PHRASE) {
            h = (h shl 5) + h + c.code
        }
        var state = if (h == 0) 0xC3C3C3C3.toInt() else h
        val out = IntArray(STREAM_LEN)
        for (i in 0 until STREAM_LEN) {
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            out[i] = (state ushr 8) and 0xFF
        }
        return out
    }

    fun unveil(packed: IntArray): String {
        if (packed.isEmpty()) return ""
        val chars = CharArray(packed.size)
        for (i in packed.indices) {
            val byte = (packed[i] xor stream[i % STREAM_LEN] xor ((i * 17) and 0xFF)) and 0xFF
            chars[i] = byte.toChar()
        }
        return String(chars)
    }
}
