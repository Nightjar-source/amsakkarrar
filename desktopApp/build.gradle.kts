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
            packageVersion = "1.3.20"
            // وصف ASCII فقط: jpackage/WiX يفشل في توليد MSI عند نص عربي (غير لاتيني)
            description = "Amsakiah Karar 2026 - Prayer times and daily duas"
            vendor = "Karrar"
            copyright = "Copyright 2026 Karrar. All rights reserved."

            // JRE مختصر: يقلّل حجم الحزمة بشكل ملموس مع إبقاء ما تحتاجه Compose Desktop
            includeAllModules = false
            modules(
                "java.base",
                "java.desktop",
                "java.logging",
                "java.prefs",
                "java.naming",
                "java.instrument",
                "jdk.unsupported",
                "jdk.crypto.ec"
            )

            windows {
                // أيقونة رسمية للتطبيق والمثبّت واختصار سطح المكتب
                iconFile.set(project.file("icons/app.ico"))
                // معرّف ثابت: يسمح بتحديث/إلغاء تثبيت نظيف بدل تعارض النسخ
                upgradeUuid = "4C1B7E2A-9D3F-4A66-8B21-6E5A0C7D9F14"
                menuGroup = "Amsakiah Karar"
                menu = true
                shortcut = true
                dirChooser = true
                console = false
            }
        }
    }
}
