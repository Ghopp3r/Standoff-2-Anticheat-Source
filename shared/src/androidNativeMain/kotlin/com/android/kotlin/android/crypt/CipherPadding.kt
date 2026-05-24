package com.android.kotlin.android.crypt

internal abstract class CipherPadding {
    abstract fun paddingSize(dataSize: Int, blockSize: Int): Int

    open fun addInternal(data: ByteArray, from: Int, value: Int) {}

    open fun removeInternal(data: ByteArray): Int = data.size

    fun add(data: ByteArray, from: Int, value: Int) = addInternal(data, from, value)
    fun remove(data: ByteArray): Int = removeInternal(data)
}

internal object CipherPaddingNo : CipherPadding() {
    override fun paddingSize(dataSize: Int, blockSize: Int): Int {
        require(dataSize % blockSize == 0) {
            "Data ($dataSize) is not multiple of ($blockSize), and padding was set to $this"
        }
        return 0
    }

    override fun addInternal(data: ByteArray, from: Int, value: Int) {}

    override fun removeInternal(data: ByteArray): Int = data.size

    override fun toString(): String = "No"
}

internal object CipherPaddingPKCS7 : CipherPadding() {
    override fun paddingSize(dataSize: Int, blockSize: Int): Int = blockSize - dataSize % blockSize

    override fun addInternal(data: ByteArray, from: Int, value: Int) {
        for (i in from until data.size) {
            data[i] = value.toByte()
        }
    }

    override fun toString(): String = "PKCS7"
}

internal object CipherPaddingZero : CipherPadding() {
    override fun paddingSize(dataSize: Int, blockSize: Int): Int = blockSize - dataSize % blockSize

    override fun removeInternal(data: ByteArray): Int {
        var trailing = 0
        var i = data.size - 1
        while (i >= 0 && data[i].toInt() == 0) {
            trailing++
            i--
        }
        return data.size - trailing
    }

    override fun toString(): String = "Zero"
}
