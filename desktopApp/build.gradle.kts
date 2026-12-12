import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm("desktop")
    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.karrar.amsakiah.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "AmsakiahKarar"
            packageVersion = "1.3.19"
            // وصف ASCII فقط: jpackage/WiX يفشل في توليد MSI عند نص عربي (غير لاتيني)
            description = "Amsakiah Karar 2026 - Prayer times and daily duas"
            vendor = "Karrar"
        }
    }
}
