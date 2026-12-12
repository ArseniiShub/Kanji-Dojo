import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
    id("com.mikepenz.aboutlibraries.plugin")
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

val mainClassKt = "ua.syt0r.kanji.desktopApp.MainKt"

compose.desktop {
    application {
        mainClass = mainClassKt
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)

            packageName = "Kanji Dojo"
            packageVersion = AppVersion.desktopAppVersion
            vendor = "syt0r"

            modules("jdk.unsupported", "java.sql", "jdk.httpserver")

            windows {
                upgradeUuid = "12c852a8-6e21-41a7-bd47-3bec9ff5c5df"
                iconFile.set(File("windows_icon.ico"))
                menu = true
                shortcut = true
            }

            macOS {
                bundleID = "ua.syt0r.kanji-dojo"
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
    packageOfResClass = "ua.syt0r.kanji.desktopApp"
}

aboutLibraries {
    collect.configPath.set(rootProject.layout.projectDirectory.dir("core/credits"))
    export.excludeFields.set(setOf("generated"))
}
