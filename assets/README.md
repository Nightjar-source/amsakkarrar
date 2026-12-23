# assets/ — مستودع الأصول البصرية لمشروع إمساكية كرار

هذا المجلد هو **المصدر الوحيد للأصول البصرية الجديدة** (أيقونات، صور، حالات الطقس) قبل
تحويلها/مزامنتها إلى موارد التطبيق. لا تُضاف صور عشوائية إلى `composeResources` أو
`androidApp/src/main/res` مباشرةً خارج هذا المجلد.

```
assets/
├── icons/
│   ├── prayers/      أيقونات أوقات الصلاة العشر (SVG + preview.html)
│   ├── keys/         أيقونات بطاقات شاشة «المفاتيح» السبع (SVG)
│   ├── jinan/        أيقونات مفاتيح الجنان الست عشرة (SVG: قبة/دعاء/مسبحة/فانوس/هلال/أشهر هجرية...)
│   └── duas/         الأيقونات الأساسية للأدعية/الزيارات/المناجاة + categories.json
├── weather/
│   └── states/       بطاقات حالات الطقس والسماء (معرّف، عائلة، دورة، مسحة) + SVGs
└── scripts/
    ├── export_svgs.py     يصدّر PrayerGlyphs/KeyGlyphs/JinanGlyphs (Kotlin) إلى SVG + معاينة HTML
    │                      ويعيد توليد drawables أندرويد ic_prayer_*.xml من PrayerGlyphs
    └── sync_assets.py     ينسخ الأصول الثابتة إلى composeResources/files/assets عند الحاجة
```

## قاعدة التعديل

1. عدّل مسار الكود الرسمي في `shared/.../ui/theme/*Glyphs.kt` أو `ui/sky/**`.
2. شغّل `python assets/scripts/export_svgs.py` لتحديث ملفات `assets/icons/**/*.svg` والمعاينة.
3. لا تعدّل ملفات SVG يدويًا دون تحديث المصدر في Kotlin.

## مطابقة أيقونات الصلوات

أيقونات الصلوات العشر مشاهد فلكية مرسومة خصيصًا (أفق + شمس/هلال + أشعة/نجوم) بأسلوب
تعبئة 24×24 متوافق مع Material Symbols، ومطابقة حرفيًا لملفات
`androidApp/src/main/res/drawable/ic_prayer_*.xml` ولـ`PrayerGlyphs.kt`.
افتح `assets/icons/prayers/preview.html` لمعاينتها بالحجمين 24dp و48dp على خلفية الليل والنهار.

## أيقونات مفاتيح الجنان

`JinanGlyphs.kt` تعرّف 16 أيقونة مرسومة يدويًا بالكود (24×24، مسارات `GlyphPath` مع
`evenOdd` للفجوات الداخلية) وتُختار حسب كلمة العنوان (زيارة/مرقد → قبة، دعاء → قلب،
صلاة → مسبحة، ليلة/قدر/جمعة → فانوس، رمضان → هلال، شوال/عيد → نجمة، محرم → دمعة،
وكذلك أهلّة الأشهر الهجرية ومفتاح عام). تُصدَّر إلى `assets/icons/jinan/` وتظهر ضمن
صفحة المعاينة `assets/icons/prayers/preview.html`. أيقونات الصلوات العشر تُصدَّر أيضًا
إلى `androidApp/src/main/res/drawable/ic_prayer_*.xml` (بستروك للأشعة والأفق وتعبئة
للأقراص) عبر السكربت نفسه.

## قاعدة الطقس والسماء

حالات الطقس (`ui/sky/weather/*.kt`) وحالات السماء (`ui/sky/states/*.kt`) تعيش كل واحدة في
ملف مستقل، وتقرأ منها كل الأسطح: شاشة القوس (`WeatherEffects`)، الودجت (`ArcBackground`)،
السبلاش، الإشعار الحي. تفاصيل الحالات في `assets/weather/states/index.json`.
