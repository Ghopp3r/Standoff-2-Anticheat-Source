package com.android.kotlin.android.crypt

internal class AES(val roundKeys: IntArray, val rounds: Int) : Cipher {
    override val blockSize: Int get() = 16

    override fun encrypt(data: ByteArray, offset: Int, length: Int) {
        for (blockStart in 0 until length step 16) {
            val base = blockStart + offset

            var s0 = data.getInt(base) xor roundKeys[0]
            var s1 = data.getInt(base + 4) xor roundKeys[1]
            var s2 = data.getInt(base + 8) xor roundKeys[2]
            var s3 = data.getInt(base + 12) xor roundKeys[3]

            var rk = 4
            for (round in 1 until rounds) {
                val t0 = te0[s0 ushr 24] xor te1[(s1 ushr 16) and 0xFF] xor
                    te2[(s2 ushr 8) and 0xFF] xor te3[s3 and 0xFF] xor roundKeys[rk]
                val t1 = te0[s1 ushr 24] xor te1[(s2 ushr 16) and 0xFF] xor
                    te2[(s3 ushr 8) and 0xFF] xor te3[s0 and 0xFF] xor roundKeys[rk + 1]
                val t2 = te0[s2 ushr 24] xor te1[(s3 ushr 16) and 0xFF] xor
                    te2[(s0 ushr 8) and 0xFF] xor te3[s1 and 0xFF] xor roundKeys[rk + 2]
                val t3 = te0[s3 ushr 24] xor te1[(s0 ushr 16) and 0xFF] xor
                    te2[(s1 ushr 8) and 0xFF] xor te3[s2 and 0xFF] xor roundKeys[rk + 3]
                rk += 4
                s0 = t0; s1 = t1; s2 = t2; s3 = t3
            }

            val o0 = ((sbox[s0 ushr 24] shl 24) or (sbox[(s1 ushr 16) and 0xFF] shl 16) or
                (sbox[(s2 ushr 8) and 0xFF] shl 8) or sbox[s3 and 0xFF]) xor roundKeys[rk]
            val o1 = ((sbox[s1 ushr 24] shl 24) or (sbox[(s2 ushr 16) and 0xFF] shl 16) or
                (sbox[(s3 ushr 8) and 0xFF] shl 8) or sbox[s0 and 0xFF]) xor roundKeys[rk + 1]
            val o2 = ((sbox[s2 ushr 24] shl 24) or (sbox[(s3 ushr 16) and 0xFF] shl 16) or
                (sbox[(s0 ushr 8) and 0xFF] shl 8) or sbox[s1 and 0xFF]) xor roundKeys[rk + 2]
            val o3 = ((sbox[s3 ushr 24] shl 24) or (sbox[(s0 ushr 16) and 0xFF] shl 16) or
                (sbox[(s1 ushr 8) and 0xFF] shl 8) or sbox[s2 and 0xFF]) xor roundKeys[rk + 3]

            data.setInt(base, o0)
            data.setInt(base + 4, o1)
            data.setInt(base + 8, o2)
            data.setInt(base + 12, o3)
        }
    }

    override fun decrypt(data: ByteArray, offset: Int, length: Int): Nothing = throw Error()

    override fun toString(): String = "AES"

    companion object {
        val sbox = IntArray(256)
        val invSbox = IntArray(256)
        val te0 = IntArray(256)
        val te1 = IntArray(256)
        val te2 = IntArray(256)
        val te3 = IntArray(256)
        val td0 = IntArray(256)
        val td1 = IntArray(256)
        val td2 = IntArray(256)
        val td3 = IntArray(256)
        val rcon = intArrayOf(0, 1, 2, 4, 8, 16, 32, 64, 128, 27, 54)
        val blockSize = 16

        fun encryptAesCbc(data: ByteArray, key: ByteArray, iv: ByteArray, padding: CipherPadding): ByteArray {
            val words = IntArray(key.size / 4)
            var offset = 0
            for (i in words.indices) {
                words[i] = key.getInt(offset)
                offset += 4
            }
            val rounds = words.size + 6
            val expanded = IntArray(rounds * 4 + 4)
            for (i in 0 until words.size) {
                expanded[i] = words[i]
            }
            for (i in words.size until expanded.size) {
                var temp = expanded[i - 1]
                if (i % words.size == 0) {
                    temp = ((sbox[(temp ushr 16) and 0xFF] shl 24) or (sbox[(temp ushr 8) and 0xFF] shl 16) or
                        (sbox[temp and 0xFF] shl 8) or sbox[temp ushr 24]) xor (rcon[i / words.size] shl 24)
                } else if (words.size > 6 && i % words.size == 4) {
                    temp = (sbox[temp ushr 24] shl 24) or (sbox[(temp ushr 16) and 0xFF] shl 16) or
                        (sbox[(temp ushr 8) and 0xFF] shl 8) or sbox[temp and 0xFF]
                }
                expanded[i] = expanded[i - words.size] xor temp
            }
            return CipherModeCBC().encrypt(data, AES(expanded, rounds), padding, iv)
        }

        init {
            val d = IntArray(256)
            run {
                var x = 0
                for (i in 0 until 256) {
                    d[i] = if (i <= 0x7F) x else x xor 0x11B
                    x += 2
                }
            }

            var p = 0
            var q = 0
            var n = 256
            while (n > 0) {
                val t = p xor (p shl 1) xor (p shl 2) xor (p shl 3) xor (p shl 4)
                val s = (t and 0xFF) xor (t ushr 8) xor 0x63
                sbox[q] = s
                invSbox[s] = q

                val s2 = d[s]
                val te = (257 * s2) xor (16843008 * s)
                te0[q] = (te ushr 8) or (s2 shl 24)
                te1[q] = (te ushr 16) or (te shl 16)
                te2[q] = (te ushr 24) or (te shl 8)
                te3[q] = te

                val q2 = d[q]
                val q4 = d[q2]
                val q8 = d[q4]
                val tdHi = (16843009 * q8) xor (65537 * q4) xor (257 * q2)
                val td = tdHi xor (16843008 * q)
                td0[s] = (td ushr 8) or (tdHi shl 24)
                td1[s] = (td ushr 16) or (td shl 16)
                td2[s] = (td ushr 24) or (td shl 8)
                td3[s] = td

                if (q == 0) {
                    p = 1
                    q = 1
                } else {
                    q = q2 xor d[d[d[q8 xor q2]]]
                    p = p xor d[d[p]]
                }
                n--
            }
        }
    }
}
