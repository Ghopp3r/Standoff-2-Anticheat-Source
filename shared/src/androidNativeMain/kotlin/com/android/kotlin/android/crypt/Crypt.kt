package com.android.kotlin.android.crypt

import com.android.kotlin.android.Map
import com.android.kotlin.android.hash

internal fun HashMap<String, Map>.toString(mode: Int): String {
    val result = StringBuilder()
    for ((key, value) in this) {
        if (mode == 1) {
            result.append(key + ":" + value.size + ":" + value.offset + ",")
        } else if (mode == 0) {
            result.append(key + ":" + (value.size xor hash.toLong()) + ":" + (value.offset xor hash.toLong()) + ",")
        }
    }
    result.deleteAt(result.length - 1)
    return result.toString()
}

internal fun ByteArray.getInt(index: Int): Int =
    ((this[index].toInt() and 0xFF) shl 24) +
        ((this[index + 1].toInt() and 0xFF) shl 16) +
        ((this[index + 2].toInt() and 0xFF) shl 8) or
        (this[index + 3].toInt() and 0xFF)

internal fun ByteArray.setInt(index: Int, value: Int) {
    this[index] = (value ushr 24).toByte()
    this[index + 1] = (value ushr 16).toByte()
    this[index + 2] = (value ushr 8).toByte()
    this[index + 3] = value.toByte()
}

internal fun String.sum(): Int {
    var sum = 0
    for (c in toCharArray()) sum += c.code
    return sum
}

internal fun getIV(iv: ByteArray?, blockSize: Int): ByteArray {
    if (iv == null) TODO("IV not provided")
    require(iv.size >= blockSize) { "Wrong IV length: must be $blockSize bytes long" }
    return iv.copyOf(blockSize)
}
