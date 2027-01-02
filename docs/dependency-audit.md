# تقرير فحص الاعتماديات — klibs.io MCP

- التاريخ: **2026-11-06**
- المصدر: خادم `https://api.klibs.io/mcp` (أداتا `getLatestVersion` و`searchProjects`)
- خط الأساس: Kotlin 2.4.21، Compose Multiplatform 1.12.2، AGP 9.2.1،
  Gradle 9.4.1 (مثبّت)، compileSdk 37، minSdk 24، JVM 21.
- **تحديث (2026-12-27):** ما ورد أعلاه هو خط أساس فحص 2026-11-06 التاريخي. خط الأساس
  الحالي: Kotlin **2.5.0**، Compose Multiplatform **1.13.0**، Compose BOM **2026.12.00**،
  AGP **9.2.1**، Gradle **9.4.1**، `kotlinx-datetime` **0.7.1** — راجع قسم 2026-12-27 آخر الملف.

## النتيجة

| الحزمة | قبل | أحدث مستقر | القرار |
| --- | --- | --- | --- |
| `org.jetbrains.kotlin:kotlin-gradle-plugin` | 2.4.20 | 2.4.21 | ✅ ترقية |
| `org.jetbrains.compose:compose-gradle-plugin` | 1.12.1 | 1.12.2 | ✅ ترقية |
| Android Gradle Plugin | 9.1.0 | 9.2.1* | ✅ ترقية |
| `androidx.activity:activity-compose` | 1.10.1 | 1.13.0 | ✅ ترقية |
| `androidx.lifecycle:*` | 2.8.7 | 2.11.0 | ✅ ترقية |
| `androidx.datastore:datastore-preferences` | 1.1.4 | 1.3.0 | ✅ ترقية |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.10.2 | 1.11.0 | ✅ ترقية |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.12.0 | 1.13.0 | ✅ ترقية (2026-11-17 — مستقر، ويشمل تحسينات أداء التسلسل) |
| `androidx.core:core-splashscreen` | 1.0.1 | 1.2.0 | ✅ ترقية |
| `androidx.navigation3:navigation3-*` | 1.2.0 | 1.2.1 | ✅ ترقية |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.2.0-rc01 | 1.2.0 | ✅ ترقية إلى المستقر |
| `androidx.glance:glance-*` | 1.1.0 (مثبت في الملف) | 1.2.0 | ✅ ترقية + نقلها إلى كتالوج الإصدارات |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | 2.11.0 | 2.11.0 | ✔️ محدّث |
| `org.jetbrains.compose.material3.adaptive:adaptive*` | 1.3.0 | 1.3.0 | ✔️ محدّث |
| `androidx.profileinstaller:profileinstaller` | 1.4.1 | 1.4.1 | ✔️ محدّث |
| `org.jetbrains.kotlinx:kotlinx-datetime` | 0.6.2 | لا يوجد مستقر على 0.7+ | ⏸️ مثبّت على 0.6.x (تغييرات كاسرة) |
| `com.materialkolor:material-kolor` | 2.1.1 | 5.0.1 | 🗑️ حُذفت (غير مستخدمة + قفزة كبرى) |
| `org.jetbrains.compose.material3:material3-window-size-class` | 1.7.3 | لا إصدار مستقر لخط 1.12 | 🗑️ حُذفت (غير مستخدمة) |

\* AGP 9.2.1 هو أحدث إصدار مستقر متوافق مع Gradle 9.4.1 المثبّت في المشروع.
AGP 9.3 يحتاج Gradle 9.5+، وAGP 9.4/9.5 يحتاج Gradle 9.6+.

## ملاحظات التحقق

- `searchProjects("compose multiplatform")` أكد أن مشروع JetBrains يدعم
  `COMMON` و`ANDROIDJVM` و`JVM_21` و`NATIVE_ios_arm64` و`NATIVE_ios_x64`
  و`NATIVE_ios_simulator_arm64` — أي كل أهداف هذا المشروع.
- `getLatestVersion` لا يفهرس إضافات Gradle مثل Kotlin/Compose/AGP، لذلك تم
  التحقق منها من بيانات Maven الرسمية:
  - Compose `1.12.2` (المستقر الأحدث)
  - Kotlin `2.4.21` (المستقر الأحدث)
  - AGP `9.2.1` (متوافق مع Gradle 9.4.1)
- `org.jetbrains.androidx.navigation3:navigation3-ui` مستقرّه `1.2.0`، وتم
  إخراجه من `1.2.0-rc01`.
- لا يوجد إصدار مستقر لـ `material3-window-size-class` على خط Compose 1.12،
  والمكتبة غير مستخدمة في الكود أصلًا، فحُذفت بدل ترقيتها.
- `material-kolor` غير مستوردة في أي ملف Kotlin داخل `shared/src`، فحُذفت.

## إعادة الفحص

```powershell
# عبر OpenCode
/klibs-check

# أو مباشرة من الطرفية
pwsh -File scripts/klibs-audit.ps1
```

## التحقق من البناء

> **AGP 9 + KMP:** اسم المهمة الصحيح في `:shared` هو `compileAndroidMain` — وليس
> `compileDebugKotlinAndroid` (ذلك الاسم لا يوجد في مصادر Android للمكتبة المشتركة،
> ويُظهر Gradle خطأ `Task ... not found`).

```powershell
.\gradlew.bat :shared:compileAndroidMain --stacktrace
.\gradlew.bat :androidApp:assembleDebug --stacktrace
.\gradlew.bat :androidApp:assembleRelease --stacktrace
```

## إضافات إعادة البناء (الإصدار 8)

| الاعتمادية | الإصدار | الاستخدام | الحالة |
| --- | --- | --- | --- |
| `androidx.glance:glance-appwidget` | 1.2.0 (مستقر) | 4 ويدجت Glance | ✅ يعمل على أندرويد فقط |
| `androidx.glance:glance-material3` | 1.2.0 (مستقر) | ثيم الويدجت | ✅ أندرويد فقط |
| `androidx.core:core-splashscreen` | 1.2.0 | شاشة البداية | ✅ |

> لا توجد اعتمادية جديدة في `commonMain`، لذلك دعم iOS لم يتأثر.
> `kotlinx-datetime` بقي على `0.6.2`، وGradle Wrapper بقي `9.4.1`.

## فحص 2026-11-12 / 2026-11-13 (adaptive-navigation3 + M3 Expressive)

