package com.android.kotlin.android.crypt

internal fun toDecodeArray(chars: String): IntArray {
    val arr = IntArray(256)
    for (i in 0 until 256) arr[i] = -1
    for (i in chars.indices) arr[chars[i].code] = i
    return arr
}

internal class Base64 {
    private val standard = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/="
    private val urlSafe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_="
    private val standardDecode = toDecodeArray(standard)
    private val urlSafeDecode = toDecodeArray(urlSafe)

    fun encode(data: ByteArray, urlSafe: Boolean, padding: Boolean): String {
        val alphabet = standard
        val sb = StringBuilder(4 * data.size / 3 + 4)
        var i = 1
        while (i - 1 < data.size - 2) {
            val b0 = data[i - 1].toInt() and 0xFF
            val b1 = data[i].toInt() and 0xFF
            val b2 = data[i + 1].toInt() and 0xFF
            sb.append(alphabet[b0 shr 2])
            sb.append(alphabet[((b0 and 0x3) shl 4) or (b1 shr 4)])
            sb.append(alphabet[((b1 and 0xF) shl 2) or (b2 shr 6)])
            sb.append(alphabet[b2 and 0x3F])
            i += 3
        }
        when (data.size % 3) {
            2 -> {
                val b0 = data[i - 1].toInt() and 0xFF
                val b1 = data[i].toInt() and 0xFF
                sb.append(alphabet[b0 shr 2])
                sb.append(alphabet[((b0 and 0x3) shl 4) or (b1 shr 4)])
                sb.append(alphabet[(b1 and 0xF) shl 2])
                sb.append('=')
            }
            1 -> {
                val b0 = data[i - 1].toInt() and 0xFF
                sb.append(alphabet[b0 shr 2])
                sb.append(alphabet[(b0 and 0x3) shl 4])
                sb.append('=')
                sb.append('=')
            }
        }
        return sb.toString()
    }

    fun decode(data: String, urlSafe: Boolean): ByteArray {
        val bytes = ByteArray(data.length)
        for (i in 0 until data.length) bytes[i] = data[i].code.toByte()
        val out = ByteArray(bytes.size)
        val table = standardDecode
        var i = 0
        var j = 0
        while (i < bytes.size) {
            while (i < bytes.size && table[bytes[i].toInt() and 0xFF] and 0x80000000.toInt() != 0) i++
            if (i >= bytes.size) break

            val c0 = if (i < bytes.size) table[bytes[i++].toInt() and 0xFF] else 64
            val c1 = if (i < bytes.size) table[bytes[i++].toInt() and 0xFF] else 64
            val c2 = if (i < bytes.size) table[bytes[i++].toInt() and 0xFF] else 64
            val c3 = if (i < bytes.size) table[bytes[i++].toInt() and 0xFF] else 64

            out[j] = ((c0 shl 2) or (c1 shr 4)).toByte()
            j++
            if (c2 <= 63) {
                out[j] = ((c1 shl 4) or (c2 shr 2)).toByte()
                j++
                if (c3 <= 63) {
                    out[j] = ((c2 shl 6) or c3).toByte()
                    j++
                }
            }
        }
        return out.copyOf(j)
    }
}
