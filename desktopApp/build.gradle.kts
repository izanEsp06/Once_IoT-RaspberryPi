import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm")
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
}

compose.desktop {
    application {
        javaHome = "C:\\Program Files\\Eclipse Adoptium\\jdk-17.0.20.101-hotspot"
        mainClass = "com.example.once_iot.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "OnceIoT"
            packageVersion = "1.0.0"
            description = "Once IoT · Plataforma Integral de Domótica, Seguridad, Telemetría y Multimedia con Raspberry Pi"
            vendor = "Talento Digital · Fundación ONCE"
            copyright = "© 2026 Once IoT"

            windows {
                iconFile.set(project.file("src/main/resources/icono.ico"))
                shortcut = true
                menuGroup = "Once IoT"
                dirChooser = true
                perUserInstall = false
            }
        }
    }
}