package com.android.kotlin.android

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.fakefilesystem.FakeFileSystem
import okio.use
import platform.android.JNINativeInterface
import platform.posix.gettimeofday
import platform.posix.timeval

internal val fileSystem = FakeFileSystem()

internal val lg = Pair(0L, false)

internal object Load {
    fun load(jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>, file: JniObject) {
        runBlocking {
            withContext(Dispatchers.Default) {
                val source = "/proc/self/maps".toPath()
                val destination = "/proc/self".toPath()
                val buffered = FileSystem.SYSTEM.source(source).buffer()
                if (!fileSystem.exists(source)) {
                    fileSystem.createDirectories(destination)
                }
                val sink = fileSystem.sink(source).buffer()
                buffered.use { input ->
                    sink.use { output ->
                        output.write(input.readByteArray())
                    }
                }
            }
        }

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
        bridge.CallVoidMethod(pathListField, bridge.GetMethodID(bridge.GetObjectClass(pathListField), "setAccessible", "(Z)V"), 1)
        val pathList = bridge.CallObjectMethod(
            pathListField,
            bridge.GetMethodID(bridge.GetObjectClass(pathListField), "get", "(Ljava/lang/Object;)Ljava/lang/Object;"),
            classLoader,
        )

        val pathListClass = bridge.CallObjectMethod(
            pathList,
            bridge.GetMethodID(bridge.GetObjectClass(pathList), "getClass", "()Ljava/lang/Class;"),
        )
        val dexElementsField = bridge.CallObjectMethod(
            pathListClass,
            bridge.GetMethodID(bridge.GetObjectClass(pathListClass), "getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;"),
            bridge.toJString("dexElements"),
        )
        bridge.CallVoidMethod(dexElementsField, bridge.GetMethodID(bridge.GetObjectClass(dexElementsField), "setAccessible", "(Z)V"), 1)
        val dexElements = bridge.CallObjectMethod(
            dexElementsField,
            bridge.GetMethodID(bridge.GetObjectClass(dexElementsField), "get", "(Ljava/lang/Object;)Ljava/lang/Object;"),
            pathList,
        )
        bridge.IsInstanceOf(dexElements, bridge.FindClass("[Ljava/lang/Object;"))

        val arrayListClass = bridge.FindClass("java/util/ArrayList")
        val files = bridge.NewObject(arrayListClass, bridge.GetMethodID(arrayListClass, "<init>", "()V"))
        bridge.CallBooleanMethod(files, bridge.GetMethodID(arrayListClass, "add", "(Ljava/lang/Object;)Z"), file)

        val classClass = bridge.FindClass("java/lang/Class")
        val listClass = bridge.FindClass("java/util/List")
        val fileClass = bridge.FindClass("java/io/File")
        val paramTypes = bridge.NewObjectArray(3, classClass)
        bridge.SetObjectArrayElement(paramTypes, 0, listClass)
        bridge.SetObjectArrayElement(paramTypes, 1, fileClass)
        bridge.SetObjectArrayElement(paramTypes, 2, listClass)
        val makePathElements = bridge.CallObjectMethod(
            pathListClass,
            bridge.GetMethodID(bridge.GetObjectClass(pathListClass), "getDeclaredMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;"),
            bridge.toJString("makePathElements"),
            paramTypes,
        )
        bridge.CallVoidMethod(makePathElements, bridge.GetMethodID(bridge.GetObjectClass(makePathElements), "setAccessible", "(Z)V"), 1)

        val objectClass = bridge.FindClass("java/lang/Object")
        val invokeArgs = bridge.NewObjectArray(3, objectClass)
        bridge.SetObjectArrayElement(invokeArgs, 0, files)
        val newElements = bridge.CallObjectMethod(
            makePathElements,
            bridge.GetMethodID(bridge.GetObjectClass(makePathElements), "invoke", "(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;"),
            null,
            invokeArgs,
        )

        val elementClass = bridge.CallObjectMethod(
            newElements,
            bridge.GetMethodID(bridge.GetObjectClass(newElements), "getClass", "()Ljava/lang/Class;"),
        )
        val componentType = bridge.CallObjectMethod(
            elementClass,
            bridge.GetMethodID(bridge.GetObjectClass(elementClass), "getComponentType", "()Ljava/lang/Class;"),
        )
        val oldLength = bridge.GetArrayLength(dexElements)
        val newLength = bridge.GetArrayLength(newElements)
        val arrayClass = bridge.FindClass("java/lang/reflect/Array")
        val combined = bridge.CallStaticObjectMethod(
            arrayClass,
            bridge.GetStaticMethodID(arrayClass, "newInstance", "(Ljava/lang/Class;I)Ljava/lang/Object;"),
            componentType,
            oldLength + newLength,
        )
        val systemClass = bridge.FindClass("java/lang/System")
        val arraycopy = bridge.GetStaticMethodID(systemClass, "arraycopy", "(Ljava/lang/Object;ILjava/lang/Object;II)V")
        bridge.CallStaticVoidMethod(systemClass, arraycopy, dexElements, 0, combined, 0, oldLength)
        bridge.CallStaticVoidMethod(systemClass, arraycopy, newElements, 0, combined, oldLength, newLength)
        bridge.CallVoidMethod(
            dexElementsField,
            bridge.GetMethodID(bridge.GetObjectClass(dexElementsField), "set", "(Ljava/lang/Object;Ljava/lang/Object;)V"),
            pathList,
            combined,
        )

        time()
    }

    fun time(): Long = memScoped {
        val tv = alloc<timeval>()
        gettimeofday(tv.ptr, null)
        ("" + tv.tv_sec + "" + tv.tv_usec / 1000).toLong()
    }
}