| الاعتمادية | المستقر عند الفحص (klibs.io) | الحالة |
| --- | --- | --- |
| `org.jetbrains.compose.material3.adaptive:adaptive` (+ layout/navigation) | **1.3.0** | ✅ مستقر مثبت |
| `androidx.compose.material3.adaptive:adaptive` (Android) | **1.3.0** | ✅ مستقر مثبت |
| `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` | **1.3.0** | ✅ مستقر — **أُضيفت جديدة** للمشهد قائم/تفصيل |
| `androidx.navigation3:navigation3-runtime/ui` | **1.2.1** | ✅ مستقر مثبت |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | **1.2.0** | ✅ مستقر مثبت |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | **2.11.0** | ✅ مستقر مثبت |
| `org.jetbrains.compose.material3:material3` | **1.12.0-alpha03** (المضمَّنة مع CMP 1.12.2) | ⚠️ `MaterialExpressiveTheme`/`MotionScheme` **غير علنيتين** في هذا الخط (internal) — لا يمكن تفعيلهما؛ استخدم `MaterialTheme` مع M3 tokens إلى أن تُصدر نسخة علنية |

- `MaterialExpressiveTheme` لم تُستخدم — لا وجود علني لها في هذه النسخة، والتوثيق
  المبني لمستقر androidx (1.10.0) يصف APIs لم تُصدر بعد في خط KMP 1.12.2.
- **تحقق CI (2026-12-27):** كلا `MaterialExpressiveTheme` و`MotionScheme` يظهران public في
  bytecode JVM الخاص بأندرويد، لكن Kotlin metadata في AndroidX material3 (المحلول عبر
  BOM 2026.12.00) تعرّفهما **internal** → فشل `:shared:compileAndroidMain` برسالة
  "Cannot access ... it is internal in file"، بينما CMP 1.13.0 metadata تعرّفهما public.
  لذلك لا يمكن استدعاؤهما من `commonMain`، ويبقى `MaterialTheme` مع
  `KararTypography`/`KararShapes` ورموز `KararTokens.Motion`.

## فحص 2026-11-17 (كامل — قبل/بعد الإصلاحات)

خُصّصت دورة فحص كاملة لحزمة الاعتماديات بعد طوفان الإصلاحات (الأعمال/الإشعارات/الودجت/القراءة) — عبر أدوات klibs.io `getLatestVersion` و`searchProjects`:

