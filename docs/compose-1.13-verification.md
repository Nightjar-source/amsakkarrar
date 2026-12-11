# تحقق Compose Multiplatform 1.13 وواجهات 2026–2027

- التاريخ: **2026-12-11**
- النطاق: الإصدارات، توفّر الواجهات، استقرارها، ومسار الإشعارات.
- الطريقة: فحص `gradle/libs.versions.toml` + POM/AAR/JAR الفعلية في مخزن Gradle
  + `javap` على التوقيعات + ملاحظات الإصدار الرسمية. **بلا بناء ولا تعديل كود.**

## 1. الخلاصة التنفيذية

1. المشروع **ليس** على 1.12.2؛ المعلن في `libs.versions.toml` هو `1.13.0-rc01`.
2. أحدث مستقر لـ Compose Multiplatform هو **1.13.0** (1 ديسمبر 2026).
3. مفاجأة مهمة: هدف أندرويد **يحلّ فعليًا إلى AndroidX مستقرة** — `foundation/ui/runtime 1.13.0`
   و`material3 1.5.0` — لأن `androidApp/build.gradle.kts:90` يفرض
   `androidx.compose:compose-bom:2026.11.01` فوق أغلفة CMP.
   أي أن أندرويد يعمل على **1.13.0 مستقر** بينما السطح المشترك على rc01.
4. كل الواجهات المطلوبة موجودة في AAR الأندرويدي الفعلي (لا في desktop فقط)،
   وموقّعة كما هو متوقع. `FlexBox` و`Grid` **مستقرتان** (بلا opt-in).
5. M3 Expressive **متاح ومستقر للحركة**: `MotionScheme.expressive()` و`standard()`
   علنيان بلا opt-in، وحمولة `MaterialTheme(ColorScheme, MotionScheme, …)`
   موجودة بلا `@ExperimentalMaterial3ExpressiveApi` على الجانبين
   (AndroidX 1.5.0 وCMP 1.13.0-rc01). التعليق في `KararTheme.kt` قديم ويحتاج تحديثًا.
6. **فخ توافق حقيقي**: `MaterialExpressiveTheme` موجود في CMP 1.13.0-rc01
   لكنه **غير موجود** في AndroidX `material3 1.5.0` التي يحلّها أندرويد فعلًا.
   استدعاؤه من `commonMain` ينجح على desktop ويفشل على أندرويد. لا يُستخدم.

## 2. الإصدارات: المعلن مقابل المحلول

| الطبقة | المعلن | المحلول على أندرويد | ملاحظة |
| --- | --- | --- | --- |
| Compose Multiplatform | `1.13.0-rc01` | — | `gradle/libs.versions.toml` |
| `androidx.compose.foundation` | (عبر CMP) | **1.13.0** | BOM 2026.11.01 |
| `androidx.compose.ui` / `runtime` / `animation` | (عبر CMP) | **1.13.0** | BOM 2026.11.01 |
| `androidx.compose.material3` | (عبر CMP) | **1.5.0** | BOM 2026.11.01 |
| Kotlin | `2.4.21` | — | مثبّت |
| AGP | `9.2.1` | — | مثبّت |
| Gradle | `9.4.1` | — | مثبّت، لا يُغيَّر |
| compileSdk | `37` + `compileSdkExtension = 1` | 37.1 | يلبي متطلب CMP 1.13 |
| minSdk / JVM | `24` / `21` | — | — |

أحدث BOM على Google Maven هو **2026.12.00** ويرفع `foundation/ui/runtime` إلى
**1.13.1** (باتش) مع بقاء `material3 1.5.0`. لم يُطبَّق.

### ملاحظة مخالفة لقاعدة المشروع
`androidApp/build.gradle.kts:90` يكتب إحداثية حرفية:

```kotlin
implementation(platform("androidx.compose:compose-bom:2026.11.01"))
```

وقاعدة `AGENTS.md` توجب استخدام `libs.*`. يُنقل إلى `libs.versions.toml`
عند أول تعديل بناء (لا تغيير سلوكي).

## 3. توفّر الواجهات واستقرارها

