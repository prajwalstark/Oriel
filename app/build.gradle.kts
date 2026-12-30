import java.util.Properties

// For Android Studio. The app has no dependencies. What is not Java comes from prebuilt/, which scripts/build_apk.sh makes
// anew from kernel/, driver/, shell/, setup/ and core/; scripts/build_apk.sh --prebuilt makes the same APK without Gradle.
plugins {
    id("com.android.application")
}

val oriel = Properties().apply { rootProject.file("oriel.properties").inputStream().use { load(it) } }

require(rootProject.file("prebuilt/lib/arm64-v8a/libpocketnt.so").isFile) {
    "prebuilt/ is empty. Run scripts/build_apk.sh once, which builds the engine and the core: docs/building.md"
}

android {
    namespace = "org.oriel.app"
    compileSdk = oriel.getProperty("compileSdk").toInt()
    enableKotlin = false

    defaultConfig {
        applicationId = oriel.getProperty("applicationId")
        minSdk = oriel.getProperty("minSdk").toInt()
        targetSdk = oriel.getProperty("targetSdk").toInt()
        versionCode = oriel.getProperty("versionCode").toInt()
        versionName = oriel.getProperty("versionName")
        ndk { abiFilters += "arm64-v8a" }
    }
    sourceSets["main"].apply {
        manifest.srcFile("AndroidManifest.xml")
        java.directories.apply { clear(); add("src") }
        res.directories.apply { clear(); add("res") }
        assets.directories.apply { clear(); add("../prebuilt/assets") }
        jniLibs.directories.apply { clear(); add("../prebuilt/lib") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // libpocketnt.so and its like are programs: Android has to put them into a folder, from where they are started.
    packaging.jniLibs {
        useLegacyPackaging = true
        keepDebugSymbols += "**/*.so"
    }
    lint {
        abortOnError = false
    }
}