| الحزمة | المستقر عند الفحص (klibs.io) | الحالة |
| --- | --- | --- |
| `androidx.lifecycle:lifecycle-viewmodel/runtime-compose/viewmodel-compose` | **2.11.0** (مثبتة) | ✔️ لا إصدار جديد إلا alpha (2.12.0-alpha05) |
| `androidx.datastore:datastore-preferences` | **1.3.0** | ✔️ مثبت |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core(-android)` | **1.11.0** | ✔️ مثبت — لا يوجد فهرسة مستقلة للعبّة الكوريوتين على الخط |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | **1.13.0** | ✅ **رُقّيت من 1.12.0** (مستقرة) |
| `org.jetbrains.kotlinx:kotlinx-datetime` | `0.8.0-0.6.x-compat` فقط | ⏸️ مثبت على 0.6.x (0.7+ كاسرة) |
| `androidx.navigation3:navigation3-runtime/ui` | **1.2.1** | ✔️ مثبت |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | **1.2.0** | ✔️ مثبت |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | **2.11.0** | ✔️ مثبت |
| `org.jetbrains.compose.material3.adaptive:adaptive(-navigation3)` | **1.3.0** | ✔️ مثبت — 1.4.0 كله alpha |
| `androidx.compose.material3.adaptive:adaptive` | **1.3.0** | ✔️ مثبت — 1.4.0-alpha فقط |
| `androidx.activity:activity-compose` / `androidx.core:core-splashscreen` / `androidx.glance:*` / `androidx.work:*` | ليست مفهرسة على klibs.io | ⏸️ مثبتة كما هي (لا مؤشر على أحدث) |

- إضافات Gradle نفسها (Kotlin/Compose Multiplatform/AGP) لا تُفهرس على klibs.io —
  أحدث خطوطها المستقرة المتوافقة مع Gradle 9.4.1: Compose `1.12.2` وKotlin `2.4.21` وAGP `9.2.1`.
- `searchProjects("compose-multiplatform")` أكد دعم مشروع JetBrains للمنصات
  COMMON/ANDROIDJVM/JVM_21/NATIVE_ios_arm64/NATIVE_ios_x64/NATIVE_ios_simulator_arm64
  وبقية المنصات — خط CMP 1.12.2 صالح لكل أهداف هذا المشروع.

## خط الأساس عند هذا الفحص

```
- Compose Multiplatform: 1.12.2 (CMP رسمي)
- Kotlin: 2.4.21
- AGP: 9.2.1 + Gradle Wrapper 9.4.1 (مثبّت)
- compileSdk/targetSdk 37, minSdk 24, JVM target 21
```

## فحص 2026-11-17 (ب) — الحالة الحية لكل الحزم الفعلية (قبل البناء)

الطلب: مطابقة كل `groupId:artifactId` مستخدم فعليًا في `gradle/libs.versions.toml` والمبنيين — عبر `getLatestVersion` من klibs.io — مع الإبلاغ فقط عن `latestStableVersion` (تجاهل alpha/beta/rc/dev).

| الحزمة | الحالي | أحدث مستقر (klibs.io) | القرار | السبب |
| --- | --- | --- | --- | --- |
| `org.jetbrains.compose.material3:material3` | — (مضمّن في CMP 1.12.2) | **1.5.12** | ✔️ لا ترقية مباشرة | مشتركة من خط Compose الرسمي؛ 1.12.2 تنقل الخط بـ`provided` (Material3 1.5.12 ضمنًا)؛ 1.13.0 كله beta |
| `org.jetbrains.compose.foundation:foundation` | — (مضمّن في CMP 1.12.2) | **1.12.2** | ✔️ جاهز | خط CMP — المصدر نفسه؛ 1.13.0-beta يتجاهل (beta) |
| `org.jetbrains.compose.runtime:runtime` | — (مضمّن في CMP 1.12.2) | **1.12.2** | ✔️ جاهز | خط CMP — المصدر نفسه؛ 1.13.0-beta يتجاهل (beta) |
| `org.jetbrains.compose.ui:ui` | — (مضمّن في CMP 1.12.2) | **1.12.2** | ✔️ جاهز | خط CMP — المصدر نفسه؛ 1.13.0-beta يتجاهل (beta) |
| `org.jetbrains.compose.material:material-icons-extended` | — (مضمّن في CMP 1.12.2) | **1.5.12** | ✔️ جاهز | ضمن plugin كما هو؛ لا ترقية مستقلة |
| `org.jetbrains.compose.components:resources` | — (مضمّن في CMP 1.12.2) | — | ⏸️ غير مفهرس | تُحمل مع Plugin — لا يُقاس على klibs.io؛ لا تقدير |
| `org.jetbrains.compose.components:ui-tooling-preview` | — (مضمّن) | — | ⏸️ غير مفهرس | مثلها |
| `androidx.lifecycle:lifecycle-viewmodel` | **2.11.0** | **2.11.0** | ✔️ لا ترقية | 2.12.0-alpha05 فقط؛ خط stdlib KMP نفس القيمة |
| `androidx.lifecycle:lifecycle-runtime-compose` | **2.11.0** | **2.11.0** | ✔️ لا ترقية | نفس الحالة |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | **2.11.0** | **2.11.0** | ✔️ لا ترقية | نفس الحالة |
| `androidx.compose.material3.adaptive:adaptive` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | 1.4.0-alpha03 فقط |
| `androidx.compose.material3.adaptive:adaptive-layout` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | نفس الحالة |
| `androidx.compose.material3.adaptive:adaptive-navigation` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | نفس الحالة |
| `org.jetbrains.compose.material3.adaptive:adaptive` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | 1.4.0-alpha01 فقط |
| `org.jetbrains.compose.material3.adaptive:adaptive-layout` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | نفس الحالة |
| `org.jetbrains.compose.material3.adaptive:adaptive-navigation` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | نفس الحالة |
| `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | نفس الحالة |
| `androidx.navigation3:navigation3-runtime` | **1.2.1** | **1.2.1** | ✔️ لا ترقية | أحدث مستقر تمامًا |
| `androidx.navigation3:navigation3-ui` | **1.2.1** | **1.2.1** | ✔️ لا ترقية | أحدث مستقر تمامًا |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | **1.2.0** | **1.2.0** | ✔️ لا ترقية | أحدث مستقر تمامًا |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | **2.11.0** | **2.11.0** | ✔️ لا ترقية | أحدث مستقر تمامًا |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | **1.11.0** | **1.11.0** | ✔️ لا ترقية | أحدث مستقر؛ إصدار Android-موجودة متداخل |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` | **1.11.0** | — | ⏸️ غير مفهرس | تُحيل على core — لا خطر |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | **1.13.0** | **1.13.0** | ✔️ رُقّيت 1.12 → 1.13 سابقاً | أحدث مستقر تمامًا |
| `org.jetbrains.kotlinx:kotlinx-datetime` | **0.6.2** | — | ⏸️ مثبت على 0.6.x | لا يوجد مستقر على 0.7+؛ أحدث مرشح `0.8.0-0.6.x-compat` غير مستقر بالتوزيع — تغييرات كاسرة واضحة |
| `androidx.activity:activity-compose` | **1.13.0** | — | ⏸️ غير مفهرس | الأحدث الذي نعرفه؛ فحص سابق أكد |
| `androidx.datastore:datastore-preferences` | **1.3.0** | **1.3.0** | ✔️ لا ترقية | أحدث مستقر تمامًا |
| `androidx.core:core-splashscreen` | **1.2.0** | — | ⏸️ غير مفهرس | نفسها (1.2.0 rebuild لنا) |
| `androidx.glance:glance-appwidget` | **1.2.0** | — | ⏸️ غير مفهرس | أعضاء klibs لا تفهرسها |
| `androidx.glance:glance-material3` | **1.2.0** | — | ⏸️ غير مفهرس | مثلها |
| `androidx.work:work-runtime-ktx` | **2.12.0** | — | ⏸️ غير مفهرس | مثلها |
| `androidx.profileinstaller:profileinstaller` | **1.4.1** | — | ⏸️ غير مفهرس | مثلها |
| `com.android.application` (plugin) | **9.2.1** | — | ✔️ ثابت | AGP 9.2 هو أحدث متوافق مع Gradle 9.4.1 |
| `org.jetbrains.kotlin.multiplatform` (plugin) | **2.4.21** | — | ✔️ ثابت | أحدث خط مستقر للمشروع |
| `org.jetbrains.compose` (plugin) | **1.12.2** | — | ✔️ ثابت | يجلب Compose مستقر 1.12.2 موجة CMP الحالية |
| `org.jetbrains.kotlin.plugin.compose` (plugin) | **2.4.21** | — | ✔️ ثابت | تتبع خط Kotlin |

**القرار العام**: لا ترقية مطلوبة الآن — كل حزمة على أحدث مستقر متوافق؛ وأي محاولة لـ `1.12/1.13` الخطوط تعني عبطًا مع β أو قرار KMP مثل MaterialExpressiveTheme غير علني في هذا الخط.

## ترقية 2026-12-11 — Compose Multiplatform 1.13.0 مستقر

| الاعتمادية | قبل | بعد | الدليل |
| --- | --- | --- | --- |
| `org.jetbrains.compose` (plugin/CMP) | `1.13.0-rc01` | **`1.13.0`** | مستقر 1 ديسمبر 2026 |
| `androidx.compose:compose-bom` | إحداثية حرفية في `androidApp/build.gradle.kts` | **في الكتالوج** (`libs.androidx.compose.bom`) | التزام قاعدة `libs.*` |

### ما كان المحلول فعلًا على أندرويد قبل الترقية
البوم `2026.11.01` كان يرفع أغلفة CMP تلقائيًا إلى:
`foundation/ui/runtime/animation = 1.13.0` و`material3 = 1.5.0` (كلها مستقرة).
أي أن هدف أندرويد لم يكن على rc01 أصلًا؛ الترقية وحّدت خط CMP مع ما يعمل عليه أندرويد.

### حقائق متحقَّقة من الـartifacts (لا من الوثائق فقط)
- `FlexBox` و`Grid`: مستقران، **بلا** opt-in (فحص `javap -v`).
- `PolygonShape` / `MorphPolygonShape`: موجودان في AAR الأندرويدي `foundation 1.13.0`.
- `MotionScheme.expressive()` / `standard()` و`MaterialTheme(ColorScheme, MotionScheme, …)`:
  موجودة في CMP `1.13.0` (desktop/common metadata)، لكن Kotlin metadata لـAndroidX
  `material3` عبر BOM 2026.12.00 تعرّف `MotionScheme` و`expressive()` **internal**
  (فشل CI الفعلي 2026-12-27) → لا تُستدعى من `commonMain`.
- `MaterialExpressiveTheme`: موجود في CMP `1.13.0` وفي bytecode AndroidX `1.5.0`، لكنه
  **internal** في Kotlin metadata لجانب أندرويد → استدعاؤه من `commonMain` يكسر هدف
  أندرويد (أثبته فشل `:shared:compileAndroidMain` في CI 2026-12-27). ممنوع، والبديل
  المستقر `MaterialTheme` + `KararTokens.Motion`.
- `MaterialTheme(value,onValueChange)` مهمل؛ المسار `TextFieldState`.

### بوابة التحقق
```powershell
.\gradlew.bat :shared:compileAndroidMain --console=plain
.\gradlew.bat :androidApp:assembleDebug --stacktrace
```

**نتيجة 2026-12-11:** `:shared:compileAndroidMain` ✅ `BUILD SUCCESSFUL` في 28m 22s
(13 مهمة). لا أخطاء؛ التحذيرات: إهمال `BasicTextField(value,onValueChange)` في
`shared/.../ui/navigation/AppShell.kt:1016` (المسار البديل `TextFieldState`)،
وتحذيرات `expect/actual` القائمة مسبقًا.

`:androidApp:compileDebugKotlin` ✅، لكن `:androidApp:assembleDebug` **لا يكتمل على
هذا الجهاز** (3.9GB RAM، نواتان): يتوقف عند `mergeExtDexDebug` أكثر من ساعة بلا خطأ
(مخرجاته بقيت من 2026-12-02). السبب عتاد/ضغط ذاكرة، لا توافقية الكود. يُعاد على جهاز
أقوى أو بعد خفض `-Xmx` وإغلاق التطبيقات الثقيلة.

**نفس البناء ناجح على GitHub Actions** (تشغيل `48848795438`، `ubuntu-latest`،
فرع `verify/cmp-1.13.0`، sha `307968b`, conclusion=`success`): `compileAndroidMain`
+ `assembleDebug`. التحقق المؤقت على GitHub أُزيل بعد النجاح.

## سجل المراجع

- التشغيل: `tools.klibs.getLatestVersion` ×٢٤ حزمة (٢٠-١١-٢٠٢٦)
- `tools.klibs.searchProjects("compose-multiplatform")` — دعم المنصات مؤكد
- المرجع: `docs/klibs-mcp.md` — توثيق الخادم ومسارات الأدوات (الاسكن القياسي عبر `/klibs-check` أو `pwsh -File scripts/klibs-audit.ps1`)

## فحص ديسمبر 2026 (2026-12-12) — قبل إصدار 1.3.20

| الحزمة | في المشروع | أحدث مستقر | القرار |
| --- | --- | --- | --- |
| Kotlin | 2.4.21 | **2.5.0** | ⏸️ ترقية كبيرة (مترجم + serialization) → فرع مستقل + بناء CI كامل |
| Compose Multiplatform | 1.13.0 | 1.13.0 | ✔️ محدّث |
| AGP | 9.2.1 | **9.5.3** | ⏸️ يحتاج Gradle 9.6+ والـwrapper مثبّت 9.4.1 بقرار المالك |
| `androidx.compose:compose-bom` | 2026.11.01 | **2026.12.00** | 🟡 ترقية شهرية — تُختبر في فرع قبل الدمج |
| `androidx.lifecycle:*` | 2.11.0 | **2.11.1** | 🟢 ترقية نقطية آمنة |
| `androidx.navigation3:navigation3-runtime` | 1.2.1 | **1.2.2** | 🟢 ترقية نقطية آمنة |
| `androidx.activity:activity-compose` | 1.13.0 | 1.13.0 | ✔️ محدّث |
| `androidx.glance:*` | 1.2.0 | 1.2.0 | ✔️ محدّث |
| `androidx.work:*` | 2.12.0 | 2.12.0 | ✔️ محدّث |
| `androidx.core:core-splashscreen` | 1.2.0 | 1.2.0 | ✔️ محدّث |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.2.0 | 1.2.0 | ✔️ محدّث |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | 2.11.0 | 2.11.0 | ✔️ محدّث |
| `org.jetbrains.compose.material3.adaptive:adaptive*` | 1.3.0 | 1.3.0 | ✔️ محدّث |
| `org.jetbrains.kotlinx:kotlinx-datetime` | 0.6.2 | 0.7+/0.8 خط كاسر | ⏸️ مثبّت 0.6.x |

**قاعدة القرار:** لا تُرقّى Kotlin/AGP داخل إصدار إصلاحي (1.3.20)؛ تُنقل إلى PR مستقل
مع تشغيل `workflow_dispatch` للتأكد من بناء المنصات الثلاث قبل الدمج.

## مواءمة 2026-12-15 — إصلاح تعارض مسار التجميع/الربط (سبب الشاشة البيضاء)

**التشخيص (مُثبَت بدليل لا بتخمين):**

1. `dependencyInsight --configuration wasmJsCompileClasspath` → `kotlinx-datetime` يُحلّ إلى **0.6.2**.
2. `material3-wasm-js-1.13.0.module` (و`material3-desktop` و`material3-iosarm64` و`material3-1.13.0`)
   يعلن جميعها `"requires": "0.7.1"` على **مسار التشغيل** → Gradle يرفع النسخة إلى **0.7.1** هناك.
3. الأخطاء المضمّنة في الـwasm المنشور (`092cb18cd6b72a4863bd.wasm`) — أربعة فقط، كلها datetime:
   `kotlinx.datetime/Instant` و`kotlinx.datetime/Clock.System` و`toInstant(...)` و`tick(...)`
   «unlinked / no function found». في 0.7.1 صارت `Instant`/`Clock` أسماء مُعاد توجيهها لا أصنافًا.

أي: **التجميع بـ0.6.2 والربط بـ0.7.1** على نفس الهدف → `IrLinkageError` عند تركيب الواجهة →
الشاشة البيضاء. سببه ترقية CMP إلى 1.13.0 التي أضافت شرط 0.7.1 على مسار التشغيل وحده.

**الفحص الإضافي:** مسح **كل** مكتبات wasm في كاش Gradle (‏115 klib) — لا مكتبة أيّة أخرى
تستخدم رموز `kotlinx.datetime` (عدا نسختي المكتبة نفسيهما)، فتوحيد النسخة لا يكسر أحدًا.

**التطبيق (كله أحدث مستقر في 2026-12-15):**

| الحزمة | قبل | بعد | المصدر |
| --- | --- | --- | --- |
| `org.jetbrains.kotlinx:kotlinx-datetime` | 0.6.2 | **0.7.1** | النسخة التي تعلنها material3 على كل الأهداف — توحيد التجميع/الربط |
| `androidx.compose:compose-bom` | 2026.11.01 | **2026.12.00` | `maven-metadata.xml` الرسمي (compose 1.13.1 / material3 1.5.0) |
| `androidx.lifecycle:*` | 2.11.0 | **2.11.1** | klibs.io `latestStableVersion` |
| `androidx.navigation3:navigation3-*` | 1.2.1 | **1.2.2** | klibs.io `latestStableVersion` |

