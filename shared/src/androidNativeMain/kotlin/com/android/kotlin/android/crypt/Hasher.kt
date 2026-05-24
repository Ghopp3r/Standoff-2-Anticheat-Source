package com.android.kotlin.android.crypt

internal abstract class Hasher(val name: String, val blockSize: Int, val digestSize: Int) {
    val buffer = ByteArray(blockSize)
    var length: Long = 0
    var position: Int = 0

    abstract fun coreReset()
    abstract fun coreUpdate(block: ByteArray)
    abstract fun coreDigest(out: ByteArray)

    fun reset(): Hasher {
        coreReset()
        return this
    }

    fun update(input: ByteArray, offset: Int = 0, len: Int = input.size): Hasher {
        var remaining = len
        var srcPos = offset
        while (remaining > 0) {
            val n = if (blockSize - position >= remaining) remaining else blockSize - position
            input.copyInto(buffer, position, srcPos, srcPos + n)
            remaining -= n
            srcPos += n
            position += n
            if (position == blockSize) {
                position = 0
                coreUpdate(buffer)
            }
        }
        length += len
        return this
    }

    fun digestOut(out: ByteArray) = coreDigest(out)

    fun digest(): Hash {
        val out = ByteArray(digestSize)
        coreDigest(out)
        return Hash(out)
    }

    override fun toString(): String = name
}

internal class HasherFactory(val name: String) {
    override fun toString(): String = "HasherFactory($name)"
}

internal class Hash(val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is Hash && bytes.contentEquals(other.bytes))

    override fun hashCode(): Int = bytes.contentHashCode()

    override fun toString(): String = Hex.encodeLower(bytes)
}
