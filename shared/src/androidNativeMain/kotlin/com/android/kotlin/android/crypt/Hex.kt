package com.android.kotlin.android.crypt

internal object Hex {
    fun decodeHexDigit(c: Char): Int = when (c) {
        in '0'..'9' -> c.code - '0'.code
        in 'A'..'F' -> c.code - 55
        in 'a'..'f' -> c.code - 87
        else -> throw IllegalStateException("Invalid hex digit '$c'")
    }

    fun decode(hex: String, dest: ByteArray = ByteArray(hex.length / 2)): ByteArray {
        for (i in 0 until hex.length / 2) {
            val hi = decodeHexDigit(hex[i * 2])
            val lo = decodeHexDigit(hex[i * 2 + 1])
            dest[i] = ((hi shl 4) or lo).toByte()
        }
        return dest
    }

    fun encodeLower(data: ByteArray): String {
        val sb = StringBuilder(2 * data.size)
        for (i in data.indices) {
            val b = data[i].toInt() and 0xFF
            val hi = b shr 4
            sb.append((if (hi <= 9) hi or 0x30 else hi + 87).toChar())
            val lo = b and 0xF
            sb.append((if (lo <= 9) lo or 0x30 else lo + 87).toChar())
        }
        return sb.toString()
    }
}