كل الحزم الأخرى مطابقة أصلًا لأحدث مستقر (CMP 1.13.0، coroutines 1.11.0، serialization 1.13.0،
datastore 1.3.0، activity-compose 1.13.0، glance 1.2.0، work 2.12.0، splashscreen 1.2.0،
adaptive 1.3.0، navigation3-mp 1.2.0، lifecycle-mp 2.11.0).

**ملاحظة klibs.io:** `getLatestVersion` تُرجع `latestStableVersion = null` لـ`kotlinx-datetime`
(أحدث ما يفهرسه `0.8.0-0.6.x-compat` غير المستقر)، لذا اعتُمد 0.7.1 لأنها النسخة Stable التي
تطلبها material3 فعليًا على Maven — والتوافق مع CMP أولوية أعلى من المطاردة العمياء للإصدار.

**اختبار قبل/بعد:** قبل — `canvas:0` + `IrLinkageError` في كلا تجربتي CDP على الموقع المنشور.
بعد — يُبنى `webApp` ويُنشر، ثم يُفحص: `reportReady()` يصل، `canvas > 0`، وغياب نص الخطأ
`unlinked class symbol 'kotlinx.datetime/Instant'` من الـwasm.

## إضافة 2026-12-17 — AppFunctions للمساعدات الصوتية ووكلاء AI

