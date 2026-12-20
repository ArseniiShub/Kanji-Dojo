@file:OptIn(ExperimentalBuildToolsApi::class, ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.buildtools.api.ExperimentalBuildToolsApi
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    alias(libs.plugins.build.config)
    id("app.cash.sqldelight")
    id("dev.detekt")
}

detekt {
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
}

dependencies {
    detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8")
}

// Android-only iteration builds (-PkanjiDojoAndroidOnly) skip the desktop
// stack entirely: no jvm target, no jvm source sets, no desktop module
// (see settings.gradle.kts). Ship builds keep everything.
val androidOnly = gradle.startParameter.projectProperties.containsKey("kanjiDojoAndroidOnly")

kotlin {

    if (!androidOnly) jvm()

    android {
        namespace = "io.github.arseniishub.kanjidojo.core"
        // Compose 1.13 Android artifacts require the 37.1+ minor SDK release.
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 26

        androidResources {
            enable = true
        }

        optimization {
            consumerKeepRules.apply {
                publish = true
                file("consumer-rules.pro")
            }
        }
    }

    jvmToolchain(17)
    compilerOptions {
        // PlatformFile is an intentional expect/actual class; opt out of the beta warning
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain {
            dependencies {
                api(libs.compose.ui)
                api(libs.compose.foundation)
                api(libs.compose.material)
                api(libs.compose.material3)
                api(libs.material3.window.size.clazz)
                api(libs.compose.runtime)
                api(libs.compose.material.icons.core)
                api(libs.compose.components.resources)

                api(libs.koin.core)
                api(libs.koin.compose)
                api(libs.koin.compose.viewmodel)

                api(libs.kotlinx.datetime)
                api(libs.kotlinx.serialization.json)

                implementation(libs.datastore.preferences.core)
                implementation(libs.wanakana.core)

                api(libs.ktor.client.core)
                implementation(libs.ktor.client.cio)
                implementation(libs.ktor.client.auth)

                api(libs.aboutlibraries.core)

                api(libs.compose.reorderable)
            }
        }
        androidMain {
            dependencies {
                implementation(libs.sqldelight.android.driver)

                api(libs.lifecycle.viewmodel.ktx)
                api(libs.lifecycle.livedata.ktx)

                implementation(libs.work.runtime.ktx)

                api(libs.koin.android)
                api(libs.koin.androidx.compose)

                implementation(libs.navigation.compose)
                api(libs.activity.compose)
                api(libs.datastore.preferences)
                api(libs.compose.ui.tooling)

                api(libs.core.ktx)
                api(libs.appcompat)
                implementation(libs.media3.exoplayer)
            }
        }
        if (!androidOnly) {
            jvmMain {
                dependencies {
                    implementation(libs.compose.ui)
                    implementation(libs.compose.foundation)
                    implementation(libs.compose.material)
                    implementation(libs.sqldelight.jvm.sqlite.driver)
                }
            }
        }
    }
}

compose.resources {
    generateResClass = always
    packageOfResClass = "io.github.arseniishub.kanjidojo"
    publicResClass = true
}

registerPrepareAppAssetTasks(androidOnly)

sqldelight {
    linkSqlite = true
    databases {
        create("AppDataDatabase") {
            packageName.set("io.github.arseniishub.kanjidojo.core.appData.db")
            srcDirs("src/commonMain/sqldelight_app_data")
        }
        create("UserDataDatabase") {
            packageName.set("io.github.arseniishub.kanjidojo.core.userData.db")
            srcDirs("src/commonMain/sqldelight_user_data")
        }
    }
}

buildConfig {

    packageName = "io.github.arseniishub.kanjidojo"

    buildConfigField("versionCode", AppVersion.versionCode.toLong())
    buildConfigField("versionName", AppVersion.versionName)
    buildConfigField("appDataAssetName", AppAssets.AppDataAssetFileName)
    buildConfigField("appDataAssetHashName", AppAssets.AppDataAssetHashFileName)
    buildConfigField("appDataDatabaseVersion", AppAssets.APP_DATA_DATABASE_VERSION)

    val kanaVoiceFieldName = "kanaVoiceAssetName"

    sourceSets.getByName("androidMain") {
        buildConfigField(
            name = kanaVoiceFieldName,
            value = AppAssets.kanaVoiceOpus.fileName
        )
    }

    if (!androidOnly) {
        sourceSets.getByName("jvmMain") {
            buildConfigField(
                name = kanaVoiceFieldName,
                value = AppAssets.kanaVoiceWav.fileName
            )
        }
    }

}
