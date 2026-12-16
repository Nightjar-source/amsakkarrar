#!/usr/bin/env python3
"""مزامنة أصول assets/ الثابتة إلى موارد التطبيق عند الحاجة.

الأيقونات في هذا المشروع تُرسم كـ ImageVector في Kotlin (لا تحتاج نسخًا)، لكن أي صورة
نقطية/ملف JSON يُضاف لاحقًا إلى assets/ يُنسخ إلى
shared/src/commonMain/composeResources/files/assets/ ليصل إليها كل المنصات.

يُشغَّل من جذر المستودع: python assets/scripts/sync_assets.py
"""
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets"
TARGET = ROOT / "shared/src/commonMain/composeResources/files/assets"

# SVG/HTML/JSON التوثيقية لا تُنسخ — التطبيق يرسمها من Kotlin.
SKIP_DIRS = {"scripts"}
SKIP_SUFFIXES = {".svg", ".html", ".md", ".py"}


def main():
    copied = 0
    for src in ASSETS.rglob("*"):
        if not src.is_file():
            continue
        rel = src.relative_to(ASSETS)
        if rel.parts[0] in SKIP_DIRS or src.suffix.lower() in SKIP_SUFFIXES:
            continue
        dst = TARGET / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dst)
        copied += 1
    print(f"synced {copied} binary/data asset(s) -> {TARGET.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