| الحزمة | الإصدار | المصدر | القرار |
| --- | --- | --- | --- |
| `androidx.appfunctions:appfunctions` | **1.0.0** | maven.google.com + توثيق Android الرسمي (`developer.android.com/ai/appfunctions`) | ✅ إضافة (مستقر، يتطلب compileSdk 37 وAGP 9.1+) |
| `androidx.appfunctions:appfunctions-compiler` | **1.0.0** | maven.google.com | ✅ إضافة KSP لتوليد الخدمة والـXML والـIds |
| `com.google.devtools.ksp` (plugin) | **2.3.16** | GitHub releases `google/ksp` (مستقر، آخر 2.3.x) | ✅ إضافة (نفس سلسلة 2.3.13 التي يستخدمها نموذج Android الرسمي مع Kotlin 2.4.21) |

- KSP 2.x مستقل عن إصدار مترجم Kotlin؛ نموذج `android/appfunctions` الرسمي يبني بـKotlin 2.4.21 مع KSP 2.3.13، لذا 2.3.16 متوافق.
- في 1.0.0-rc01 حُذف خيار KSP `appfunctions:aggregateAppFunctions` (لم يُضف)، وأُبقي `appfn:instructions` في `res/xml/app_metadata.xml` كما نصّ توثيق 1.0.0-beta01+.
- يتطلب Android 16+ (API 36) وقت التشغيل؛ الخدمة موسومة `@RequiresApi(36)` و`tools:targetApi="36"` في المانيفست.
- **اختبار قبل/بعد:** قبل — لا توجد خدمة AppFunctions ولا رموز `androidx.appfunctions` في التطبيق. بعد — بناء `androidApp` عبر CI يولّد `PrayerAppFunctionService` و`prayer_app_function_service.xml`، ويُتحقق محليًا على جهاز Android 16 بـ`adb shell cmd app_function list-app-functions --package com.Nightjar.amsakkarrar`.

## إضافة 2026-12-19 — ترقية ديسمبر 2026 (المرحلة 1: الحزم والمهارات)

| الحزمة | قبل | بعد | المصدر / القرار |
| --- | --- | --- | --- |
| Kotlin (المترجم + Compose Compiler + Serialization plugin) | 2.4.21 | **2.5.0** | maven-metadata.xml الرسمي لـkotlin-gradle-plugin — أحدث إصدار مستقر (ديسمبر 2026) |
| ndroidx.activity:activity-compose | 1.13.0 | **1.13.1** | dl.google.com maven-metadata.xml — أحدث مستقر |
| ndroidx.profileinstaller:profileinstaller | 1.4.1 (رقم حرفي) | **1.4.1** عبر 
ersion.ref = "profileinstaller" | توحيد مصدر الإصدارات في libs.versions.toml |
| AGP | 9.2.1 | **9.2.1** (مُبقى) | أحدث مستقر 9.5.3 يشترط Gradle 9.6.0 وفق توثيق Android الرسمي؛ غلاف المشروع 9.4.1 مثبّت بقرار المالك ولا يُغيَّر |
| Compose Multiplatform | 1.13.0 | **1.13.0** | أحدث مستقر (1.14.0-alpha01 فقط أحدث منه) |
| Compose BOM | 2026.12.00 | **2026.12.00** | أحدث مستقر |
| lifecycle 2.11.1 · navigation3 1.2.2 · multiplatform-nav3 1.2.0 · multiplatform-lifecycle 2.11.0 · adaptive 1.3.0 · glance 1.2.0 · work 2.12.0 · coroutines 1.11.0 · serialization 1.13.0 · datastore 1.3.0 · splashscreen 1.2.0 · appfunctions 1.0.0 · ksp 2.3.16 | — | مطابقة لأحدث مستقر | تحقق maven-metadata.xml (ديسمبر 2026) |
| kotlinx-datetime | 0.7.1 | **0.7.1** (مُبقى) | متوافقة مع material3 1.13.0 على كل الأهداف (راجع بند توحيد التجميع/الربط 0.7.1) |

**المهارات:** تم التحقق من وجود 55 مهارة مثبتة في `.agents/skills` (مهارات Android الرسمية + kotlin-agent-skills + chrisbanes + performance-compose-skills + material-design-3-ui + emilkowalski + liquid-glass) و5 في `.opencode/skills` (ai-masterclass، cartoon-infographic-master، klibs-multiplatform، motion-kit، youtube-documentary-master). حُذف مجلد `.junie/skills` الشارد (أثر سابق لأداة التثبيت).

## تحديث 2026-12-19 — v1.3.30 (iOS CI + Hero + Page Curl)
- لم تُضف أي اعتمادية جديدة؛ الإصدارات كما هي (Kotlin 2.5.0، Compose Multiplatform 1.13.0، AGP 9.2.1، Gradle 9.4.1، Nav3 1.2.0).
- iOS أول تجميع فعلي على `macos-latest`: توافق Kotlin/Native 2.5.0 تطلّب `@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)` + `import platform.Foundation.create` في `AudioPlayer.ios.kt` و`import platform.Foundation.currentLocale` في `PlatformUiHelpers.ios.kt`.
- Page Curl شبكي يستخدم `android.graphics.RuntimeShader`/`RenderEffect` (API 33+) من SDK النظام بلا مكتبات إضافية، مع fallback على `graphicsLayer` لكل المنصات/الإصدارات.
- رفع الإصدار إلى `1.3.30` (Android versionCode 10835، Desktop 1.3.30، Web 1.3.30 + sw v12).


