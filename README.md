# Standoff 2 Anticheat Source

Reconstructed source of the **old `0.23.1` anti-cheat** of the game *Standoff 2* (axlebolt):
the native `libshared.so` module, rebuilt as a buildable Kotlin/Native (KMP) project for `androidNativeArm32` + `androidNativeArm64`.

It runs inside the app process, collects a tamper/environment report, encrypts it, and hands it back to the host for delivery to the server. A second path drops and splices an embedded Java payload (`dropped.dex`) into the running `ClassLoader`.

The Kotlin side does the orchestration, crypto and `/proc` scanning; the Java side (`SharedClass`, shipped verbatim as `dropped.dex`) does the platform-specific checks (root, VPN, overlays, Magisk, signatures) that the native code calls back into over JNI.

## Layout

```
settings.gradle.kts · gradle.properties · gradlew[.bat] · build.cmd · build.sh
offline-maven/                 local mirror of the okio klibs (offline builds)
shared/
  build.gradle.kts             KMP module, two androidNative sharedLib targets
  src/androidNativeMain/kotlin/com/android/kotlin/android/
      Fibonacci.kt   entry points + integrity globals (decoy file name)
      JniBridge.kt   typed JNI wrapper (FindClass / Call*Method / fields / arrays)
      JavaProxy.kt   instantiates SharedClass, calls its check methods
      SystemCall.kt  builds the full report map and serializes it to JSON
      Props.kt       reads ~26 system properties
      Maps.kt        parses /proc/self/maps (rxs / rxa / find)
      Libs.kt        MD5 of the APK + loaded native libraries (self-integrity)
      Load.kt        dex injector (reflection into DexPathList)
      FileJava.kt    dex dropper (writes dropped.dex to a temp file)
      RepCall.kt     server-config-driven probe + report frame
      Payload.kt     dropped.dex as a Base64 constant
      crypt/         AES (T-table) · CBC · PKCS7 · Base64 · MD5 · Hex
  dex/
      dropped.dex    payload bytes (== Payload.dexPayload)
      src/.../{SharedClass,MakeClass}.java   decompiled reference of the payload
```

## Build

Needs JDK 24 and the Kotlin/Native konan toolchain (downloaded by Gradle on the first
online build; afterwards it builds fully offline against `offline-maven/` and the Maven
Central cache).

```
build.cmd      # Windows
./build.sh     # POSIX
```

Outputs:

```
shared/build/bin/androidNativeArm64/releaseShared/libshared.so   (+ libshared_api.h)
shared/build/bin/androidNativeArm32/releaseShared/libshared.so
```

## How it works

The library exports exactly **five** C entry points (Kotlin/Native lowers top-level
functions to `_konan_function_0..4`, ordered alphabetically by name):

| # | Function | C signature | Purpose |
|---|----------|-------------|---------|
| 0 | `auth_system` | `const char*(void* env)` | Build the report, AES-CBC encrypt it, return Base64. The main "is this device/process clean?" call. |
| 1 | `load` | `void(void)` | Start background watchdog coroutines: a timing warm-up and an `inotify` watch on `/sys/fs/selinux/enforce` (SELinux-disable detection). |
| 2 | `load_dex` | `const char*(void* env)` | Drop `dropped.dex` to a temp file and splice it into the app `ClassLoader`; return a JSON status. |
| 3 | `reportA` | `const char*(void* env, const char* config, const char* configId)` | Run a **server-driven** probe set described by `config`, build a report frame, AES-CBC encrypt it, return Base64. |
| 4 | `test` | `void(void* env)` | Fire-and-forget background reporter (same report+encrypt as `auth_system`, async). |

**When each runs.** `auth_system` and `load_dex` fire during **account log-in / authorization** - the device report is sent with the auth handshake, and the dropped dex provides the Java checks (`SharedClass`) that the report relies on. `reportA` is invoked **on match join and when a player files a report/complaint**, with the exact probe set chosen server-side per call.

### The report (`auth_system` / `test`)

`SystemCall(env).t()` builds an ordered map and serializes it to JSON. Fields:

