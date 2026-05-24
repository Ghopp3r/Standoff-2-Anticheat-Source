package com.android.kotlin.android

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import kotlinx.coroutines.runBlocking
import platform.android.JNINativeInterface

internal class SystemCall(jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>) {
    val proxy = JavaProxy(jniEnv)
    val startTime = time()

    val map = mapOf(
        "time" to time().toString(),
        "lib" to runBlocking { Libs(jniEnv).getJ() },
        "props" to Props().t().toString(),
        "win" to proxy.getWin(),
        "app" to proxy.getApk(),
        "file" to proxy.getFile(),
        "mag" to proxy.getMag(),
        "hag" to proxy.getHag(),
        "connect" to proxy.getVPN(),
        "finish" to (time() - startTime).toString(),
        "fps" to "341",
    )

    fun t(): Any {
        val sb = StringBuilder()
        sb.append("{")
        for ((key, value) in map) {
            if (value.first() == '{' && value.last() == '}') {
                sb.append("\"").append(key).append("\":").append(value).append(",")
            } else if (key == "fps") {
                val encoded = value.toCharArray().map { it.code % 5 }.sum() + value.length
                sb.append("\"").append(key).append("\":\"").append(encoded).append("\",")
            } else if (key == "app") {
                sb.append("\"").append(key).append("\":").append(value).append(",")
            } else {
                sb.append("\"").append(key).append("\":\"").append(value).append("\",")
            }
        }
        sb.deleteAt(sb.length - 1)
        sb.append("}")
        return sb.toString()
    }
}