## فحص 2026-12-22 — v1.3.31 (لا ترقيات إلزامية + تنظيف الكتالوج)

- المصدر: klibs.io (`getLatestVersion`/`searchProjects`) + `maven-metadata.xml` الرسمي لكل المستودعات، عبر وكيل تدقيق الاعتماديات.
- خط الأساس: Kotlin **2.5.0**، Compose Multiplatform **1.13.0**، AGP **9.2.1**، Gradle Wrapper **9.4.1** (مثبّت — لم يُغيَّر)، Compose BOM **2026.12.00**، compileSdk/targetSdk 37، minSdk 24، JVM 21.
- **النتيجة:** لا توجد ترقية إلزامية؛ كل الاعتماديات الحالية على أحدث إصدار مستقر متوافق:

| الحزمة | في المشروع | أحدث مستقر عند الفحص | القرار |
| --- | --- | --- | --- |
| Kotlin / Compose Compiler / Serialization plugin | 2.5.0 | 2.5.0 | ✔️ مثبّت |
| `org.jetbrains.compose` (CMP) | 1.13.0 | 1.13.0 | ✔️ مثبّت (الأعلى alpha) |
| Android Gradle Plugin | 9.2.1 | 9.2.1* | ✔️ مثبّت (الأعلى يشترط Gradle 9.6+) |
| `androidx.compose:compose-bom` | 2026.12.00 | 2026.12.00 | ✔️ مثبّت |
| `androidx.activity:activity-compose` | 1.13.1 | 1.13.1 | ✔️ مثبّت |
| `androidx.lifecycle:*` | 2.11.1 | 2.11.1 | ✔️ مثبّت |
| `androidx.navigation3:navigation3-*` | 1.2.2 | 1.2.2 | ✔️ مثبّت |
| `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.2.0 | 1.2.0 | ✔️ مثبّت |
| `androidx.glance:*` | 1.2.0 | 1.2.0 | ✔️ مثبّت |
| `androidx.work:work-runtime-ktx` | 2.12.0 | 2.12.0 | ✔️ مثبّت |
| `androidx.appfunctions:*` / KSP | 1.0.0 / 2.3.16 | 1.0.0 / 2.3.16 | ✔️ مثبّت |
| `org.jetbrains.compose.material3.adaptive:adaptive*` | 1.3.0 | 1.3.0 | ✔️ مثبّت |
| `androidx.compose.material3.adaptive:adaptive*` | 1.3.0 | 1.3.0 | ✔️ مثبّت |
| `org.jetbrains.kotlinx:kotlinx-coroutines*` | 1.11.0 | 1.11.0 | ✔️ مثبّت |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.13.0 | 1.13.0 | ✔️ مثبّت |
| `org.jetbrains.kotlinx:kotlinx-datetime` | 0.7.1 | 0.7.1 (يلزمها material3 على كل الأهداف) | ✔️ مثبّت — لا يُخفَّض لتفادي `IrLinkageError` |
| `androidx.datastore:datastore-preferences` | 1.3.0 | 1.3.0 | ✔️ مثبّت |
| `androidx.core:core-splashscreen` | 1.2.0 | 1.2.0 | ✔️ مثبّت |

\* AGP 9.2.1 هو أحدث إصدار مستقر متوافق مع Gradle Wrapper 9.4.1 المثبّت بقرار المالك.

### تنظيف مطبَّق (بلا تغيير إصدارات)

- حُذفت `androidx.profileinstaller:profileinstaller` (الإصدار والمكتبة) لأنها غير مستخدمة في أي وحدة بناء.
- حُذفت `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` من الكتالوج ومن `shared/build.gradle.kts` (لا توجد أي استيرادات لها في الكود) وحُذف إصدار `multiplatform-lifecycle` الذي لم يعد مستخدمًا.
- نُقلت الإحداثيات الحرفية `androidx.compose.material3:material3` و`androidx.compose.foundation:foundation` من `androidApp/build.gradle.kts` إلى الكتالوج (`libs.androidx.compose.material3` و`libs.androidx.compose.foundation`) بلا إصدار مستقل لأن BOM 2026.12.00 يديرها.
- لم تُضف أي اعتمادية جديدة في `commonMain` وبقيت أهداف Android/iOS/Desktop/Web كما هي.

---

## فحص 2026-12-27 — الاعتماديات + مهارات Compose الرسمية + Nav3 + التحقق من M3 Expressive

**بطاقة المهمة:** الهدف: مطابقة الاعتماديات بأحدث إصدار مستقر عبر klibs.io MCP وتركيب مهارات Compose/KMP الرسمية وتطبيق معايير Nav3 الرسمية والتحقق من إتاحة M3 Expressive الرسمي. السبب: تكرار معالج الرجوع في `AppShell` مع NavDisplay، ونقص `"oauth": false` في إعداد MCP، وادّعاءات متضاربة حول `MaterialExpressiveTheme` في AndroidX. اختبار قبل/بعد: قبل — معالج رجوع مزدوج + debounce 350ms؛ بعد — NavDisplay يتولى الرجوع وحده و`MaterialTheme` مستقر بعد إثبات أن `MaterialExpressiveTheme`/`MotionScheme` internal في AndroidX عبر CI.

### 1) الاعتماديات (klibs.io MCP + Maven metadata)
- خط الأساس الحالي: Kotlin **2.5.0**، CMP **1.13.0**، Compose BOM **2026.12.00**، AGP **9.2.1**، Gradle Wrapper **9.4.1** (مثبّت)، `kotlinx-datetime` **0.7.1**، `compileSdk`/`targetSdk` 37، `minSdk` 24، JVM 21.
- **النتيجة: لا ترقيات مطلوبة** — كل إصدار في `gradle/libs.versions.toml` يطابق أحدث إصدار مستقر متوافق: Kotlin 2.5.0، CMP 1.13.0، BOM 2026.12.00، `activity-compose` 1.13.1، lifecycle 2.11.1، `navigation3` 1.2.2، `multiplatform-nav3` 1.2.0، adaptive/material3 1.3.0/1.5.0، glance 1.2.0، work 2.12.0، appfunctions 1.0.0، KSP 2.3.16، `core-splashscreen` 1.2.0، datastore 1.3.0، coroutines 1.11.0، serialization 1.13.0.
- ما لا يفهرسه klibs.io (Gradle plugins، `compose-bom`، AGP، KSP، artifacts خاصة بأندرويد) تم التحقق منه عبر `maven-metadata.xml`/صفحات Maven الرسمية. `kotlinx-datetime` يعيد klibs `latestStableVersion: null` → يُبقى 0.7.1 لأن material3 1.13.0 يطلبها على كل الأهداف.

### 2) خادم klibs.io MCP
- أُضيف `"oauth": false` تحت `mcp.klibs` في `opencode.jsonc` مطابقةً لـREADME الرسمي (لا مصادقة). بقية الإعدادات (`.vscode/mcp.json`، `.cursor/mcp.json`، `.junie/mcp/mcp.json`) مطابقة للعنوان الرسمي `https://api.klibs.io/mcp`.
- حُدِّثت خطوط الأساس القديمة (`2.4.21`/`1.12.2`/`datetime 0.6.x`/`mcp.servers.klibs`) في `AGENTS.md`، `.opencode/skills/klibs-multiplatform/SKILL.md`، `.opencode/agents/dependency-auditor.md`، `.opencode/commands/klibs-check.md`، `docs/klibs-mcp.md`، `docs/MASTER-PLAN-amsak3d.md` (D3/D6)، `docs/widgets-android-7-to-18.md`، و`docs/design-compliance-2026.md`/`docs/PLAN-FULL-REBUILD-2026-11.md` (ملاحظتا سجل تاريخي).
- تشغيل `scripts/klibs-audit.ps1` عبر `powershell -File` (لا `pwsh` على هذا المضيف) أكد الإصدارات المستقرة نفسها، وأن klibs يعيد `latestStableVersion: null` لـ`kotlinx-datetime` (بينما Maven Central يسرد 0.9.1) → أُبقي 0.7.1 لمواءمة material3 1.13.0.

