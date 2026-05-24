package com.android.kotlin.android

import kotlinx.cinterop.CPointed
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVarOf
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.get
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import platform.android.JNINativeInterface
import platform.android.jclass
import platform.android.jfieldID
import platform.android.jmethodID
import platform.android.jobject
import platform.android.jvalue

internal data class JniClass(val jclass: jclass)

internal data class JniObject(val jobject: jobject)

internal data class JniMethod(val jmethod: jmethodID)

internal data class JniField(val jfieldID: jfieldID)

internal fun asJniClass(ref: CPointer<out CPointed>?): JniClass =
    JniClass(ref ?: throw Exception("asJniClass return NULL jclass"))

internal fun asJniObject(ref: CPointer<out CPointed>?): JniObject =
    JniObject(ref ?: throw Exception("asJniObject return NULL jobject"))

internal fun asJniMethod(ref: jmethodID?): JniMethod =
    JniMethod(ref ?: throw Exception("asJniMethod return NULL jmethodID"))

internal fun asJniField(ref: jfieldID?): JniField =
    JniField(ref ?: throw Exception("asJniField return NULL jfieldID"))

internal class JniBridge(val jniEnv: CPointer<CPointerVarOf<CPointer<JNINativeInterface>>>) {
    private val jni: JNINativeInterface =
        jniEnv.pointed.value?.pointed ?: throw Exception("JniBridge jniEnv.pointed.pointed NULL")

    private val getJavaVM = jni.GetJavaVM ?: throw Exception("GetJavaVM NULL")
    private val newStringUTF = jni.NewStringUTF ?: throw Exception("NewStringUTF NULL")
    private val newObjectA = jni.NewObjectA ?: throw Exception("NewObjectA NULL")
    private val newObjectArray = jni.NewObjectArray ?: throw Exception("NewObjectArray NULL")
    private val setObjectArrayElement = jni.SetObjectArrayElement ?: throw Exception("SetObjectArrayElement NULL")
    private val deleteLocalRef = jni.DeleteLocalRef ?: throw Exception("DeleteLocalRef NULL")
    private val findClass = jni.FindClass ?: throw Exception("FindClass NULL")
    private val isInstanceOf = jni.IsInstanceOf ?: throw Exception("IsInstanceOf NULL")
    private val getObjectClass = jni.GetObjectClass ?: throw Exception("GetObjectClass NULL")
    private val getArrayLength = jni.GetArrayLength ?: throw Exception("GetArrayLength NULL")
    private val getStringUTFChars = jni.GetStringUTFChars ?: throw Exception("GetStringUTFChars NULL")
    private val releaseStringUTFChars = jni.ReleaseStringUTFChars ?: throw Exception("ReleaseStringUTFChars NULL")
    private val getMethodID = jni.GetMethodID ?: throw Exception("GetMethodID NULL")
    private val getFieldID = jni.GetFieldID ?: throw Exception("GetFieldID NULL")
    private val getStaticMethodID = jni.GetStaticMethodID ?: throw Exception("GetStaticMethodID NULL")
    private val getStaticFieldID = jni.GetStaticFieldID ?: throw Exception("GetStaticFieldID NULL")
    private val getStaticObjectField = jni.GetStaticObjectField ?: throw Exception("GetStaticObjectField NULL")
    private val getStaticLongField = jni.GetStaticLongField ?: throw Exception("GetStaticLongField NULL")
    private val getBooleanField = jni.GetBooleanField ?: throw Exception("GetBooleanField NULL")
    private val getObjectField = jni.GetObjectField ?: throw Exception("GetObjectField NULL")
    private val getObjectArrayElement = jni.GetObjectArrayElement ?: throw Exception("GetObjectArrayElement NULL")
    private val callVoidMethodA = jni.CallVoidMethodA ?: throw Exception("CallVoidMethodA NULL")
    private val callObjectMethodA = jni.CallObjectMethodA ?: throw Exception("CallObjectMethodA NULL")
    private val callBooleanMethodA = jni.CallBooleanMethodA ?: throw Exception("CallBooleanMethodA NULL")
    private val callStaticObjectMethodA = jni.CallStaticObjectMethodA ?: throw Exception("CallStaticObjectMethodA NULL")
    private val callStaticVoidMethodA = jni.CallStaticVoidMethodA ?: throw Exception("CallStaticVoidMethodA NULL")
    private val exceptionCheck = jni.ExceptionCheck ?: throw Exception("ExceptionCheck NULL")
    private val exceptionDescribe = jni.ExceptionDescribe ?: throw Exception("ExceptionDescribe NULL")
    private val exceptionOccurred = jni.ExceptionOccurred ?: throw Exception("ExceptionOccurred NULL")
    private val exceptionClear = jni.ExceptionClear ?: throw Exception("ExceptionClear NULL")
    private val pushLocalFrame = jni.PushLocalFrame ?: throw Exception("PushLocalFrame NULL")
    private val popLocalFrame = jni.PopLocalFrame ?: throw Exception("PopLocalFrame NULL")

