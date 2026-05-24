package com.android.kotlin.android

import com.android.kotlin.android.crypt.Hex
import com.android.kotlin.android.crypt.MD5
import com.android.kotlin.android.crypt.sum
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import platform.android.JNINativeInterface

internal class Libs(val jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>) {
    fun readFileIntoByteArray(path: Path): String {
        val md5 = MD5()
        val source = FileSystem.SYSTEM.source(path).buffer()
        val buffer = Buffer()
        repeat(35) {
            source.read(buffer, buffer.size)
            val bytes = buffer.readByteArray(buffer.size)
            md5.update(bytes, 0, bytes.size)
        }
        source.close()
        return Hex.encodeLower(md5.digest().bytes)
    }

    suspend fun getJ(): String = withContext(Dispatchers.Default) {
        val map = HashMap<String, String>()
        val bridge = JniBridge(jniEnv)

        val clazz = bridge.FindClass(vivoxclass)
        val classLoader = bridge.CallObjectMethod(
            clazz,
            bridge.GetMethodID(bridge.GetObjectClass(clazz), "getClassLoader", "()Ljava/lang/ClassLoader;"),
        )

        val loaderClass = bridge.CallObjectMethod(
            classLoader,
            bridge.GetMethodID(bridge.GetObjectClass(classLoader), "getClass", "()Ljava/lang/Class;"),
        )
        val baseDexClassLoader = bridge.CallObjectMethod(
            loaderClass,
            bridge.GetMethodID(bridge.GetObjectClass(loaderClass), "getSuperclass", "()Ljava/lang/Class;"),
        )

        val pathListField = bridge.CallObjectMethod(
            baseDexClassLoader,
            bridge.GetMethodID(bridge.GetObjectClass(baseDexClassLoader), "getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;"),
            bridge.toJString("pathList"),
        )
        bridge.CallVoidMethod(
            pathListField,
            bridge.GetMethodID(bridge.GetObjectClass(pathListField), "setAccessible", "(Z)V"),
            1,
        )

        val pathList = bridge.CallObjectMethod(
            pathListField,
            bridge.GetMethodID(bridge.GetObjectClass(pathListField), "get", "(Ljava/lang/Object;)Ljava/lang/Object;"),
            classLoader,
        )

        val pathListClass = bridge.CallObjectMethod(
            pathList,
            bridge.GetMethodID(bridge.GetObjectClass(pathList), "getClass", "()Ljava/lang/Class;"),
        )
        val elementsField = bridge.CallObjectMethod(
            pathListClass,
            bridge.GetMethodID(bridge.GetObjectClass(pathListClass), "getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;"),
            bridge.toJString("nativeLibraryPathElements"),
        )
        bridge.CallVoidMethod(
            elementsField,
            bridge.GetMethodID(bridge.GetObjectClass(elementsField), "setAccessible", "(Z)V"),
            1,
        )
        val elements = bridge.CallObjectMethod(
            elementsField,
            bridge.GetMethodID(bridge.GetObjectClass(elementsField), "get", "(Ljava/lang/Object;)Ljava/lang/Object;"),
            pathList,
        )

        val length = bridge.GetArrayLength(elements)
        for (i in 1..length) {
            val element = bridge.GetObjectArrayElement(elements, i - 1)

            val elementClass = bridge.CallObjectMethod(
                element,
                bridge.GetMethodID(bridge.GetObjectClass(element), "getClass", "()Ljava/lang/Class;"),
            )
            val componentType = bridge.CallObjectMethod(
                elementClass,
                bridge.GetMethodID(bridge.GetObjectClass(elementClass), "getComponentType", "()Ljava/lang/Class;"),
            )
            val getDeclaredField = bridge.GetMethodID(
                bridge.GetObjectClass(componentType), "getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;",
            )
            val field = bridge.CallObjectMethodSave(componentType, getDeclaredField, bridge.toJString("path")) ?: run {
                val dir = bridge.CallObjectMethodSave(componentType, getDeclaredField, bridge.toJString("dir"))
                    ?: throw Exception("Error getDeclaredField dir/path")
                val zip = bridge.CallObjectMethodSave(componentType, getDeclaredField, bridge.toJString("zip"))
                if (zip != null) {
                    val isDirectory = bridge.GetBooleanField(
                        element,
                        bridge.GetFieldID(bridge.GetObjectClass(element), "isDirectory", "Z"),
                    )
                    if (isDirectory.toInt() < 1) zip else dir
                } else {
                    dir
                }
            }
            run {
                bridge.CallVoidMethod(field, bridge.GetMethodID(bridge.GetObjectClass(field), "setAccessible", "(Z)V"), 1)
                val file = bridge.CallObjectMethod(
                    field,
                    bridge.GetMethodID(bridge.GetObjectClass(field), "get", "(Ljava/lang/Object;)Ljava/lang/Object;"),
                    element,
                )
                val path = bridge.toString(file).toPath()
                withContext(Dispatchers.Default) {
                    val metadata = FileSystem.SYSTEM.metadata(path)
                    if (path.toString().contains("app")) {
                        if (metadata.isDirectory) {
                            FileSystem.SYSTEM.list(path).forEach { child ->
                                if (FileSystem.SYSTEM.metadata(child).isRegularFile) {
                                    map[child.toString()] = readFileIntoByteArray(child)
                                }
                            }
                        } else if (metadata.isRegularFile) {
                            map[path.toString()] = readFileIntoByteArray(path)
                        }
                    } else {
                        if (metadata.isDirectory) {
                            val children = FileSystem.SYSTEM.list(path)
                            println("DEBUG red : " + children.size)
                            children.take(10).forEach { child ->
                                if (FileSystem.SYSTEM.metadata(child).isRegularFile) {
                                    map[child.toString()] = readFileIntoByteArray(child)
                                }
                            }
                        } else if (metadata.isRegularFile) {
                            map[path.toString()] = readFileIntoByteArray(path)
                        }
                    }
                }
            }
        }

        val result = StringBuilder()
        result.append("{")
        for (entry in map.entries.sortedBy { it.key.sum() }) {
            val builder = StringBuilder()
            builder.append("\"")
            builder.append(entry.key.split("/").last())
            builder.append("\":\"")
            builder.append(entry.value)
            builder.append("\",")
            result.append(builder.toString())
        }
        result.deleteAt(result.length - 1)
        result.append("}")
        result.toString()
    }
}
