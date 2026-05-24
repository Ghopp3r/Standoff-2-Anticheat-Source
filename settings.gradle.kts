pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
        maven { url = uri("$rootDir/offline-maven") }
    }
}

rootProject.name = "KotlinNativeForAndroid"
include(":shared")