| key | source | meaning |
|-----|--------|---------|
| `time` | `SharedClass.time` | `System.currentTimeMillis()` snapshot |
| `lib` | `Libs.getJ()` | `{ "<filename>": "<md5>" }` — MD5 of the APK and loaded native libs |
| `props` | `Props.t()` | ~26 system properties (`ro.debuggable`, fingerprint, selinux, vmos.root, …) |
| `win` | `SharedClass.checkWin` | top-level windows with `WindowManager.LayoutParams` → overlay detection |
| `app` | `SharedClass.checkV` | recently-installed non-system apps requesting overlay/wifi perms |
| `file` | `SharedClass.checkSu` | which known `su`/root binaries exist on disk |
| `mag` | `SharedClass.checkMag` | installed packages whose name contains `magisk` |
| `hag` | `SharedClass.hag` (native) | host-provided check |
| `connect` | `SharedClass.checkVPN` | per active network: `hasTransport(VPN)\|hasCapability(NOT_VPN)` |
| `finish` | timing | elapsed build time |
| `fps` | constant `"341"` | length-encoded on serialize: `sum(c%5)+len` → `"10"` |

The JSON is then `Base64(AES-CBC/PKCS7(json))`:

```
key = Hex.decode("c821120211cea88bf2f69631b3d9e9febfe7")   # first 16 bytes used (AES-128)
iv  = Base64.decode("yCESAhHOqIvy9pYXs9np/g==")
out = Base64.encode( AES-CBC( utf8(json), key, iv, PKCS7 ) )
```

### The server-driven probe (`reportA`)

`config` arrives Base64-encoded and XOR-obfuscated. It is decoded, then each byte is XORed with the repeating key `"1493"`. The plaintext is split by `|` into sections; the interesting ones are **section 2** (a comma list of property names to read) and **section 3** (a comma list of commands). Each command is dispatched by prefix:

| command | action |
|---------|--------|
| `SUS&<sec>&<mode>` | scan `/proc/self/maps`, keep modules whose backing file was accessed in the last `<sec>` s; `mode` 1 = all, 2 = `apk`/`dex`, 3 = + `.so` |
| `RXS&<pattern>` | `Maps.rxs(pattern)` — list mapped paths matching the regex |
| `RXA&<pattern>` | `Maps.rxa(pattern)` — first regex match in the raw maps text |
| `RES&<pattern>&<mode>` | `Maps.find(pattern, mode)` — `path:size:offset` for each matching module |

Results + the requested properties feed an MD5, and the frame is assembled, encrypted (transport key `…f69617…`, same IV, PKCS7) and Base64-returned. On any exception a `REPORT_ERROR` fallback frame is sent instead.

## Integration (host side)

`libshared.so` exposes the five functions through the generated `libshared_api.h` symbol table (no `JNI_OnLoad` / `RegisterNatives` of its own). A host loads the library, grabs the symbol struct, and forwards the live `JNIEnv*` into the entry points. Minimal JNI glue:

```c
#include "libshared_api.h"

// The functions live under their package path in the symbol struct:
// libshared_symbols()->kotlin.root.com.android.kotlin.android.<fn>
#define LS libshared_symbols()->kotlin.root.com.android.kotlin.android

JNIEXPORT void JNICALL
Java_com_android_kotlin_android_android_SharedClass_init(JNIEnv* env, jobject thiz) {
    LS.load();                           // start watchdogs
}

JNIEXPORT jstring JNICALL
Java_com_android_kotlin_android_android_SharedClass_auth(JNIEnv* env, jobject thiz) {
    const char* b64 = LS.auth_system(env);               // encrypted report
    return (*env)->NewStringUTF(env, b64);
}

JNIEXPORT jstring JNICALL
Java_com_android_kotlin_android_android_SharedClass_report(JNIEnv* env, jobject thiz, jstring cfg, jstring id) {
    const char* c  = (*env)->GetStringUTFChars(env, cfg, 0);
    const char* i  = (*env)->GetStringUTFChars(env, id, 0);
    const char* b64 = LS.reportA(env, c, i);
    return (*env)->NewStringUTF(env, b64);
}
```

