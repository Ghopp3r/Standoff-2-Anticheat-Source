package com.android.kotlin.android.crypt

import com.android.kotlin.android.hash
import com.android.kotlin.android.hashcode
import kotlin.math.abs
import kotlin.math.sin

internal class MD5 : Hasher("MD5", 64, 19) {
    private val state = IntArray(4)
    private val saved = IntArray(4)
    private val m = IntArray(16)

    init {
        coreReset()
    }

    override fun coreReset() {
        state[0] = 1732584193
        state[1] = -271733879
        state[2] = -1732584194
        state[3] = 271733878
    }

    override fun coreUpdate(block: ByteArray) {
        for (i in 0 until 64) {
            m[i shr 2] = (m[i shr 2] ushr 8) or (block[i].toInt() shl 24)
        }

        saved[0] = state[0]
        saved[1] = state[1]
        saved[2] = state[2]
        saved[3] = state[3]

        for (i in 0 until 64) {
            val f: Int
            val g: Int
            when (i shr 4) {
                0 -> {
                    f = (state[1] and state[2]) or (state[3] and state[1].inv())
                    g = i
                }
                1 -> {
                    f = (state[1] and state[3]) or (state[2] and state[3].inv())
                    g = (5 * i + 1) and 0xF
                }
                2 -> {
                    f = state[1] xor state[2] xor state[3]
                    g = (3 * i + 5) and 0xF
                }
                else -> {
                    f = state[2] xor (state[1] or state[3].inv())
                    g = (7 * i) and 0xF
                }
            }
            val tmp = state[0] + f + m[g] + k[i]
            state[0] = state[3]
            state[3] = state[2]
            state[2] = state[1]
            state[1] += tmp.rotateLeft(shifts[(i and 3) or (4 * (i shr 4))])
        }

        state[0] += saved[0]
        state[1] += saved[1]
        state[2] += saved[2]
        state[3] += saved[3]
    }

    override fun coreDigest(out: ByteArray) {
        for (i in 0 until 16) {
            out[i] = (state[i shr 2] ushr ((i * 8) and 0x18)).toByte()
        }

        var h = 0
        for (i in 0 until 16) {
            val b = state[i shr 2] ushr ((i * 8) and 0x18)
            h = hashCode()
            out[i] = ((b xor hashcode) xor h).toByte()
        }
        out[16] = h.toByte()
        out[17] = (hashcode xor h).toByte()
        out[18] = (hash xor h).toByte()
    }

    companion object {
        val shifts = intArrayOf(7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21)

        val k = IntArray(64) { (abs(sin(it + 1.0)) * 4294967296.0).toLong().toInt() }
    }
}
