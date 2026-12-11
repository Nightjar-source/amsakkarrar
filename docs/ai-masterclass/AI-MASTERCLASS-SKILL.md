---
name: ai-masterclass
description: مهارة «أكاديمية الذكاء الاصطناعي» (AI Masterclass / 2026 Edition) — دورة تشغيلية كاملة لصنّاع المحتوى والوكلاء الذكاء الاصطناعي: أساسيات AI، هندسة البرومبت، توليد الصور والفيديو والشخصيات، الصوت والموسيقى، التصميم، الكتابة والبحث، المحتوى بلا وجه، البرمجة، الأتمتة والوكلاء، المنتجات الرقمية، العمل الحر، التسعير والوكالة، الأخلاق والحقوق. تُنفَّذ عملياً داخل خط إنتاج حلقات يوتيوب Shorts: إنشاء حلقة جديدة (نص فصيح، تعليق صوتي، كاريوكي ASS، 1080×1920) ثم النشر على القناتين KarBerIq (عربي) وcatslifelive (إنجليزي) عبر API مع فاصل 30–120 دقيقة. استخدمها ببرومبت واحد: «شغّل ai-masterclass لإنشاء ونشر حلقة عن …» أو «طبّق أكاديمية الذكاء الاصطناعي على هذا المشروع».
---

# أكاديمية الذكاء الاصطناعي — AI Masterclass (2026 Edition)

> **دليل ميداني عملي** من مستخدم مبتدئ إلى صانع ورائد أعمال، بصفر ميزانية اشتراك.
> المصدر: ملف `AI_Masterclass.pdf` (21 صفحة، 19 وحدة) المرفق بالمشروع.
> **الشعار:** تعلّم المهارة → ابنِ المعرض → بع النتيجة.


> **ملفات مستقلة للمصدر:** النص الكامل المستخرج من `AI_Masterclass.pdf` محفوظ في `docs/ai-masterclass/AI-MASTERCLASS-SOURCE.txt`، ونسخة السكيلز المرجعية في `docs/ai-masterclass/AI-MASTERCLASS-SKILL.md` — منفصلان تماماً عن بقية السكيلز.
## ٠) كيف تستدعى هذه المهارة ببرومبت واحد

```text
شغّل ai-masterclass: أنشئ حلقة Shorts جديدة بالمواصفة الكاملة عن [الموضوع/المصدر]،
ثم تحقق من العناوين والكابشن والتعليق الصوتي، وانشر على القناتين KarBerIq وcatslifelive.
```

أو للمراجعة فقط:

```text
طبّق ai-masterclass على المشروع: راجع كل الحلقات غير المنشورة،
تحقق من النشر والعناوين وكتابة الكابشن والتعليق الصوتي، وأصلح ما يخالف المواصفة.
```

---

## ١) ملخص الدورة (19 وحدة)

