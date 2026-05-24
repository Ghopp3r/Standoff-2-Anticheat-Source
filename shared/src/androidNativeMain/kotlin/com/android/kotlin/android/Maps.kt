package com.android.kotlin.android

import com.android.kotlin.android.crypt.Hex
import com.android.kotlin.android.crypt.toString
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import platform.posix.O_CLOEXEC
import platform.posix.O_RDONLY
import platform.posix.open
import platform.posix.read

internal data class Map(
    var size: Long,
    val permissions: String,
    var offset: Long,
    val device: String,
    val inode: String,
    val pathname: String,
)

internal class Maps {
    val map = HashMap<String, Map>()

    fun rxs(pattern: String): String = memScoped {
        val buffer = allocArray<ByteVar>(512)
        val fd = open("/proc/self/maps", O_RDONLY or O_CLOEXEC)
        var content = ""
        if (fd != 0) {
            while (true) {
                val n = read(fd, buffer, 256.convert())
                if (n <= 0) break
                content += buffer.toKString()
            }
        }
        val list = ArrayList<String>()
        content.split("\n")
            .map { Regex("\\s+").replace(it, " ") }
            .map { it.split(" ") }
            .filter { it.size == 6 }
            .forEach { columns ->
                val path = columns[5]
                if (!path.startsWith("[")) {
                    if (Regex(pattern).find(path) != null) {
                        list.add(path)
                    }
                }
            }
        list.toString()
    }

    fun rxa(pattern: String): String = memScoped {
        val buffer = allocArray<ByteVar>(512)
        val fd = open("/proc/self/maps", O_RDONLY or O_CLOEXEC)
        var content = ""
        if (fd != 0) {
            while (true) {
                val n = read(fd, buffer, 256.convert())
                if (n <= 0) break
                content += buffer.toKString()
            }
        }
        if (Regex(pattern).find(content) != null) Regex(pattern).find(content)!!.value else ""
    }

    fun find(pattern: String, mode: Int): String {
        memScoped {
            val buffer = allocArray<ByteVar>(512)
            val fd = open("/proc/self/maps", O_RDONLY or O_CLOEXEC)
            var content = ""
            if (fd != 0) {
                while (true) {
                    val n = read(fd, buffer, 256.convert())
                    if (n <= 0) break
                    content += buffer.toKString()
                }
            }
            content.split("\n")
                .filter { it.contains(pattern) }
                .map { Regex("\\s+").replace(it, " ") }
                .forEach { line ->
                    val columns = line.split(" ")
                    if (columns.size == 6) {
                        if (!columns[5].startsWith("[")) {
                            if (map.containsKey(columns[5])) {
                                val entry = map[columns[5]]!!
                                val range = columns[0].split("-")
                                entry.size += range.last().toLong(16) - range.first().toLong(16)
                                entry.offset += columns[2].toLong(16)
                                map[columns[5]] = entry
                            } else {
                                val range = columns[0].split("-")
                                Hex.decode(range.last())
                                map[columns[5]] = Map(
                                    range.last().toLong(16) - range.first().toLong(16),
                                    columns[1],
                                    columns[2].toLong(16),
                                    columns[3],
                                    columns[4],
                                    columns[5],
                                )
                            }
                        }
                    }
                }
        }
        return map.toString(mode)
    }
}
