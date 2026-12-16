#!/usr/bin/env python3
"""يصدّر أيقونات PrayerGlyphs وKeyGlyphs وDuaGlyphs من Kotlin إلى SVG + صفحة معاينة.

المصدر الرسمي هو ملفات Kotlin:
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme/PrayerGlyphs.kt
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme/KeyGlyphs.kt
  - shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme/DuaGlyphs.kt

يُشغَّل من جذر المستودع: python assets/scripts/export_svgs.py
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
THEME = ROOT / "shared/src/commonMain/kotlin/com/karrar/amsakiah/ui/theme"
ASSETS = ROOT / "assets"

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

# مسارات tasbih مولّدة حسابيًا في Kotlin (خرزات على حلقة) — نُصدّرها هنا بنفس الهندسة.
def _bead(cx, cy, r=1.65):
    return f"M{cx - r},{cy}a{r},{r} 0 1,0 {2 * r},0a{r},{r} 0 1,0 {-2 * r},0Z"


TASBIH_PATHS = [
    _bead(12.00, 4.00), _bead(17.20, 5.40), _bead(20.40, 9.60), _bead(20.40, 14.60),
    _bead(17.20, 18.80), _bead(12.00, 20.20), _bead(6.80, 18.80), _bead(3.60, 14.60),
    _bead(3.60, 9.60), _bead(6.80, 5.40),
    "M11.20,21.60h1.60v2.20h-1.60Z",
    "M10.40,23.00h3.20l-0.70,1.00h-1.80Z",
]

GLYPH_RE = re.compile(r'GlyphPath\(\s*("(?:[^"\\]|\\.)*")\s*(?:,\s*evenOdd\s*=\s*true\s*)?\)', re.S)
STRING_RE = re.compile(r'"((?:[^"\\]|\\.)*)"')


def _join_strings(raw: str) -> str:
    parts = STRING_RE.findall(raw)
    return "".join(parts)


def parse_glyphs(path: Path) -> dict:
    text = path.read_text(encoding="utf-8")
    out = {}
    # كل كتلة: private val name: ImageVector by lazy { ... } — نأخذ ما حتى بداية الكتلة التالية.
    blocks = list(re.finditer(
        r'private val (\w+): ImageVector by lazy \{(.*?)(?=\n    private val |\n    fun icon)',
        text, re.S))
    for i, m in enumerate(blocks):
        name = m.group(1)
        body = m.group(2)
        even_odd = bool(re.search(r'evenOdd\s*=\s*true', body))
        paths = []
        for pm in GLYPH_RE.finditer(body):
            data = _join_strings(pm.group(1))
            # قد يحتوي مسار واحد على شكلين (EvenOdd) — نضعه في نفس <path>.
            paths.append(data)
        # حتى لو كانGlyphPath عبر دالة مساعدة (tasbih) نستخدم البديل اليدوي.
        if not paths and name == "tasbih":
            paths = TASBIH_PATHS
            even_odd = False
        if paths:
            out[name] = {"paths": paths, "evenOdd": even_odd}
    return out


def svg_for(glyph: dict, size: int = 24) -> str:
    rule = ' fill-rule="evenodd"' if glyph.get("evenOdd") else ""
    path_tags = "\n".join(f'  <path d="{p}"{rule}/>' for p in glyph["paths"])
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" '
        f'width="{size}" height="{size}" fill="currentColor">\n{path_tags}\n</svg>\n'
    )


def export_group(kotlin_file: Path, out_dir: Path, labels: dict) -> dict:
    glyphs = parse_glyphs(kotlin_file)
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, glyph in glyphs.items():
        (out_dir / f"{name}.svg").write_text(svg_for(glyph), encoding="utf-8")
    return glyphs


def preview_html(groups: list, title: str, out_file: Path) -> None:
    rows = []
    for group_title, labels, glyphs in groups:
        cards = []
        for name, glyph in glyphs.items():
            inner = svg_for(glyph, 48).replace("<svg ", '<svg class="glyph" ')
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
<p class="sub">مولّدة آليًا من المصدر الرسمي في Kotlin بواسطة assets/scripts/export_svgs.py — 24×24، تعبئة صلبة.</p>
{''.join(rows)}
</body>
</html>
"""
    out_file.write_text(html, encoding="utf-8")


def main():
    prayers = export_group(THEME / "PrayerGlyphs.kt", ASSETS / "icons/prayers", PRAYER_LABELS)
    keys = export_group(THEME / "KeyGlyphs.kt", ASSETS / "icons/keys", KEY_LABELS)
    preview_html([
        ("أيقونات أوقات الصلاة (PrayerGlyphs)", PRAYER_LABELS, prayers),
        ("أيقونات شاشة المفاتيح (KeyGlyphs)", KEY_LABELS, keys),
    ], "معاينة أيقونات إمساكية كرار", ASSETS / "icons/prayers/preview.html")
    print(f"exported {len(prayers)} prayer glyphs and {len(keys)} key glyphs")


if __name__ == "__main__":
    main()
