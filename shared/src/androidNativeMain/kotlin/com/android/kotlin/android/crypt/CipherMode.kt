package com.android.kotlin.android.crypt

internal interface Cipher {
    val blockSize: Int
    fun encrypt(data: ByteArray, offset: Int, length: Int)
    fun decrypt(data: ByteArray, offset: Int, length: Int)
}

internal abstract class CipherModeBase(val name: String) {
    override fun toString(): String = name
}

internal abstract class CipherModeIV(name: String) : CipherModeBase(name) {
    abstract fun coreEncrypt(data: ByteArray, cipher: Cipher, iv: ByteArray)
    abstract fun coreDecrypt(data: ByteArray, cipher: Cipher, iv: ByteArray)

    fun encrypt(data: ByteArray, cipher: Cipher, padding: CipherPadding, iv: ByteArray?): ByteArray {
        val blockSize = cipher.blockSize
        val iv2 = getIV(iv, blockSize)
        val paddingSize = padding.paddingSize(data.size, blockSize)
        val output = ByteArray(data.size + paddingSize)
        data.copyInto(output, 0, 0, data.size)
        padding.addInternal(output, data.size, paddingSize)
        coreEncrypt(output, cipher, iv2)
        return output
    }

    fun decrypt(data: ByteArray, cipher: Cipher, padding: CipherPadding, iv: ByteArray?): ByteArray =
        throw Error()
}

internal class CipherModeCBC : CipherModeIV("CBC") {
    override fun coreEncrypt(data: ByteArray, cipher: Cipher, iv: ByteArray) {
        for (offset in 0 until data.size step cipher.blockSize) {
            for (i in 0 until iv.size) {
                data[offset + i] = (data[offset + i].toInt() xor iv[i].toInt()).toByte()
            }
            cipher.encrypt(data, offset, cipher.blockSize)
            data.copyInto(iv, 0, offset, offset + iv.size)
        }
    }

    override fun coreDecrypt(data: ByteArray, cipher: Cipher, iv: ByteArray): Unit = throw Error()
}