| # | الوحدة | الخلاصة العملية |
|---|--------|-----------------|
| 01 | **أساسيات AI** | Narrow AI مقابل AGI؛ generative مقابل agentic؛ النماذج تتقن وتُخطئ حتى بثقة → تحقّق دائماً من مصدر موثوق. |
| 02 | **هندسة البرومبت** | البرومبت = دور + مهمة + سياق + أسلوب + قيود + صيغة إخراج. كرّر بتعديل عيب واحد في كل مرة، واطلب المصادر عند البحث. |
| 03 | **توليد الصور وتحريرها** | text-to-image / image-to-image / inpainting / outpainting / upscaling. الأبعاد: 1:1 مربع، 4:5 بورتريه، **9:16 للشورتات**، 16:9 ليوتيوب. افحص الأيدي والنصوص والانعكاسات. |
| 04 | **توليد الفيديو وتحريره** | text-to-video / image-to-video / أفاتار. لقطة قصيرة كل مرة؛ حركة رئيسية واحدة لكل لقطة (dolly / pan / orbit / tracking / crane). |
| 05 | **الشخصيات والأنيميشن** | ورقة مرجعية 3×2 (أمامي/جانبي/خلفي × كامل/قريب)، ثبّت الهوية والإضاءة والملابس؛ احتفظ بـ character bible. |
| 06 | **الصوت والموسيقى والمؤثرات** | TTS مع punctuation لل pauses، اختبر النطق، وازن الموسيقى **تحت** التعليق، بلا cloning دون إذن. |
| 07 | **التصميم والإعلان** | ابدأ بـ brief (جمهور/عرض/ألوان/أبعاد/CTA)؛ تحقق يدوياً من كل رقم وهاتف ورابط. |
| 08 | **الكتابة والبحث** | سيناريو، كابشن، مقترح… قدّم الجمهور والنبرة والمصدر. لا تخترع شهادات؛المصادر قد تكون خاطئة → افتحها وتحقق. |
| 09 | **المحتوى بلا وجه** | هيكل 60 ثانية: hook 0–5s، setup 5–15s، story 15–40s، payoff 40–53s، CTA 53–60s. قِس ال-retention. |
| 10 | **البرمجة والمواقع** | AI يولّد HTML/CSS/JS/Python؛ تعلّم الأساس لتُصحّح. اختبر على الجوال، لا تكشف مفاتيح API. |
| 11 | **الأتمتة والوكلاء** | automation = trigger + action؛ agent = يختار أفعالاً ضمن صلاحيات. **موافقة بشرية إلزامية قبل النشر/الدفع**؛ اختبر التكرارات والفشل. |
| 12 | **المنتجات الرقمية** | ebook/قالب/حزم برومبت؛ تحقق من الطلب بعينة قبل بناء حزمة كبيرة. |
| 13 | **العمل الحر** | بع نتيجة لا برومبت؛ 5 عينات + 10 عملاء محتملين برسائل مخصّصة، إيداع مسبق، لا spam. |
| 14 | **مفاهيم متقدمة** | tokens، context window، embeddings، RAG، fine-tuning، quantization، APIs، نماذج محلية. |
| 15 | **الأخلاق والحقوق** | hallucination/تحيز/محتوى مضلل؛ تحقق من تراخيص التجاري لكل نموذج وصورة وخط وموسيقى؛ لا انتحال ولا تقييمات مزيفة. |
| 16 | **تصوير المنتج تجارياً** | صوّر المنتج الحقيقي بزوايا متعددة كمرجع؛ ادمج المنتج الفعلي على خلفية مولّدة لتحافظ على العبوة والملصق. |
| 17 | **التسعير والإيرادات** | أسعار示例 (نايرا نيجيري) للصور/الفيديو/المواقع؛ الإيرادات حسب الوقت والحقوق والتعقيد؛ منصات الدفع تختلف بالمنطقة. |
| 18 | **وكالة بصفر ميزانية** | 3 باقات (Starter/Growth/Premium)، نظام تسليم: brief→نطاق ودفع وحقوق→مسودة→موافقة→تسليم→تقرير. |
| 19 | **مجموعة أدوات مجانية + خارطة 30 يوماً** | 1–7 أساسيات، 8–14 إنتاج، 15–21 معرض، 22–30 إطلاق. بدائل يدوية عند نفاد الرصيد. |

---

## ٢) طريقة الإنشاء (خط إنتاج الحلقة) — `youtube-production-skill/مونتاج`

### البطاقة الإلزامية قبل أي مهمة
```text
هدف: [ماذا ننتج؟]
سبب: [المصدر الوحيد — فيديو X أو وصف المالك؛ لا facts خارجية]
اختبار قبل/بعد: [قبل: لا يوجد out/… · بعد: out/… 1080×1920 بصوت وكابشن]
بوابة (Gate): لا رندر قبل visual-check.md، ولا نشر قبلtitle check.
```

### الملفات المطلوبة في `episodes/epXXX/`
| الملف | المحتوى |
|-------|---------|
| `voiceover-ar.txt` / `voiceover-en.txt` | فصحى كاملة، **فقرة = مشهد** (9 فقرات → 9 مشاهد)، الأرقام كلمات، بلا تواريخ |
| `media/source.mp4` + `media/source.en.vtt` | مصدر وحيد + تفريغ موقوت (كلمات) لاختيار نوافذ القص |
| `manifest.json` | لغتان: voiceover/captions/music/output/voiceLang/crop/noBlur/captionStyle/captionMotion/fades + 9 segments |
| `metadata.json` | `title_ar` / `title_en` منتهيان بـ `#shorts`، `desc_ar` / `desc_en`، `source` |
| `SOURCES.md` | المصدر المعلن فقط، لا ادعاءات خارجية، الموسيقى، الصوت |
| `media/visual-check.md` | **الحق الصريح:** «النموذج لا يرى الصور/الفيديو» + جدول لقطة↔دليل VTT + حالة الفحص البشري |

