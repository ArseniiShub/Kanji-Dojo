plugins {
    id("com.android.application")
    kotlin("plugin.parcelize")
    kotlin("plugin.compose")
    id("com.mikepenz.aboutlibraries.plugin.android")
}

kotlin {
    jvmToolchain(17)
}

android {

    namespace = "ua.syt0r.kanji"

    compileSdk = 37
    // Compose 1.13 Android artifacts require the 37.1+ minor SDK release.
    compileSdkMinor = 2
    defaultConfig {
        applicationId = "ua.syt0r.kanji"
        minSdk = 26
        targetSdk = 36
        versionCode = AppVersion.versionCode
        versionName = AppVersion.versionName
    }

    buildTypes {
        val debug = getByName("debug") {
            versionNameSuffix = "-debug"
            applicationIdSuffix = ".dev"
        }

        val release = getByName("release") {
            // Minification removed project-wide: release builds never run R8
            // or resource shrinking. Builds stay fast and config simple; the
            // APK is larger (~60 MB vs ~47 MB) but functionally identical.
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

    flavorDimensions += "version"

    productFlavors {
        create("fdroid") {
            dimension = "version"
            // Local builds default to a distinct package so they can be installed
            // alongside the developer-signed F-Droid build (".fdroid") on the same
            // phone. Pass -PfdroidAppIdSuffix=.fdroid to build the original package.
            applicationIdSuffix = providers.gradleProperty("fdroidAppIdSuffix").orElse(".fdroid.fixed").get()
        }
    }

    buildFeatures {
        compose = true
    }

    val keystoreFile = rootProject.file("keystore.jks")

    val signedBuildSigningConfig = signingConfigs.create("signedBuild") {
        storeFile = keystoreFile
        System.getenv("KEYSTORE_PASS")?.let { storePassword = it }
        System.getenv("SIGN_KEY")?.let { keyAlias = it }
        System.getenv("SIGN_PASS")?.let { keyPassword = it }
    }

    val debugSigningConfig = signingConfigs.getByName("debug")

    buildTypes.forEach {
        it.signingConfig = if (keystoreFile.exists()) {
            signedBuildSigningConfig
        } else {
            debugSigningConfig
        }
    }

    dependenciesInfo {
        // Removes a signing block with encrypted data for reproducible F-Droid builds
        includeInApk = false
    }

}

dependencies {
    implementation(project(":core"))
}

aboutLibraries {
    collect.configPath.set(rootProject.layout.projectDirectory.dir("core/credits"))
    export.excludeFields.set(setOf("generated"))
}
