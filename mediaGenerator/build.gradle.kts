plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {

    jvm()
    jvmToolchain(17)

    sourceSets.commonMain {
        dependencies {
            implementation(compose.components.resources)
            implementation(project(":core"))
            implementation(libs.coil.network.okhttp)
            implementation(libs.coil.compose)
        }
    }

    sourceSets.jvmMain {
        dependencies {
            implementation(libs.mockk)
            implementation(libs.javacv.platform)
        }
    }

}

compose.resources {
    generateResClass = auto
    packageOfResClass = "media"
}