    private fun check() {
        if (exceptionCheck(jniEnv).toInt() != 0) {
            val throwable = exceptionOccurred(jniEnv)
            exceptionDescribe(jniEnv)
            exceptionClear(jniEnv)
            memScoped {
                val objectClass = findClass(jniEnv, "java/lang/Object".cstr.ptr)
                val toStringMethod = getMethodID(
                    jniEnv, objectClass,
                    "toString".cstr.ptr, "()Ljava/lang/String;".cstr.ptr,
                )
                val message = callObjectMethodA(jniEnv, throwable, toStringMethod, null)
                throw Exception(toKString(message!!))
            }
        }
    }

    fun toJString(string: String): JniObject = memScoped {
        val jstring = newStringUTF(jniEnv, string.cstr.ptr)
        check()
        asJniObject(jstring).also { check() }
    }

    fun toKString(jobject: CPointer<out CPointed>): String? {
        val chars = getStringUTFChars(jniEnv, jobject, null) ?: return null
        val result = chars.toKString()
        releaseStringUTFChars(jniEnv, jobject, chars)
        return result
    }

    fun FindClass(name: String): JniClass = memScoped {
        val clazz = findClass(jniEnv, name.cstr.ptr)
        check()
        asJniClass(clazz).also { check() }
    }

    fun GetMethodID(jniClass: JniClass, name: String, sig: String): JniMethod = memScoped {
        val method = getMethodID(jniEnv, jniClass.jclass, name.cstr.ptr, sig.cstr.ptr)
        check()
        asJniMethod(method).also { check() }
    }

    fun GetObjectClass(jniObject: JniObject): JniClass = memScoped {
        val clazz = getObjectClass(jniEnv, jniObject.jobject)
        check()
        asJniClass(clazz).also { check() }
    }

    fun GetArrayLength(jniObject: JniObject): Int = memScoped {
        val length = getArrayLength(jniEnv, jniObject.jobject)
        check()
        length
    }

    fun IsInstanceOf(jniObject: JniObject, jniClass: JniClass): UByte = memScoped {
        val result = isInstanceOf(jniEnv, jniObject.jobject, jniClass.jclass)
        check()
        result
    }

    fun GetBooleanField(jniObject: JniObject, jniField: JniField): UByte = memScoped {
        val result = getBooleanField(jniEnv, jniObject.jobject, jniField.jfieldID)
        check()
        result
    }

    fun GetFieldID(jniClass: JniClass, name: String, sig: String): JniField = memScoped {
        val field = getFieldID(jniEnv, jniClass.jclass, name.cstr.ptr, sig.cstr.ptr)
        check()
        asJniField(field).also { check() }
    }

    fun GetObjectClass(jniClass: JniClass): JniClass = memScoped {
        val clazz = getObjectClass(jniEnv, jniClass.jclass)
        check()
        asJniClass(clazz).also { check() }
    }

    fun GetObjectArrayElement(jniObject: JniObject, index: Int): JniObject = memScoped {
        val element = getObjectArrayElement(jniEnv, jniObject.jobject, index)
        check()
        asJniObject(element).also { check() }
    }

    fun GetStaticLongField(jniClass: JniClass, jniField: JniField): Long = memScoped {
        val value = getStaticLongField(jniEnv, jniClass.jclass, jniField.jfieldID)
        check()
        value
    }

    fun GetStaticFieldID(jniClass: JniClass, name: String, sig: String): JniField = memScoped {
        val field = getStaticFieldID(jniEnv, jniClass.jclass, name.cstr.ptr, sig.cstr.ptr)
        check()
        asJniField(field).also { check() }
    }

    fun toString(jniObject: JniObject): String {
        val objectClass = GetObjectClass(jniObject)
        val toStringMethod = GetMethodID(objectClass, "toString", "()Ljava/lang/String;")
        val result = CallObjectMethod(jniObject, toStringMethod)
        return toKString(result.jobject) ?: throw NullPointerException()
    }

