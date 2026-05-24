package com.android.kotlin.android

import com.android.kotlin.android.crypt.AES
import com.android.kotlin.android.crypt.Base64
import com.android.kotlin.android.crypt.CipherPaddingPKCS7
import com.android.kotlin.android.crypt.Hex
import com.android.kotlin.android.crypt.MD5
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import platform.android.JNINativeInterface
import platform.posix.AT_FDCWD
import platform.posix.CLOCK_REALTIME
import platform.posix.O_CLOEXEC
import platform.posix.O_RDONLY
import platform.posix.clock_gettime
import platform.posix.openat
import platform.posix.read
import platform.posix.stat
import platform.posix.timespec

fun reportA(
    jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>,
    config: String,
    configId: String,
): String = RepCall.reportA(jniEnv, config, configId)

internal object RepCall {
    private const val XOR_KEY = "1493"
    private const val PIPE = "|"
    private const val COMMA = ","
    private const val AMP = "&"

    private const val SUS = "SUS"
    private const val RXS = "RXS"
    private const val RXA = "RXA"
    private const val RES = "RES"

    private const val KEY = "c821120211cea88bf2f69617b3d9e9febfe7"
    private const val IV = "yCESAhHOqIvy9pYXs9np/g=="

    private const val MAPS = "/proc/self/maps"
    private const val WS = "\\s+"
    private const val BRACKET = "["
    private const val PAT_APK = "apk"
    private const val PAT_DEX = "dex"
    private const val PAT_SO = ".so"

    private const val REPORT_ERROR = "REPORT_ERROR|"

    fun reportA(
        jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>,
        config: String,
        configId: String,
    ): String =
        try {
            runBlocking {
                async {
                    withContext(Dispatchers.Default) {
                        val raw = Base64().decode(config, false).decodeToString()
                        val decrypted = buildString {
                            for (i in raw.indices) {
                                append(raw[i].code.xor(XOR_KEY[i % XOR_KEY.length].code).toChar())
                            }
                        }

                        val md5 = MD5()

                        val sections = decrypted.split(PIPE)

                        val props = ArrayList<String>(10)
                        val commands = ArrayList<String>(10)
                        val susResults = ArrayList<String>(10)

                        for (name in sections[2].split(COMMA)) {
                            props.add(Props().props(name))
                        }
                        md5.update(props.joinToString(separator = "").encodeToByteArray())

                        for (command in sections[3].split(COMMA)) {
                            val parts = command.split(AMP)
                            when {
                                command.regionMatches(0, SUS, 0, SUS.length) -> {
                                    val sec = parts[1].toInt()
                                    val mode = parts[2].toInt()
                                    susResults.add(
                                        memScoped {
                                            val fd = openat(AT_FDCWD, MAPS, O_RDONLY or O_CLOEXEC, 0u)
                                            if (fd < 0) return@memScoped ""
                                            val buf = allocArray<ByteVar>(256)
                                            val content = StringBuilder(10)
                                            while (true) {
                                                val n = read(fd, buf, 256.convert()).toLong()
                                                if (n <= 0) break
                                                content.append(buf.readBytes(n.toInt()).decodeToString())
                                            }
                                            val now = alloc<timespec>()
                                            clock_gettime(CLOCK_REALTIME, now.ptr)
                                            val ws = Regex(WS)
                                            val out = StringBuilder(10)
                                            for (line in content.split("\n")) {
                                                val cols = ws.replace(line, " ").split(" ")
                                                if (cols.size != 6) continue
                                                val path = cols[5]
                                                if (path.startsWith(BRACKET)) continue
                                                val st = alloc<stat>()
                                                if (stat(path, st.ptr) != 0) continue
                                                if (st.st_atim.tv_sec > now.tv_sec - sec) {
                                                    val keep = when (mode) {
                                                        1 -> true
                                                        2 -> path.contains(PAT_APK) || path.contains(PAT_DEX)
                                                        3 -> path.contains(PAT_APK) || path.contains(PAT_DEX) ||
                                                            path.contains(PAT_SO)
                                                        else -> false
                                                    }
                                                    if (keep) out.append(path)
                                                }
                                            }
                                            out.toString()
                                        },
                                    )
                                }
                                command.regionMatches(0, RXS, 0, RXS.length) -> commands.add(Maps().rxs(parts[1]))
                                command.regionMatches(0, RXA, 0, RXA.length) -> commands.add(Maps().rxa(parts[1]))
                                command.regionMatches(0, RES, 0, RES.length) ->
                                    commands.add(Maps().find(parts[1], parts[2].toInt()))
                            }
                        }
                        md5.update(commands.joinToString(separator = "").encodeToByteArray())
                        md5.update(susResults.joinToString(separator = "").encodeToByteArray())

                        val plaintext = sections[0] + PIPE + configId + PIPE +
                            props.joinToString(separator = "") + PIPE +
                            commands.joinToString(separator = "") + PIPE +
                            susResults.joinToString(separator = "") + PIPE +
                            hashcode.toString() + PIPE +
                            hash.toString() + PIPE +
                            (test xor hash).toString() + PIPE +
                            Hex.encodeLower(md5.digest().bytes)

                        Base64().encode(
                            AES.encryptAesCbc(
                                plaintext.encodeToByteArray(),
                                Hex.decode(KEY),
                                Base64().decode(IV, false),
                                CipherPaddingPKCS7,
                            ),
                            false,
                            false,
                        )
                    }
                }.await()
            }
        } catch (e: Exception) {
            runBlocking {
                async {
                    withContext(Dispatchers.Default) {
                        val plaintext = REPORT_ERROR + e.message + PIPE +
                            hashcode.toString() + PIPE +
                            hash.toString() + PIPE +
                            configId
                        Base64().encode(
                            AES.encryptAesCbc(
                                plaintext.encodeToByteArray(),
                                Hex.decode(KEY),
                                Base64().decode(IV, false),
                                CipherPaddingPKCS7,
                            ),
                            false,
                            false,
                        )
                    }
                }.await()
            }
        }
}
