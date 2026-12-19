import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
    id("com.mikepenz.aboutlibraries.plugin")
    id("dev.detekt")
}

detekt {
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
}

dependencies {
    detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8")
}

kotlin {

    jvm()

    jvmToolchain(17)

    sourceSets {

        jvmMain {
            dependencies {
                implementation(libs.compose.components.resources)
                implementation(project(":core"))
            }
        }

    }

}

val mainClassKt = "io.github.arseniishub.kanjidojo.desktopApp.MainKt"

compose.desktop {
    application {
        mainClass = mainClassKt
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)

            packageName = "Kanji Dojo"
            packageVersion = AppVersion.desktopAppVersion
            vendor = "arseniishub"

            modules("jdk.unsupported", "java.sql", "jdk.httpserver")

            windows {
                upgradeUuid = "21080a5f-9bdb-46cc-a583-895b56bcc5b7"
                iconFile.set(File("windows_icon.ico"))
                menu = true
                shortcut = true
            }

            macOS {
                bundleID = "io.github.arseniishub.kanjidojo"
                iconFile.set(File("mac_icon.icns"))
            }

            linux {
                val linuxIcon = File("src/jvmMain/composeResources/drawable/windowIcon.png")
                iconFile.set(linuxIcon)
            }

        }
    }
}

compose.resources {
    generateResClass = always
    packageOfResClass = "io.github.arseniishub.kanjidojo.desktopApp"
}

aboutLibraries {
    collect.configPath.set(rootProject.layout.projectDirectory.dir("core/credits"))
    export.excludeFields.set(setOf("generated"))
}