| الواجهة | الوجود | التوقيع المرصود | الاستقرار |
| --- | --- | --- | --- |
| `FlexBox` / `FlexBoxConfig` | ✅ `foundation-layout` | `FlexBoxConfig.configure(FlexBoxConfigScope)` | **مستقر** — بلا opt-in (1.13.0-alpha01) |
| `Grid` / `GridScope` / `GridTrackSize` | ✅ `foundation-layout` | `Modifier.gridItem(IntRange, IntRange, Alignment)`، `Fixed/Percentage/Flex/MinMax` | **مستقر** — بلا opt-in (1.13.0-alpha02) |
| `PolygonShape` | ✅ `foundation.shape` | `regularPolygon(n, rounding)`، `star(n, ratio, …)`، `pill`، `pillStar`، `circle`، `rectangle`، `absoluteRectangle` | مستقر — بلا opt-in |
| `MorphPolygonShape` | ✅ `foundation.shape` | `MorphPolygonShapeKt` + `MorphPolygonShapeImpl` | مستقر — بلا opt-in |
| `TextFieldState` | ✅ `foundation.text.input` | `rememberTextFieldState(String, TextRange)`، `BasicTextField(TextFieldState, …)` | مستقر؛ `BasicTextField(value, onValueChange)` **مهمل** |
| `ExperimentalMaterial3ExpressiveApi` | ✅ `material3 1.5.0` | تعليق opt-in قائم | **تجريبي** (لبعض الواجهات فقط) |
| `MotionScheme` + `expressive()`/`standard()` | ✅ الجانبان | `ExpressiveMotionSchemeImpl` / `StandardMotionSchemeImpl` | **مستقر — لا opt-in** |
| `MaterialTheme(…, MotionScheme, …)` | ✅ الجانبان | `MaterialTheme(ColorScheme, MotionScheme, Shapes, Typography, content)` | **مستقر — 0 تعليقات تجريبية في MaterialThemeKt** |
| `MaterialExpressiveTheme` | ⚠️ CMP rc01 فقط | 23 إشارة في `material3-desktop-1.13.0-rc01.jar` | **غير موجود في AndroidX 1.5.0 → يكسر أندرويد** |

### التفصيل الحاسم: أين تكتب Expressive motion؟
```kotlin
// ✅ آمن على كل الأهداف (موجود في CMP وAndroidX 1.5.0، بلا opt-in)
MaterialTheme(
    colorScheme = …,
    motionScheme = MotionScheme.expressive(),
    typography = …,
    shapes = …,
) { … }

// ❌ لا تستخدمه في commonMain: موجود في CMP rc01 فقط
MaterialExpressiveTheme(…)
```
وبعد الترقية إلى CMP `1.13.0` (المبنية على material3 1.5.0) يُتوقع أن يختفي
`MaterialExpressiveTheme` من الواجهة المشتركة أيضًا؛ أي أن تبنّيه الآن طريق مسدود.

## 4. مسار الترقية الآمن (سطر واحد)

```toml
# gradle/libs.versions.toml
compose-multiplatform = "1.13.0"   # بدل 1.13.0-rc01
```

الأثر المتوقع: صفر على أندرويد (البوم يثبّته أصلًا على 1.13.0/1.5.0)؛
تغيير فقط في أغلفة CMP لبقية الأهداف. البوابة الإلزامية بعد التغيير:

```powershell
.\gradlew.bat :shared:compileAndroidMain --console=plain
.\gradlew.bat :androidApp:assembleDebug --stacktrace
```

مع الرجوع الفوري عند أي فشل. لا تُرقَّ `material3-adaptive` (1.3.0 ← 1.4.0-alpha01)
في نفس الخطوة — تغيير مستقل يحتاج تدقيقًا.

## 5. الإشعارات: RemoteViews أم Compose→Bitmap

### الوضع الحالي
- `NotificationDesign.kt`: RemoteViews كاملة العرض + `DecoratedCustomViewStyle()`
  في `buildLive` / `buildPrayer` / `buildPlaying`.
- مسار API 36+ يستخدم `Notification.ProgressStyle` و`setRequestPromotedOngoing`
  بلا RemoteViews.
- الخلفية تُرسم بـ`Canvas` في `ArcBackground.renderNotifBackground` (ليست Compose)،
  وهذا الأفضل أدائيًا لأنه لا يفتح Composition.

### المقارنة

| المعيار | RemoteViews (الحالي) | Compose→Bitmap |
| --- | --- | --- |
| حرية التصميم | جيدة (تخطيطات XML + صور) | كاملة |
| تحديث العدّاد كل ثانية | جزئي ورخيص (`setTextViewText`) | إعادة رسم كاملة — مكلف |
| إمكانية الوصول | نصوص حقيقية يقرأها TalkBack | صورة واحدة بلا بنية نصية |
| توافق OEM | مُثبت على HyperOS/One UI | يعتمد على مقاس الصورة وقصّها |
| استهلاك الذاكرة | منخفض | Bitmap إضافية لكل مقاس |

