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

fun Project.detektSourceSetTasks() = tasks.matching {
    it.name.startsWith("detekt") && it.name.endsWith("SourceSet") && !it.name.contains("Baseline")
}

tasks.register("verifyAndroid") {
    dependsOn(
        project(":core").detektSourceSetTasks() +
            project(":app").tasks.matching { it.name == "detektFdroidDebug" } +
            listOf(":app:compileFdroidDebugKotlin")
    )
}
tasks.register("verifyDesktop") {
    dependsOn(
        project(":desktopApp").detektSourceSetTasks(),
        ":desktopApp:compileKotlinJvm"
    )
}
tasks.register("verifyAll") {
    dependsOn("verifyAndroid", "verifyDesktop")
}