### الأوامر (تُشغَّل بالترتيب، جهاز 2 نواة/3.9GB → تسلسلي)
```powershell
# 1) صوت + توقيت كلمات (معايرة priming 22ms)
python tools\sync_engine.py --text-file episodes\epXXX\voiceover-ar.txt --lang ar-fahed --output-audio episodes\epXXX\media\voice-ar.mp3 --output-json episodes\epXXX\work-sync\ar\words.json --output-srt episodes\epXXX\captions-ar.srt.auto --words-per-capsule 5
python tools\sync_engine.py --text-file episodes\epXXX\voiceover-en.txt --lang en --output-audio episodes\epXXX\media\voice-en.mp3 --output-json episodes\epXXX\work-sync\en\words.json --output-srt episodes\epXXX\captions-en.srt.auto --words-per-capsule 5

# 2) قص 9 لقطات من المصدر حسب VTT (تجنّب نوافذ CTA صاحب الفيديو)
#    النسبة الأصلية محفوظة: force_original_aspect_ratio=decrease + توسيط، بلا مطّ ولا مستطيل مفروض

# 3) رندر كامل (كاريوكي + موسيقى + CTA) — لغة بلغة
python tools\sync_pipeline.py --episode episodes\epXXX --lang ar --style ShortsPop --color gold --mode capsule --reuse-voice
python tools\sync_pipeline.py --episode episodes\epXXX --lang en --style ShortsPop --color gold --mode capsule --reuse-voice
```

### قواعد البناء الحاكمة (لا تُخالَف)
- **الشكل الأصلي محفوظ**: عمودي يبقى عمودياً، أفقي يُوسَّط بلا مطّ؛ لا قصّ قسري ولا مستطيل 1080×608.
- **الإخراج**: 1080×1920، 30fps، h264 yuv420p + aac 48k، loudnorm.
- **المدة**: مستهدف ~90–130s، سقف 178s، بلا حشو مصطنع.
- **الموسيقى**: `media/moby-la1.mp3` بحجم **0.18** تحت التعليق، afade في البداية ونهاية.
- **CTA**: شارة زجاجية داكنة صغيرة على اليسار، **آخر ثانيتين فقط**؛ لا زر اشتراك داخل المشهد؛ لا نردّ على CTA صاحب الفيديو في السرد.
- **الفصحى** في النص، والكابشن يعرض الكلمات الأصلية حتى لو غيّرت Pronunciation للتلفظ (`config/pronunciation.json`).
- **صوت عربي**: `ar-KW-FahedNeural` (-4%)؛ **صوت إنجليزي**: `en-US-ChristopherNeural` (-2%). تجنّب Brian في الأرقام.

---

## ٣) كتابة الكابشن (كاريوكي ASS حرفي)

`sync_engine.py` → `karaoke_ass.py` → `burn_subtitles.py` (داخل `sync_pipeline.py`).

**المواصفة الثابتة:**
- ستايل `ShortsPop`: Arial 46، Bold، `Alignment=2` (أسفل)، `MarginV=480` (الربع السفلي).
- لون الكلمة النشطة `&H0000D7FF&` (ذهبي) + `{\fscx106\fscy106}` (pop scale) + `{\r}` للعودة.
- حركة `--motion shorts`؛ `\fad(90,0)` أول كبسولة / `\fad(0,130)` أخيرة.
- كبسولات **5–7 كلمات**، طبقة واحدة، تغطية **متصلة بلا فجوات**، إخفاء `.` الزائدة في العرض.
- توقيت الكلمات من `words.json` بملي ثانية + تعويض priming 22ms → مزامنة صفرية.
- فحص مقبول: `Dialogue` الأول يحتوي `{\fad(90,0)}`، الأخير `{\fad(0,130)}`، وعدد الأسطر = عدد الكلمات.