**التوصية:** الإبقاء على RemoteViews + Bitmap للخلفية فقط. لا يُنقل الإشعار إلى
Compose→Bitmap؛ المكسب البصري لا يعوّض فقدان إمكانية الوصول وكلفة الرسم كل ثانية.
`DecoratedCustomViewStyle` يبقى كما هو (قرار v1.3.15).

## 6. تعارض التعليق مع الكود — محسوم

تعليق `NotificationDesign.kt:19` يقول «ولا `DecoratedCustomViewStyle`»، بينما
الكود يستدعيه في ثلاثة مواضع. سجل Git يحسم الأمر:

- `0c24497` (v1.3.15، 2026-12-02): **أُضيف** `.setStyle(DecoratedCustomViewStyle())`
  و**أُزيل** `.setColorized(true)` في الوقت نفسه.

إذن السلوك الحالي مقصود، والتعليق بقايا ما قبل v1.3.15. الإجراء الصحيح:
تحديث التعليق فقط، بلا أي تغيير سلوكي.

## 7. التعديلات المطبَّقة (2026-12-11)

| # | الملف | التغيير | الحالة |
| --- | --- | --- | --- |
| 1 | `gradle/libs.versions.toml` | `compose-multiplatform = "1.13.0"` بدل `1.13.0-rc01` | ✅ طُبّق |
| 2 | `libs.versions.toml` + `androidApp/build.gradle.kts:90` | نقل `androidx.compose:compose-bom:2026.11.01` إلى الكتالوج (`libs.androidx.compose.bom`) | ✅ طُبّق |
| 3 | `NotificationDesign.kt` | تصحيح التعليق القديم (الكود صحيح منذ v1.3.15) | ✅ طُبّق |
| 4 | `KararTheme.kt` | تحديث التعليق وتوثيق فخ `MaterialExpressiveTheme` | ✅ طُبّق |
| 5 | `KararTheme.kt` | تفعيل `motionScheme = MotionScheme.expressive()` | ⏸️ لم يُفعّل بعد (قرار بصري مستقل) |

**دليل البناء:** `:shared:compileAndroidMain` → `BUILD SUCCESSFUL in 28m 22s`
(13 مهمة، صفر أخطاء). و`:androidApp:compileDebugKotlin` ✅ (نُفّذ بالنسخة الجديدة).

**بناء كامل مُتحقَّق على GitHub Actions:** فحص مؤقت (أُزيل بعد النجاح) على فرع
`verify/cmp-1.13.0` شغّل `./gradlew :shared:compileAndroidMain :androidApp:assembleDebug`
على `ubuntu-latest` → **`BUILD SUCCESSFUL`** — تشغيل `48848795438`
(sha `307968b`, conclusion=`success`).
لم يفشل `mergeExtDexDebug` على GitHub؛ فشلت `validateSigningDebug` فقط لغياب
`androidApp/Nightjar.keystore`، وحُظرت بـ keystore **تجريبي مؤقت** على الـrunner (بلا أسرار،
ولا يُرفَع). الفشل المحلي في دمج DEX **قيد العتاد فقط**، لا علاقة له بالترقية.

> **ملاحظة بيئة حاكمة (مهمة لكل جلسة):** هذا الجهاز **3.9GB RAM و2 أنوية** فقط،
> بينما `gradle.properties` يضبط `org.gradle.jvmargs=-Xmx4096M` — أي كومة أكبر من
> ذاكرة الجهاز كلها. النتيجة: أي خطوة DEX/R8 كبيرة (مثل `mergeExtDexDebug` لـAPK
> debug حجمه ~55MB) تدخل Page-file Thrashing وتبدو «معلّقة» بلا خطأ.
>
> - أول تعليق (30د) كان بسبب 6 خوادم Gradle عالقة أيضًا.
> - الحل: `.\gradlew.bat --stop` ثم البناء بـ
>   `--max-workers=1 -Dorg.gradle.jvmargs="-Xmx1536M -Dfile.encoding=UTF-8"`.
> - **توصية للمالك:** خفض `-Xmx4096M` في `gradle.properties` إلى `2048M` (أو `2560M`)
>   على هذا الجهاز، لأنه أصلح من أي ترقية. لم يُغيَّر تلقائيًا (قرار بناء).

## 8. ما لم يُنفَّذ

- لا ترقية ولا تعديل بناء.
- لا تغيير في الإشعارات أو الودجت.
- لا تحديث لـ`docs/dependency-audit.md` (يُحدَّث فقط عند ترقية فعلية).
- لا تحقق بصري على جهاز/OEM (غير متاح في الجلسة).
