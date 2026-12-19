pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }

    val kotlinVersion = "2.5.0"
    val agpVersion = "9.5.3"

    plugins {
        kotlin("multiplatform") version kotlinVersion
        kotlin("plugin.serialization") version kotlinVersion
        kotlin("plugin.compose") version kotlinVersion
        id("com.android.application") version agpVersion
        id("com.android.kotlin.multiplatform.library") version agpVersion
        id("org.jetbrains.compose") version "1.13.0"
        id("app.cash.sqldelight") version "2.4.1"
        id("dev.detekt") version "2.0.0-alpha.8"
        id("com.mikepenz.aboutlibraries.plugin") version "15.3.0"
        id("com.mikepenz.aboutlibraries.plugin.android") version "15.3.0"
    }
}

rootProject.name = "kanji-dojo"
include(":app", ":core")
// Android-only iteration builds (-PkanjiDojoAndroidOnly) skip the desktop
// module and core's jvm target entirely; ship builds keep everything.
if (!gradle.startParameter.projectProperties.containsKey("kanjiDojoAndroidOnly")) {
    include(":desktopApp")
}