**ممنوع:** SRT عادي بلا إبراز، ترجمة من مصدر خارجي، كابشن فوق المحتوى/في المنتصف، طبقتان، فجوات زمنية.

---

## ٤) كتابة التعليق الصوتي (Voiceover)

- **مصدر واحد فقط**: كل جملة قابلة للإسناد إلى `SOURCES.md`؛ لا «يعتقد العلماء» بلا مصدر؛ وصف صاحب الفيديو يُقال بوصفه هو (`يقول هو…، ويعيد التأكيد أنها ملاحظته لا تجربة مقاسة`).
- **9 فقرات** = 9 مشاهد؛ طول الفقرة = طول مشهدها (محاذاة `aligned_shot_durations` من توقيت الكلمات).
- **فصحى كاملة**، أرقام مكتوبة كلمات (`نصف ساعة`، `كيلو كيلو`)، بلا تواريخ في العنوان.
- **لا CTA مضافة** داخل السرد؛ CTA النظام وحده.
- حماية TTS مبتور: عدد كلمات `words.json` يجب أن يساوي عدد كلمات النص (±5%)؛ أقل من 30s يُرفض.
- عند شكوى لفظ: أعد الإنتاج بمجلد `-v2` بصوت `ar-fahed`/`en` **دون حذف النسخة القديمة**، دوّن في `PRODUCTION-PLAN.md`.

---

## ٥) النشر على القناتين (API فقط)

**القناتان** (`config/channels.json`):
| اللغة | القناة | Handle |
|-------|--------|--------|
| ar | **KarBerIq** | `@KarBerIq-r9w` |
| en | **catslifelive** | `@catslifelive` |

```powershell
python tools\publish_pending.py --episodes epXXX          # ar + en معاً، سجل published.json
python tools\publish_pending.py --episodes epXXX --langs ar  # لغة واحدة
python tools\yt.py upload epXXX --lang ar --privacy public
python check_thumb.py ar <videoId>     # تأكد من الصورة المخصصة (maxres)
```

**قواعد النشر الحاكمة:**
1. **API فقط** (`publish_pending.py` / `yt.py`) — لا رفع يدوي.
2. **فاصل 30–120 دقيقة** بين رفعتين (`config/upload-spacing.txt` = `30 120`)؛ بلا فاصل بعد الأخيرة، ولا فاصل عند الفشل/نفاد الحصة. `publish_pending.py` يطبّق الفاصل تلقائياً. **لا `--no-spacing` في الإنتاج.**
3. **عملية نشر واحدة فقط** في وقت واحد — لا تشغّل نسختين متوازيتين.
4. **السجل** `config/published.json` يمنع تكرار الرفع؛ لا ترفع `SUPERSEDED` ولا `ep54-neuralink-gta6`.
5. عند `uploadLimitExceeded` انتظر ثم أعد التشغيل، أو شغّل `publish_watch` في الخلفية.
6. **احذف `out/*.mp4` محلياً فقط بعد تأكيد النشر**، ودوّن في `docs/local-cleanup-YYYY-MM-DD.md`.
7. بعد كل رفعة ناجحة: أبلغ بـ `videoId` والرابط، وتحقق أن العنوان/الوصف كما في `metadata.json`.
8. **لا تعدّل** فيديو منشور؛ إذا احتاج إصلاحاً استخدم نسخة `-v2`.

---

## ٦) التحقق النهائي قبل النشر (بوابة Gate)

| الفحص | الأداة | الشرط |
|-------|--------|-------|
| الأبعاد/المدة/الصوت | `ffprobe` | 1080×1920، aac 48k، 90–178s |
| فك ترميز كامل | `ffmpeg -v error -i out/... -f null -` | خروج 0 بلا أخطاء |
| الكابشن | أول/آخر `Dialogue` في `captions.ass` | ShortsPop + ذهبي + fad 90/130 +MarginV 480 |
| count الكلمات | `words.json` مقابل `voiceover-*.txt` | تطابق تام |
| العنوان | `metadata.json` | فصحى + `#shorts` + بلا تواريخ + atom/glass topics صحيحة |
| المصادر | `SOURCES.md` | مصدر واحد، بلا ادعاء خارجي |
| **بصري** | `media/visual-check.md` | **مراجعة بشرية** — النموذج لا يرى الصور؛ لا رندر/نشر قبل اكتمالها |
| الحقوق | `SOURCES.md` + سياسات المنصات | ترخيص تجاري، لا علامات مائية مضافة، لا انتحال صوت |