    fun toJValues(args: Array<out Any?>, memScope: MemScope): CPointer<jvalue> {
        val values = memScope.allocArray<jvalue>(args.size)
        for (i in args.indices) {
            when (val arg = args[i]) {
                null -> values[i].l = null
                is JniObject -> values[i].l = arg.jobject
                is String -> values[i].l = toJString(arg).jobject
                is Int -> values[i].i = arg
                is Long -> values[i].j = arg
                else -> throw Exception("Unsupported conversion for " + arg::class.simpleName)
            }
        }
        return values
    }

    fun CallObjectMethod(jniObject: JniObject, jniMethod: JniMethod): JniObject = memScoped {
        val result = callObjectMethodA(jniEnv, jniObject.jobject, jniMethod.jmethod, null)
        check()
        asJniObject(result).also { check() }
    }

    fun CallVoidMethod(jniObject: JniObject, jniMethod: JniMethod, vararg args: Any?): Unit = memScoped {
        val values = toJValues(args, this)
        callVoidMethodA(jniEnv, jniObject.jobject, jniMethod.jmethod, values)
        check()
    }

    fun CallObjectMethod(jniObject: JniObject, jniMethod: JniMethod, vararg args: Any?): JniObject = memScoped {
        val values = toJValues(args, this)
        val result = callObjectMethodA(jniEnv, jniObject.jobject, jniMethod.jmethod, values)
        check()
        asJniObject(result).also { check() }
    }

    fun CallObjectMethodSave(jniObject: JniObject, jniMethod: JniMethod, vararg args: Any?): JniObject? = memScoped {
        val values = toJValues(args, this)
        val result = callObjectMethodA(jniEnv, jniObject.jobject, jniMethod.jmethod, values)
        if (exceptionCheck(jniEnv).toInt() != 0) {
            exceptionClear(jniEnv)
            null
        } else {
            asJniObject(result)
        }
    }

    fun CallObjectMethod(jniClass: JniClass, jniMethod: JniMethod, vararg args: Any?): JniObject = memScoped {
        val values = toJValues(args, this)
        val result = callObjectMethodA(jniEnv, jniClass.jclass, jniMethod.jmethod, values)
        check()
        asJniObject(result).also { check() }
    }

    fun CallBooleanMethod(jniObject: JniObject, jniMethod: JniMethod, vararg args: Any?): UByte = memScoped {
        val values = toJValues(args, this)
        val result = callBooleanMethodA(jniEnv, jniObject.jobject, jniMethod.jmethod, values)
        check()
        result
    }

    fun CallStaticObjectMethod(jniClass: JniClass, jniMethod: JniMethod, vararg args: Any?): JniObject = memScoped {
        val values = toJValues(args, this)
        val result = callStaticObjectMethodA(jniEnv, jniClass.jclass, jniMethod.jmethod, values)
        check()
        asJniObject(result).also { check() }
    }

    fun CallStaticVoidMethod(jniClass: JniClass, jniMethod: JniMethod, vararg args: Any?): Unit = memScoped {
        val values = toJValues(args, this)
        callStaticVoidMethodA(jniEnv, jniClass.jclass, jniMethod.jmethod, values)
        check()
    }

    fun GetStaticMethodID(jniClass: JniClass, name: String, sig: String): JniMethod = memScoped {
        val method = getStaticMethodID(jniEnv, jniClass.jclass, name.cstr.ptr, sig.cstr.ptr)
        check()
        asJniMethod(method).also { check() }
    }

    fun NewObject(jniClass: JniClass, jniMethod: JniMethod): JniObject = memScoped {
        val obj = newObjectA(jniEnv, jniClass.jclass, jniMethod.jmethod, null)
        check()
        asJniObject(obj).also { check() }
    }

    fun NewObjectArray(length: Int, jniClass: JniClass): JniObject = memScoped {
        val array = newObjectArray(jniEnv, length, jniClass.jclass, null)
        check()
        asJniObject(array).also { check() }
    }

    fun SetObjectArrayElement(array: JniObject, index: Int, value: JniObject): Unit = memScoped {
        setObjectArrayElement(jniEnv, array.jobject, index, value.jobject)
        check()
    }

    fun SetObjectArrayElement(array: JniObject, index: Int, value: JniClass): Unit = memScoped {
        setObjectArrayElement(jniEnv, array.jobject, index, value.jclass)
        check()
    }
}
