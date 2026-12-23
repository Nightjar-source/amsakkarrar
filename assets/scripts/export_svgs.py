#!/usr/bin/env python3
"""يصدّر أيقونات PrayerGlyphs وKeyGlyphs وJinanGlyphs من Kotlin إلى SVG + صفحة معاينة،
ويحدّث ملفات VectorDrawable الخاصة بأيقونات الصلوات في أندرويد.

المصدر الرسمي هو ملفات Kotlin:
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme/PrayerGlyphs.kt
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme/KeyGlyphs.kt
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme/JinanGlyphs.kt

يُشغَّل من جذر المستودع: python assets/scripts/export_svgs.py
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
THEME = ROOT / "shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme"
ASSETS = ROOT / "assets"
DRAWABLE = ROOT / "androidApp/src/main/res/drawable"

PRAYER_LABELS = {
    "imsak": "الإمساك",
    "fajr": "الفجر",
    "isfar": "الإسفار",
    "sunrise": "الشروق",
    "dhuhr": "الظهر",
    "asr": "العصر",
    "sunset": "الغروب",
    "maghrib": "المغرب",
    "isha": "العشاء",
    "midnight": "منتصف الليل",
}
KEY_LABELS = {
    "quran": "القرآن الكريم",
    "jinan": "مفاتيح الجنان",
    "dailydeeds": "أعمال اليوم",
    "duas": "الأدعية والمناجاة",
    "qibla": "البوصلة والمراقد",
    "tasbih": "المسبحة",
    "tasks": "المهام والملاحظات",
}
JINAN_LABELS = {
    "shrine": "زيارة ومرقد",
    "dua": "دعاء ومناجاة",
    "tasbih": "صلاة وتسبيح",
    "ramadan": "شهر رمضان",
    "eid": "شوال والأعياد",
    "tear": "محرم وعاشوراء",
    "lantern": "ليالي القدر والجمعة",
    "rajab": "شهر رجب",
    "shaban": "شهر شعبان",
    "safar": "شهر صفر",
    "rabi": "ربيع الأول والآخر",
    "jumada": "جمادى الأولى والآخرة",
    "dhuAlHijjah": "ذو الحجة",
    "dhuAlQidah": "ذو القعدة",
    "month": "الأشهر الأخرى",
    "key": "باب عام",
}

GLYPH_CALL_RE = re.compile(r'GlyphPath\(([^)]*)\)', re.S)
STRING_RE = re.compile(r'"((?:[^"\\]|\\.)*)"')
EVENODD_RE = re.compile(r'evenOdd\s*=\s*(true|false)')
STROKE_RE = re.compile(r'stroke\s*=\s*([0-9.]+)f?')


def _join_strings(raw: str) -> str:
    return "".join(STRING_RE.findall(raw))


def parse_glyphs(path: Path) -> dict:
    text = path.read_text(encoding="utf-8")
    out = {}
    # كل كتلة: private val name: ImageVector by lazy { ... } — حتى بداية الكتلة التالية.
    blocks = list(re.finditer(
        r'private val (\w+): ImageVector by lazy \{(.*?)(?=\n    private val |\n    fun icon)',
        text, re.S))
    for m in blocks:
        name = m.group(1)
        body = m.group(2)
        paths = []
        for pm in GLYPH_CALL_RE.finditer(body):
            args = pm.group(1)
            literals = STRING_RE.findall(args)
            if not literals:
                continue
            data = "".join(literals)
            em = EVENODD_RE.search(args)
            even_odd = bool(em and em.group(1) == "true")
            sm = STROKE_RE.search(args)
            stroke = float(sm.group(1)) if sm else None
            paths.append({"d": data, "evenOdd": even_odd, "stroke": stroke})
        if paths:
            out[name] = paths
    return out


def _fmt(v: float) -> str:
    s = f"{v:.2f}"
    return s.rstrip("0").rstrip(".") if "." in s else s


def svg_for(paths: list, size: int = 24) -> str:
    tags = []
    for p in paths:
        attrs = [f'd="{p["d"]}"']
        if p["stroke"] is not None:
            attrs += [
                'fill="none"',
                'stroke="currentColor"',
                f'stroke-width="{_fmt(p["stroke"])}"',
                'stroke-linecap="round"',
                'stroke-linejoin="round"',
            ]
        elif p["evenOdd"]:
            attrs.append('fill-rule="evenodd"')
        tags.append("  <path " + " ".join(attrs) + "/>")
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" '
        f'width="{size}" height="{size}" fill="currentColor">\n' + "\n".join(tags) + "\n</svg>\n"
    )


def android_vector(name: str, paths: list) -> str:
    body = []
    for p in paths:
        attrs = [f'android:pathData="{p["d"]}"']
        if p["stroke"] is not None:
            attrs += [
                'android:strokeColor="#FFFFFFFF"',
                f'android:strokeWidth="{_fmt(p["stroke"])}"',
                'android:strokeLineCap="round"',
                'android:strokeLineJoin="round"',
            ]
        else:
            attrs.append('android:fillColor="#FFFFFFFF"')
            if p["evenOdd"]:
                attrs.append('android:fillType="evenOdd"')
        body.append("    <path\n        " + "\n        ".join(attrs) + " />")
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- أيقونة صلاة مرسومة خصيصًا في الكود: مشهد فلكي (أفق/شمس/هلال/نجوم) — تُولَّد آليًا\n'
        '     من PrayerGlyphs.kt عبر assets/scripts/export_svgs.py؛ لا تعدّلها يدويًا. -->\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp"\n'
        '    android:height="24dp"\n'
        '    android:viewportWidth="24"\n'
        '    android:viewportHeight="24">\n'
        + "\n".join(body)
        + "\n</vector>\n"
    )


def export_group(kotlin_file: Path, out_dir: Path, labels: dict) -> dict:
    glyphs = parse_glyphs(kotlin_file)
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, paths in glyphs.items():
        (out_dir / f"{name}.svg").write_text(svg_for(paths), encoding="utf-8")
    return glyphs


def export_android_prayers(prayers: dict) -> None:
    if not DRAWABLE.exists():
        return
    for name, paths in prayers.items():
        (DRAWABLE / f"ic_prayer_{name}.xml").write_text(
            android_vector(name, paths), encoding="utf-8"
        )


def preview_html(groups: list, title: str, out_file: Path) -> None:
    rows = []
    for group_title, labels, glyphs in groups:
        cards = []
        for name, paths in glyphs.items():
            inner = svg_for(paths, 48).replace("<svg ", '<svg class="glyph" ')
            cards.append(
                f'<div class="card"><div class="icon-wrap">{inner}</div>'
                f'<div class="label">{labels.get(name, name)}</div><code>{name}.svg</code></div>'
            )
        rows.append(f'<h2>{group_title}</h2><div class="grid">{"".join(cards)}</div>')
    html = f"""<!doctype html>
