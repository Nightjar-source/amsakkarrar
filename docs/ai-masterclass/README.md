# 📚 AI Masterclass — سكيلز + مصدر + نماذج (ملف فهرس للوكلاء)

> هذا المجلد **منفصل تماماً** عن `skills/` الأخرى، ويحمل كل ما يخص دورة **AI Masterclass / 2026 Edition**.

## المطالبات / البرومبت الواحد لأي وكيل

```text
شغّل ai-masterclass: أنشئ حلقة Shorts جديدة بالمواصفة الكاملة عن [الموضوع/المصدر]،
ثم تحقق من العناوين والكابشن والتعليق الصوتي، وانشر على القناتين KarBerIq وcatslifelive.
```

المهارة مسجّلة باسم **`ai-masterclass`** في `skills/` + `.agents/skills/` + `.opencode/skills/`.

## الملفات

| الملف | محتواه |
|-------|--------|
| [AI-MASTERCLASS-SKILL.md](AI-MASTERCLASS-SKILL.md) | السكيلز الكامل (نسخة مرجعية، ١٤+١ قسم، ١٩ وحدة + نموذج ٩) |
| [AI-MASTERCLASS-SOURCE.txt](AI-MASTERCLASS-SOURCE.txt) | النص الكامل المستخرج من `AI_Masterclass.pdf` (21 صفحة) |
| [ODDLY-SATISFYING-CUTTING-GAME.md](ODDLY-SATISFYING-CUTTING-GAME.md) | **الملف الجديد:** نموذج عمل + **CONTENT PROMPT + GAME PROMPT** (EN + AR) |

## السكيلز النشطة الأربعة

1. `مونتاج/skills/ai-masterclass/SKILL.md`
2. `مونتاج/../skills/ai-masterclass/SKILL.md` (أي `youtube-production-skill/skills/`)
3. `.agents/skills/ai-masterclass/SKILL.md` (amsakkarrar)
4. `.opencode/skills/ai-masterclass/SKILL.md` (amsakkarrar)

## ملفات إنشاء المحتوى

- [`docs/CREATE-EPISODE.md`](../CREATE-EPISODE.md) — إنشاء حلقة + مؤشر النموذج الجديد
- [`docs/PRODUCTION-PIPELINE.md`](../PRODUCTION-PIPELINE.md)
- [`docs/QA-CHECKLIST.md`](../QA-CHECKLIST.md)
- [`docs/sourcing-policy.md`](../sourcing-policy.md)

## التحقق

- المستخدم (المالك) مالك المحتوى الإنتاجي والمصدر؛ شرط `visual-check.md` بفحص بشري قبل النشر.
- **تدقيق العناوين**: كل حلقات `episodes/` (157) مفحوصة — `title_ar`/`title_en` أو `ar/en.title`، **ينتهي بـ `#shorts`**، **بلا تواريخ**، **بلا placeholders**، **بلا `SUPERSEDED`**.
- **النشر**: `python tools\publish_pending.py` — API فقط، قناتان، فاصل 30–120، عملية واحدة، `visual-check`.
