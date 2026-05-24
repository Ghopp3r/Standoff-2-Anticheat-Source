package com.android.kotlin.android

import com.android.kotlin.android.crypt.Base64
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.android.JNINativeInterface
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite

internal object FileJava {
    private val payload get() = dexPayload

    fun createtmp(
        jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>,
        name: String,
    ): JniObject {
        val bridge = JniBridge(jniEnv)
        val fileClass = bridge.FindClass("java/io/File")

        bridge.GetMethodID(fileClass, "exists", "()Z")
        bridge.GetMethodID(fileClass, "delete", "()Z")
        bridge.GetMethodID(fileClass, "canWrite", "()Z")
        val canRead = bridge.GetMethodID(fileClass, "canRead", "()Z")
        bridge.GetMethodID(fileClass, "deleteOnExit", "()V")
        val getPath = bridge.GetMethodID(fileClass, "getPath", "()Ljava/lang/String;")
        val createTempFile = bridge.GetStaticMethodID(
            fileClass, "createTempFile", "(Ljava/lang/String;Ljava/lang/String;)Ljava/io/File;",
        )

        val file = bridge.CallStaticObjectMethod(
            fileClass, createTempFile,
            bridge.toJString("password_"), bridge.toJString(".dex"),
        )

        if (bridge.CallBooleanMethod(file, canRead).toInt() != 0) {
            val path = bridge.toKString(bridge.CallObjectMethod(file, getPath).jobject)
            writeAllText(path, Base64().decode(payload, false))
        }
        return file
    }

    fun delete(jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>, file: JniObject) {
        val bridge = JniBridge(jniEnv)
        val fileClass = bridge.FindClass("java/io/File")
        bridge.GetMethodID(fileClass, "exists", "()Z")
        val deleteMethod = bridge.GetMethodID(fileClass, "delete", "()Z")
        bridge.CallBooleanMethod(file, deleteMethod)
    }

    fun writeAllText(path: String?, data: ByteArray) {
        if (path == null) throw Error("empty path")
        val file = fopen(path, "wb") ?: throw IllegalArgumentException("Cannot open output file $path")
        data.usePinned { pinned ->
            fwrite(pinned.addressOf(0), 1.convert(), data.size.convert(), file)
        }
        fclose(file)
    }
}
