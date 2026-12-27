# AGENTS.md — دليل الوكلاء لمشروع إمساكية كرار

## نظرة عامة

تطبيق **إمساكية كرار 2026** (رمضان) مبني بـ **Kotlin Multiplatform + Compose
Multiplatform**. الواجهة والمنطق الفلكي في `shared`، وتغليف أندرويد والودجت في
`androidApp`. توجد أهداف iOS أيضًا (`iosX64`, `iosArm64`, `iosSimulatorArm64`).

```
shared/src/commonMain   الواجهات، المحرك الفلكي، الأدعية، الثيم
shared/src/androidMain  تنفيذ الصوت على أندرويد
shared/src/iosMain      تنفيذ الصوت وMainViewController على iOS
androidApp/             MainActivity، Glance widget، الموارد
gradle/libs.versions.toml  المصدر الوحيد لإصدارات الاعتماديات
```

## خط معمل فيديوهات يوتيوب (content-factory)

- للمهمة «أنتج/ابحث فيديوهات جديدة على قنوات KarBer Iq / catslifelive»، اقرأ أولاً:
  - `content-factory/docs/PRODUCTION-PIPELINE.md`
  - المهارة `youtube-documentary-master` (مرة واحدة للجلسة):
    المصدر الأصلي `C:\Users\kar\StudioProjects\youtube-production-skill\`
    ونسخة المشاركة داخل البرنامج: `.agents/skills/youtube-documentary-master/` و `.opencode/skills/youtube-documentary-master/`
  - `docs/NEXT-SESSION.md` — الحالة اللحظية للإنتاج.
- الأدوات: `tools/build_video.py` (الإطار كاملة + خلفية ضبابية + Ken Burns + xfade متنوعة،
  يفضّل `h264_mf`)، `tools/tts_sync.py` (ar-SA-HamedNeural −4% / Brian)،
  `tools/publish_pending.py` (يعيد المحاولة + يسجّل في published.json)، `tools/yt-dlp.exe` في `tools/`.
- قاعدة المونتاج الحاكمة (قرار المالك 2026-11-14): **لا قصّ** — اللقطة الأصلية كاملة
  بالوسط مع خلفية ضبابية طولية تملأ 1080×1920؛ المدة ≈ 2 دقيقة؛ المصادر حرة الاستخدام عملاً بقرار المالك.
- النشر يتطلب انفتاح الحصة على القناتين؛ عند `uploadLimitExceeded` انتظر وأعد التشغيل
  (أو شغّل `publish_watch` في الخلفية).

## ابدأ من هنا (إلزامي)

قبل أي عمل في هذه الجلسة أو أي جلسة جديدة:

1. اقرأ `docs/NEXT-SESSION.md` — حالة اللحظة والخطوة التالية.
2. اقرأ `docs/MASTER-PLAN-amsak3d.md` — الخطة الكاملة وبنك الأهداف والقرارات.
3. المرجع البصري الحرفي هو `appkarv/amsak3d.tsx`، والبيانات من ملف الكفيل.

لا تبدأ مهمة دون بطاقة «هدف + سبب + اختبار قبل/بعد»، ولا تُغلق مرحلة قبل
بوابتها (Gate) المذكورة في الخطة.

## أوامر البناء

```powershell
.\gradlew.bat :shared:compileAndroidMain --console=plain
.\gradlew.bat :androidApp:assembleDebug --stacktrace
.\gradlew.bat :androidApp:assembleRelease --stacktrace
```

## كوتلن وCompose

- Kotlin `2.5.0` — Compose Multiplatform `1.13.0` — AGP `9.2.1`
- Gradle Wrapper `9.4.1` **مثبّت**؛ لا تغيّره دون طلب صريح.
- `compileSdk`/`targetSdk` 37، `minSdk` 24، JVM target 21.
- استخدم `libs.*` دائمًا؛ لا تكتب إحداثيات حرفية في ملفات البناء.
- كل اعتمادية في `commonMain` يجب أن تدعم Android وأهداف iOS الثلاثة.
- `kotlinx-datetime` على **0.7.1** (مواءمة 2026-12): هي الإصدار نفسه الذي تطلبه
  `material3` في Compose Multiplatform 1.13.0 على كل الأهداف (wasm-js / desktop / ios).
  الإبقاء على 0.6.2 كان يُجمَّع به الكود بينما يُربط بـ0.7.1 → `IrLinkageError` لـ`Instant`
  وشاشة بيضاء في PWA. راجع `docs/dependency-audit.md`.

## klibs.io MCP

المشروع موصول بخادم klibs.io الرسمي (`opencode.jsonc` → `mcp.klibs` مع `"oauth": false`).
قبل أي إضافة أو ترقية اعتمادية:

1. استخدم أداة `getLatestVersion` للتحقق من `latestStableVersion`.
2. استخدم `searchProjects` للتأكد من دعم المنصات عند إضافة مكتبة جديدة.
3. اعتمد الإصدارات المستقرة فقط.
4. سجّل النتيجة في `docs/dependency-audit.md`.

اقرأ `docs/klibs-mcp.md` للتفاصيل، أو نفّذ `/klibs-check`.

## قواعد عامة

- حافظ على تعليقات الكود العربية الموجودة وأسلوب التسمية الحالي.
- لا ترفع `local.properties` أو `androidApp/Nightjar.keystore` أو أي أسرار.
- ملف `keystore_base64.txt` مخصص لـ CI فقط؛ لا تضع التوكنات في المستودع.
- بعد أي تغيير في الاعتماديات، شغّل على الأقل `:shared:compileDebugKotlinAndroid`.


## تعليمات إضافية للوكلاء القادمين — وضوح النطق (2026-11-28)
- الصوت الإنجليزي الافتراضي: `en-US-ChristopherNeural -2%` (المفتاح `en`)؛ تجنّب `brian` في الأرقام والاختصارات إلا تم التأكد.
- أي شكوى عن لفظ غير مفهوم (مثل حلقة 10K): أعد الإنتاج في مجلد/مخرج `-v2` بصوت `ar-fahed` للعربية و`en` للإنجليزية، **دون حذف النسخة القديمة**.
- دوّن الملاحظة في `PRODUCTION-PLAN.md` قبل نشر النسخة الجديدة.


## تعليمات إضافية — مطابقة اللقطات للموضوع (قرار المالك 2026-11-29)
- لا تُدرج أي صورة أو فيديو في حلقة يوتيوب بناءً على اسم الملف أو التصنيف فقط.
- قبل المونتاج: افتح كل لقطة/إطار وشاهدها فعلياً، وتأكد أنها تخدم نفس الموضوع (لا صورة قمر في كلام عن المريخ). دوّن النتيجة في episodes/<ep>/media/visual-check.md.
- فضّل مقطعاً حقيقياً مرتبطاً بالموضوع على صور عشوائية؛ ومع ريل المالك شاهد إطاراً منه قبل استخدامه.
- أي لقطة غير مرتبطة أو فيها نص/شعار غريب تُستبدل قبل الرندر، ولا تُضاف حلقات جديدة قبل اكتمال هذا الفحص.


- أولوية الفيديو على الصور (قرار المالك 2026-11-30): في الحلقات الجديدة اجلب مقاطع فيديو حقيقية أكثر من الصور الثابتة، ولا تُطِل زمن اللقطة الثابتة (6–10 ثوانٍ كحد مفضل). إذا قلّ الفيديو، قلّل عدد الصور بدل إطالتها.


## تعليمات إضافية — فاصل النشر (قرار المالك 2026-12-01)
- لا ترفع عدة فيديوهات دفعة واحدة. بعد كل رفعة ناجحة انتظر 30–120 دقيقة قبل الرفعة التالية (config/upload-spacing.txt).
- لا فاصل بعد الرفعة الأخيرة، ولا فاصل عند الفشل أو نفاد الحصة.
- إذا سُئلت عن غياب صورة شخص في حلقة: تحقق من مصادر حقيقية قبل إضافتها؛ لا تضع صورة عشوائية أو من قناة أخرى.


## تعليمات إضافية — مصادر البحث (قرار المالك 2026-12-01)
- ابحث في Google News وGoogle Trends والمواقع الأصلية (Space.com / Science News / NASA / ESA / Reuters) قبل أي شيء آخر.
- لا تعتمد على ويكيبيديا كمصدر للترند لأن أرشفتها تتأخر؛ استخدمها للخلفية فقط وبعد التحقق من مصدر حديث.