Kotlin/Java caller:

```kotlin
class SharedClass {
    external fun init()
    external fun auth(): String          // -> Base64 of the encrypted report
    external fun report(cfg: String, id: String): String
}

val enc = SharedClass().also { it.init() }.auth()   // send `enc` to the server
```

The host must hold the `JNIEnv*` for the calling thread; the entry points use it to call back into `SharedClass`. `load_dex` requires the app `ClassLoader` to be a `BaseDexClassLoader` (the standard Android app loader).

### From Unity (C# / il2cpp)

Standoff 2 is a Unity game, so the C# side does not touch `libshared.so` directly - it talks to the Java `SharedClass`, whose native methods are the JNI glue above. Use `AndroidJavaObject` (which provides the `JNIEnv*` for you):

```csharp
using UnityEngine;

// once, at startup
var shared = new AndroidJavaObject("com.android.kotlin.android.android.SharedClass");
shared.Call("init");                              // -> load() : start watchdogs

// at account log-in / authorization
string auth = shared.Call<string>("auth");        // Base64 encrypted report -> auth server

// on match join / player report (config + configId come from the server)
string frame = shared.Call<string>("report", config, configId);
```

`AndroidJavaObject.Call` marshals the arguments and supplies the live JNI environment, so the native code receives a valid `env` and can call back into `SharedClass`. Run it on the Android UI/JNI-attached thread (e.g. inside an `AndroidJavaProxy` callback or via `AndroidJNI.AttachCurrentThread()` if you call from a background thread).

## Data formats & detection examples

**Decrypted `auth_system` report** (what the server reconstructs after AES decrypt):

```json
{
  "time":"1684739000123",
  "lib":{"base.apk":"3f9c1a20...","libil2cpp.so":"f0a3d0f8...","libmain.so":"52eb0866..."},
  "props":{"ro.debuggable":"0","ro.build.fingerprint":"Xiaomi/...","ro.boot.selinux":"enforcing"},
  "win":{},
  "app":[{"apkname":"com.example.overlay","apk_hash":"a1b2c3...","apk_s":1234567}],
  "file":{},
  "mag":{},
  "hag":"ok",
  "connect":{"100":"false|true"},
  "finish":"412",
  "fps":"10"
}
```

Reading the detections in that sample: `file:{}` and `mag:{}` empty → no su binary / no Magisk package found; a populated `app` entry → a recently-installed app that can draw overlays / change wifi and is **not** platform-signed; `win:{}` → no active overlay window; `connect` value `false|true` → that network is not a VPN transport but has the `NOT_VPN` capability (a VPN would read `true|false`).

**`reportA` round-trip.** Server wants to know whether `libmain.so` is mapped and to read `ro.debuggable`. It builds plaintext, XORs it with `"1493"`, Base64s it → `config`, and picks a `configId`:

```
config plaintext : AUTO_REPORT_R_main||ro.debuggable|RES&libmain.so&1
configId         : 6414c5d3c2296756811d8658
```

The device returns `Base64(AES-CBC(frame))`; decrypted `frame`:

```
AUTO_REPORT_R_main|6414c5d3c2296756811d8658|0|/data/app/~~.../lib/arm64/libmain.so:12288:12288|3724546320|1|0|806d19defa1f09bef308d1c6f4093cb5302031
└ name ──────────┘└ configId ─────────────┘└p┘└ RES result path:size:offset───────────────────┘└hashcode┘└h┘┘└ md5 (19 bytes hex) ┘
```

i.e. `RES&libmain.so&1` resolved to the module's `path:size:offset`. `RXS&.so` would list every mapped `.so`; `SUS&300&3` would list `apk`/`dex`/`.so` files touched in the last 300 s — that is how a freshly side-loaded module or injected library gets caught.

**Error frame** (any exception during `reportA`):

```
REPORT_ERROR|<exception message or "null">|3724546320|1|6414c5d3c2296756811d8658
```

`hashcode` is a per-process runtime identity hash, `hash = hashcode % 13`, and the trailing `^` field is `test xor hash` — the values rotate every process launch, which is expected.
