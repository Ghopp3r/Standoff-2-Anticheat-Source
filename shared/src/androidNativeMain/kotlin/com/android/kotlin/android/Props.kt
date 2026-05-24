package com.android.kotlin.android

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.posix.__system_property_get

internal class Props {
    val map = mapOf(
        "ro.bootloader" to props("ro.bootloader"),
        "ro.build.fingerprint" to props("ro.build.fingerprint"),
        "ro.hardware" to props("ro.hardware"),
        "ro.product.brand" to props("ro.product.brand"),
        "ro.product.device" to props("ro.product.device"),
        "ro.product.manufacturer" to props("ro.product.manufacturer"),
        "ro.product.model" to props("ro.product.model"),
        "Build.User" to props("ro.build.user"),
        "Build.CPU_ABI" to props("ro.product.cpu.abilist32"),
        "Build.CPU_ABI2" to props("ro.product.cpu.abilist64"),
        "Build.ID" to props("ro.build.type"),
        "Build.VERSION" to props("ro.build.version.sdk"),
        "ro.boot.verifiedbootstate" to props("ro.boot.verifiedbootstate"),
        "sys.usb.config" to props("sys.usb.config"),
        "ro.build.version.security_patch" to props("ro.build.version.security_patch"),
        "ro.debuggable" to props("ro.debuggable"),
        "ro.product.cpu.abi" to props("ro.product.cpu.abi"),
        "ro.product.cpu.abilist" to props("ro.product.cpu.abilist"),
        "ro.dalvik.vm.isa.arm" to props("ro.dalvik.vm.isa.arm"),
        "ro.dalvik.vm.isa.arm64" to props("ro.dalvik.vm.isa.arm64"),
        "ro.build.selinux" to props("ro.build.selinux"),
        "ro.boot.selinux" to props("ro.boot.selinux"),
        "vmos.root" to props("persist.vmos.root.enable"),
        "vmos.camera" to props("vmos.camera.enable"),
        "ro.arch" to props("ro.arch"),
        "ro.zygote" to props("ro.zygote"),
    )

    fun props(name: String): String = memScoped {
        val buffer = allocArray<ByteVar>(256)
        __system_property_get(name, buffer)
        buffer.toKString()
    }

    fun t(): Any {
        val sb = StringBuilder()
        sb.append("{")
        for ((key, value) in map) {
            sb.append("\"")
            sb.append(key)
            sb.append("\":\"")
            sb.append(value)
            sb.append("\",")
        }
        sb.deleteAt(sb.length - 1)
        sb.append("}")
        return sb.toString()
    }
}
