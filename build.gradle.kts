import dev.detekt.gradle.Detekt

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}

plugins {
    kotlin("multiplatform") apply false
    kotlin("plugin.compose") apply false
    kotlin("plugin.serialization") apply false
    id("com.android.application") apply false
    id("org.jetbrains.compose") apply false
    alias(libs.plugins.build.config) apply false
    id("com.mikepenz.aboutlibraries.plugin") apply false
    id("com.mikepenz.aboutlibraries.plugin.android") apply false
    id("dev.detekt") apply false
}

subprojects {
    plugins.withId("dev.detekt") {
        tasks.withType<Detekt>().configureEach {
            exclude { it.file.absolutePath.contains("/build/generated/") }
            exclude { it.file.absolutePath.contains("/kotlin/androidx/") }
        }
    }
}

val androidOnly = gradle.startParameter.projectProperties.containsKey("kanjiDojoAndroidOnly")
tasks.register("verifyAll") {
    val kmpModules = if (androidOnly) listOf(":core") else listOf(":core", ":desktopApp")
    dependsOn(
        kmpModules.flatMap { m ->
            project(m).tasks.matching {
                it.name.startsWith("detekt") && it.name.endsWith("SourceSet") && !it.name.contains("Baseline")
            }
        } +
            project(":app").tasks.matching { it.name == "detektFdroidDebug" } +
            listOf(":app:compileFdroidDebugKotlin") +
            (if (androidOnly) emptyList() else listOf(":core:compileKotlinJvm", ":desktopApp:compileKotlinJvm"))
    )
}
