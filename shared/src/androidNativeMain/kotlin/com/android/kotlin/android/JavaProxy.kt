package com.android.kotlin.android

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import platform.android.JNINativeInterface

internal class JavaProxy(jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>) {
    val bridge = JniBridge(jniEnv)
    val clazz = bridge.FindClass(sharedclass)
    val instance = bridge.NewObject(clazz, bridge.GetMethodID(clazz, "<init>", "()V"))

    fun getWin(): String = try {
        val method = bridge.GetMethodID(clazz, "checkWin", "()Ljava/lang/String;")
        val arg = bridge.toJString("input test string")
        bridge.toKString(bridge.CallObjectMethod(instance, method, arg).jobject) ?: throw NullPointerException()
    } catch (e: Exception) {
        "error"
    }

    fun getVPN(): String = try {
        val method = bridge.GetMethodID(clazz, "checkVPN", "()Ljava/lang/String;")
        val arg = bridge.toJString("input test string")
        bridge.toKString(bridge.CallObjectMethod(instance, method, arg).jobject) ?: throw NullPointerException()
    } catch (e: Exception) {
        "error"
    }

    fun getApk(): String = try {
        val method = bridge.GetMethodID(clazz, "checkV", "()Ljava/lang/String;")
        val arg = bridge.toJString("input test string")
        bridge.toKString(bridge.CallObjectMethod(instance, method, arg).jobject) ?: throw NullPointerException()
    } catch (e: Exception) {
        "error"
    }

    fun getMag(): String = try {
        val method = bridge.GetMethodID(clazz, "checkMag", "()Ljava/lang/String;")
        bridge.toKString(bridge.CallObjectMethod(instance, method).jobject) ?: throw NullPointerException()
    } catch (e: Exception) {
        "error"
    }

    fun getHag(): String = try {
        val method = bridge.GetMethodID(clazz, "hag", "()Ljava/lang/String;")
        bridge.toKString(bridge.CallObjectMethod(instance, method).jobject) ?: throw NullPointerException()
    } catch (e: Exception) {
        "error"
    }

    fun getFile(): String = try {
        val method = bridge.GetMethodID(clazz, "checkSu", "()Ljava/lang/String;")
        bridge.toKString(bridge.CallObjectMethod(instance, method).jobject) ?: throw NullPointerException()
    } catch (e: Exception) {
        "error"
    }
}