<html lang="ar" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title}</title>
<style>
  body {{ margin: 0; padding: 28px; background: #080514; color: #f7f8fb;
         font-family: system-ui, "Segoe UI", Tahoma, sans-serif; }}
  h1 {{ font-size: 22px; margin: 0 0 6px; color: #FFD700; }}
  p.sub {{ color: #9aa3b5; margin: 0 0 24px; font-size: 13px; }}
  h2 {{ font-size: 16px; margin: 28px 0 12px; color: #00F2FE; }}
  .grid {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 14px; }}
  .card {{ background: linear-gradient(180deg, #131024, #0b0918); border: 1px solid #2a2545;
           border-radius: 18px; padding: 16px 10px; text-align: center; }}
  .icon-wrap {{ width: 84px; height: 84px; margin: 0 auto 10px; border-radius: 50%;
                display: grid; place-items: center; color: #FFD700;
                background: radial-gradient(circle at 30% 20%, #2a2350, #120f24);
                border: 1px solid #3b3366; }}
  .glyph {{ width: 48px; height: 48px; }}
  .label {{ font-size: 13px; font-weight: 700; margin-bottom: 4px; }}
  code {{ font-size: 10px; color: #8b93a7; direction: ltr; display: block; }}
  .day .icon-wrap {{ background: radial-gradient(circle at 30% 20%, #3a2b12, #181006);
                     border-color: #6b5220; color: #0F172A; }}
</style>
</head>
<body>
<h1>{title}</h1>
<p class="sub">مولّدة آليًا من المصدر الرسمي في Kotlin بواسطة assets/scripts/export_svgs.py — 24×24، تعبئة/خطوط موحّدة.</p>
{''.join(rows)}
</body>
</html>
"""
    out_file.write_text(html, encoding="utf-8")


def main():
    prayers = export_group(THEME / "PrayerGlyphs.kt", ASSETS / "icons/prayers", PRAYER_LABELS)
    keys = export_group(THEME / "KeyGlyphs.kt", ASSETS / "icons/keys", KEY_LABELS)
    jinan = export_group(THEME / "JinanGlyphs.kt", ASSETS / "icons/jinan", JINAN_LABELS)
    export_android_prayers(prayers)
    preview_html([
        ("أيقونات أوقات الصلاة (PrayerGlyphs)", PRAYER_LABELS, prayers),
        ("أيقونات شاشة المفاتيح (KeyGlyphs)", KEY_LABELS, keys),
        ("أيقونات مفاتيح الجنان (JinanGlyphs)", JINAN_LABELS, jinan),
    ], "معاينة أيقونات إمساكية كرار", ASSETS / "icons/prayers/preview.html")
    print(f"exported {len(prayers)} prayer glyphs, {len(keys)} key glyphs, {len(jinan)} jinan glyphs")


if __name__ == "__main__":
    main()
