plugins {
    kotlin("multiplatform") version "1.8.20"
    kotlin("plugin.serialization") version "1.8.20"
}

group = "com.android.kotlin"
version = "0.23.1"

kotlin {
    androidNativeArm32 {
        binaries { sharedLib { baseName = "shared" } }
    }
    androidNativeArm64 {
        binaries { sharedLib { baseName = "shared" } }
    }

    sourceSets {
        val androidNativeMain by creating {
            dependencies {
                implementation("org.danbrough.kotlinx:kotlinx-coroutines-core:1.6.4")
                implementation("org.danbrough.okio:okio:3.3.0-alpha01")
                implementation("org.danbrough.okio:okio-fakefilesystem:3.3.0-alpha01")
            }
        }
        val androidNativeArm32Main by getting { dependsOn(androidNativeMain) }
        val androidNativeArm64Main by getting { dependsOn(androidNativeMain) }
    }
}