### 3) مهارات Compose/KMP الرسمية
- ثُبّتت عبر `npx --yes skills@latest add <repo> -s '*' -a opencode` في `.agents/skills` (مجلد متجاهَل في git): `chrisbanes/skills` (22 مهارة، منها `compose-navigation-nav3`، `m3-expressive`، `compose-performance`، `kotlin-tooling-agp9-migration`)، `santimattius/performance-compose-skills` (10)، `kotlin/kotlin-agent-skills` (11).
- التحقق: المهارات ظاهرة في قائمة الـharness (ومنها `m3-expressive` و`compose-navigation-nav3` و`compose-performance`).

### 4) Nav3 الرسمي — `AppShell.kt`
- أُزيل `PlatformBackHandler(enabled = duaDetailOpen || backStack.size > 1) { back() }` المكرر و`lastBackMark` ومهلة 350ms في `back()`؛ `NavDisplay` يثبّت `NavigationBackHandler` الرسمي (بما فيه الرجوع التنبؤي) ويستدعي `onBack = ::back` فقط عند إمكان الرجوع.
- بقي `back()` لتفاصيل الدعاء (`duaBackSignal++` — تديرها `DuasScreen` بمعالجها الداخلي `PlatformBackHandler(enabled = selected != null)`) وللـpop من `backStack`، وبقيت `onBack = ::back` للشريط العلوي و`UnifiedTopBar`. لم تُغيَّر الروابط العميقة ولا Hero ولا list-detail ولا الانتقالات، ولم يُحوَّل `AppShell` إلى `HorizontalPager` (قرار مثبّت لتفادي كسر التنقل).

### 5) M3 Expressive — `KararTheme.kt` (محاولة ثم تراجع موثَّق)
- المحاولة: `MaterialExpressiveTheme(colorScheme, motionScheme = remember { MotionScheme.expressive() }, typography = KararTypography, shapes = KararShapes, content = content)` بعد أن أظهر `javap` وmetadata الخاص بـCMP 1.13.0 أنها علنية.
- **CI run `52040317604` فشل في `:shared:compileAndroidMain`:** `KararTheme.kt:8/9/214/215` — `Cannot access 'fun MaterialExpressiveTheme(...)': it is internal in file` و`Cannot access 'interface MotionScheme': it is internal in file` و`Cannot access 'fun expressive()': it is internal in 'MotionScheme.Companion'`.
- **السبب:** bytecode JVM لـAndroidX material3 يعرض الدوال public، لكن Kotlin metadata (التي يقرأها مترجم Kotlin على هدف أندرويد) تعرّف `MaterialExpressiveTheme` و`MotionScheme` و`expressive()` **internal**. `commonMain` يُترجم لكل الأهداف، ففشل أندرويد يمنع الاستخدام.
- **التراجع:** عاد `KararTheme` إلى `MaterialTheme(colorScheme = animatedScheme, typography = KararTypography, shapes = KararShapes, content = content)` مع تعليق يوثّق السبب؛ استمرار استخدام رموز `KararTokens.Motion` المخصّصة (M3 Expressive tokens) دون تغيير. حُدِّثت التعليقات والبند التاريخي في هذا الملف بهذه الحقيقة.

### 6) التحقق وإصدار v1.3.35
- رُفع الإصدار إلى **1.3.35** (AppVersion، Android `versionCode 10838`، Desktop، Web مع `sw.js` v16 و`index.html` `sw.js?v=16`) لتفادي بقاء كاش PWA على v15 مع تغيّر الكود.
- المحاولة الأولى CI run `52040317604` على `25a1dbb`: فشل `Build & Release Signed APK` عند `:shared:compileAndroidMain` بسبب `MaterialExpressiveTheme`/`MotionScheme` (أعلاه). بعد الإصلاح `df3f750`: CI `52040872811` نجح بالكامل (Android + iOS + Windows + Web PWA)، ووسم `v1.3.35` (CI `52042705697`) نجح بالكامل ونشر GitHub Release بـ6 أصول، والموقع الحي على `v1.3.35`/`amsakiah-karar-v16`.
- لا جهاز/محاكي متاح للتحقق البصري، والبناء المحلي غير موثوق على هذا الجهاز (ذاكرة منخفضة؛ انتهت مهلة `:shared:compileAndroidMain` عند 600ث أثناء التجميع دون خطأ) → التحقق عبر GitHub Actions CI.

### 7) قرارات معلنة
- `profileinstaller`/`lifecycle-viewmodel-navigation3` غير مستخدمتين (أُزيلتا سابقًا في v1.3.31) — لا تغيير.
- `MaterialExpressiveTheme`/`MotionScheme` **لا تُستخدم** من `commonMain` لأن AndroidX material3 يعرّفهما internal في Kotlin metadata (CI 2026-12-27)؛ يبقى `MaterialTheme` + `KararTokens.Motion` هو المسار الرسمي المستقر على Android وCMP معًا.