---

## ٧) الأخلاق والحقوق (من الدورة + قرار المالك)

- المستند **لا يتحقق live** من رخص الأدوات/المنصات: تحقق أنت من سياسات الاستخدام التجاري قبل الاعتماد على أي أداة أو دفعة.
- لا صور AI في حلقات الكرتون/الإنفوجرافيك (رسم بالكود فقط)؛ اللقطات الحقيقية تحتاج فحصاً بشرياً.
- لا قصّ للقطة الأصلية ولا مطّ؛ لا شعارات/نصوص غريبة؛ لا صورة شخص عشوائية من قناة أخرى.
- مصادر البحث: Google News / Trends + المواقع الأصلية (NASA/ESA/Reuters/Space.com)؛ ويكيبيديا للخلفية فقط وبعد تحقق من مصدر حديث.
- إبقاء الأسرار خارج المستودع (`local.properties`, `Nightjar.keystore`, توكنات).

---

## ٨) ملف مرجعي سريع

```text
المشروع:   C:\Users\kar\StudioProjects\youtube-production-skill\مونتاج
السكيلز:   .agents/skills/ai-masterclass/SKILL.md  +  .opencode/skills/ai-masterclass/SKILL.md
الحلقات:   episodes/epXXX/
النشر:     tools/publish_pending.py
القناتان:  KarBerIq (ar) · catslifelive (en)
الفاصل:    30–120 دقيقة
الصوت:     ar-fahed / en Christopher -2%
الكابشن:   karaoke ASS ShortsPop ذهبي 1080×1920 MarginV=480
الموسيقى:  moby-la1.mp3 @0.18
البوابة:   visual-check.md بفحص بشري قبل الرندر/النشر
```

> **قاعدة ذهبية:** لا تنشئ حلقة بلا بطاقة (هدف + سبب + اختبار قبل/بعد)، ولا تُغلق مرحلة قبل بوابتها، ولا تنشر بلا فحص عنوان وكابشن وبصري.

---

---

## ٩) نموذج عمل: فيديوهات Cutting مرضية + لعبة متصفح مجانية مدفوعة بالإعلانات

**التفاصيل + المطالبات المحفوظة بالكامل:** `docs/ai-masterclass/ODDLY-SATISFYING-CUTTING-GAME.md`

### طريقة العمل
- **المحتوى:** مقاطع فيديو تقطيع مرضية بشكل غريب تحصد ملايين المشاهدات.
- **حركة المرور:** كل فيديو يوجه الناس إلى الرابط الموجود في الملف الشخصي.
- **اللعبة:** بدلاً من توجيه المستخدمين إلى صفحة منتج، يتم توجيههم إلى لعبة متصفح مجانية حيث تحاول أن تصبح أفضل قاطع في العالم.
- **تحقيق الربح:** تعرض اللعبة إعلانات أثناء لعب المستخدمين، مما يخلق فرصًا للربح من كل هذا التفاعل.

### CONTENT PROMPT
```text
Create a satisfying cutting video of [OBJECT] being sliced from 10 cuts to 1000 cuts. Warm wooden cutting board, clean natural lighting. Knife at slight angle; realistic deformation; clean accumulating slices; large centered cut counter. Rounds: 10, 25, 50, 100, 250, 500, 1000. Brief pause + satisfying sound between rounds. Clean 3D render, warm tones. No text other than cut counter and round labels. Vertical 9:16. Output ready-to-post video file.
```

### GAME PROMPT
```text
Build a browser-based mobile game called [OBJECT] vs 1000 Cuts. 3D-rendered [OBJECT] on wooden board. Tap to slice with knife at slight angle. Realistic accumulating slices; centered cut counter. Rounds 10→1000 (10,25,50,100,250,500,1000). Satisfying sound + brief animation between rounds. Clean 3D, warm lighting, wooden board. Browser, no download, mobile tap. Leaderboard of top cutters. Banner ad slot at top + interstitial between rounds. Output complete HTML + CSS + JS in a single file.
```