---

## فحص 2026-12-29 — v1.3.36 (وقت المدينة + انتقالات + واجهات M3 Expressive)

- **الاعتماديات:** لا إضافات ولا ترقيات جديدة؛ فحص klibs.io السابق (28 حزمة، 2026-12-27) ساري والمستقرات مثبتة في `gradle/libs.versions.toml`. `kotlinx-datetime` يبقى **0.7.1** (مواءمة material3 1.13.0؛ klibs يعيد `latestStableVersion: null`)، وGradle Wrapper يبقى **9.4.1**.
- **إصلاح الوقت على Web بلا مكتبة جديدة:** بدل إضافة طبقة قاعدة IANA للويب، أُضيف جسر صغير عبر `Intl.DateTimeFormat` في `wasmJsMain/core/time/CityTime.wasmJs.kt` + `FixedOffsetTimeZone` (API مستقر في kotlinx-datetime 0.7.1). لا اعتمادية جديدة على `commonMain`.
- **تطبيق القرار السابق:** بقي `MaterialTheme` + `KararTokens.Motion` (لم تُستخدم `MaterialExpressiveTheme`/`MotionScheme` internal)؛ التغييرات البصرية (رأس التقويم، قوس الشمس/القمر، خروج الأوراق، Fade Through) مبنية على واجهات Compose foundation/animation/material3 المستقرة.
- **الإصدار:** رُفع إلى **1.3.36** (AppVersion، Android `versionCode 10839`، Desktop، Web مع `sw.js` v17 و`index.html` `sw.js?v=17`)؛ النتائج التفصيلية وCI في `docs/NEXT-SESSION.md`.

---

## فحص 2026-12-30 — v1.3.37 (تحقق بصري حي + تباين القوس في الوضع الفاتح)

- **الاعتماديات:** لا إضافات ولا ترقيات جديدة؛ لم تتغير `gradle/libs.versions.toml` ولا Gradle Wrapper. `kotlinx-datetime` يبقى **0.7.1** وGradle Wrapper **9.4.1**.
- **تغييرات الكود:**
  - `PrayerHorizonArc.kt` — ألوان القوس غير النشط والنقاط ونصوص/أيقونات الشروق والغروب والقمر تُقرأ من `LocalKararPalette` في الوضع الفاتح (تباين واضح على الأسطح الكريمية) مع الإبقاء على قيم الوضع الداكن.
  - حركة M3 Expressive: `KararTokens.Motion.ExpressiveEntrance` + `Modifier.staggeredPopIn` (ظهور عنقودي 320ms/35ms) في `Motion.kt`، دخول نابض حقيقي لـ`SpringSheet`/`SpringDialog` بجسم معتم، تمدد سائل لمؤشر `LiquidNavBar` أثناء السحب، ظهور عنقودي في التقويم وورقة المدن.
  - التقويم: رمز `onTeal` في `KararPalette` و`KararColors.OnTeal` لتباين حبوب «هجري/ميلادي» في الوضعين، وزر «اليوم» الجديد (`TodayPill`) بسطح مرتفع ونص موسّط وهدف لمس 36dp.
  - الودجت: استباق انتهاء العدّاد (`PRE_SWITCH_LEAD_MS = 2000L` + `PrayerSnapshotLoader.LEAD_CUTOFF_MS = 2400L`) — يعرف الودجت/الإشعار الصلاة التالية قبيل الصفر ويبدّل العدّاد بسلاسة بلا ومضة `00:00` أو سالب، مع بقاء شبكة WorkManager.
- **التحقق البصري الحي:** على محاكي Tinydroid (Android 11/API 30 arm64) ثُبّت APK v1.3.36 وشُغّل التطبيق الصحيح وتأكد أن الوقت الحالي يعرض توقيت المدينة المختارة (لندن 7:27 ص مقابل ساعة الجهاز 10:27 +03)، وأن ورقة المدن تُغلق بلا شبح، وأن رأسي التقويم وقوس الشمس/القمر وتباين القمر تظهر كما صُممت (شروق/غروب القمر يُعرض `--:--` حين لا تحدث الظاهرة في اليوم المحلي).
- **الإصدار والتحقق:** رُفع إلى **1.3.37** (AppVersion، Android `versionCode 10840`، Desktop، Web مع `sw.js` v18 و`index.html` `sw.js?v=18`). تجميع محلي ناجح (`:shared:compileAndroidMain` و`:androidApp:compileDebugKotlin`). CI الوسم `53153902969` على `66c04d5`: **نجح بالكامل** ونُشر Release بـ6 أصول والموقع الحي يعرض 1.3.37/cache v18 — التفاصيل في `docs/NEXT-SESSION.md`.

---

## فحص 2027-01-02 — v1.3.38 (دمج PR #3 + إصلاحات الانتقالات/القمر/الصلوات/الطقس/التقويم)

- **الاعتماديات:** لا إضافات ولا ترقيات جديدة من جهتنا؛ PR #3 رفع Gradle Wrapper إلى 9.9.4 وأُلغي ذلك وأُعيد إلى **9.4.1** المثبّت في المشروع. `kotlinx-datetime` يبقى **0.7.1** و`gradle/libs.versions.toml` لم تتغير.
- **تغييرات الكود:** `AppShell.kt` (انتقال بلا تراكب: خروج فوري 0ms ودخول متلاشٍ/منزلق 200ms)، `SkyArc.kt` (قمر داخل القبة + خط أفق)، `PrayerHorizonArc.kt` (دمج نقاط PR الزمنية + خط الأفق والتسميات وإزاحة القمر)، `TodayScreen.kt` (إعادة القوس للرئيسية مع `moonRiseSet` الحقيقي + وسم «غداً» + توسيط شريط البطاقات والعدّاد + تكبير أيقونة الطقس)، `WeatherGlyphIcon.kt` (أيقونات أعرض)، `CalendarScreen.kt` (فصل الحبوب + مورف ضغط M3 Expressive + زر اليوم الذهبي)، و`ArcCalendarScreen.kt` (من PR: تمرير تلقائي لبطاقة اليوم و`tomorrowTimes`).
- **التحقق:** تجميع محلي ناجح (`:shared:compileAndroidMain` و`:androidApp:compileDebugKotlin`) بعد الدمج على `c670131`، وCI الوسم `53246857758` على `9906d58` **نجح بالكامل** ونُشر Release v1.3.38 بـ6 أصول والموقع الحي يعرض 1.3.38/cache v19. التفاصيل في `docs/NEXT-SESSION.md`.
