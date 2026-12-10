#!/usr/bin/env python3
"""Copy the recitation corpus into the app assets and build audio/manifest.json.

Reads build/audio-src/<chapter>/<verse>.mp3 (produced by tools/fetch_audio.py)
and writes app/src/main/assets/audio/, which is git-ignored.

Numbering check: every chapter in the app's dataset carries exactly one extra
record beyond the canonical count, and that extra record is the chapter
colophon (which has no recitation). So audio c/v.mp3 maps to verse c.v for
v in 1..canonical_count, with no offset anywhere. This script asserts that
before copying anything and exits non-zero if it ever stops being true.

Usage:
    python3 tools/build_audio_assets.py
"""
import json
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
AUDIO = ROOT / "build" / "audio-src"
DATA = ROOT / "app" / "src" / "main" / "assets" / "data"
DEST = ROOT / "app" / "src" / "main" / "assets" / "audio"

COUNTS = {1: 47, 2: 72, 3: 43, 4: 42, 5: 29, 6: 47, 7: 30, 8: 28, 9: 34,
          10: 42, 11: 55, 12: 20, 13: 35, 14: 27, 15: 20, 16: 24, 17: 28, 18: 78}

# ---- verify the alignment assumption --------------------------------------
problems = []
for chapter, count in COUNTS.items():
    doc = json.loads((DATA / "en" / f"chapter_{chapter}.json").read_text())
    verses = sorted(v["v"] for v in doc["verses"])
    if len(verses) != count + 1:
        problems.append(f"ch{chapter}: {len(verses)} records, expected {count + 1}")
        continue
    last = next(v for v in doc["verses"] if v["v"] == max(verses))
    if "तत्सदिति" not in last["slok"]:
        problems.append(f"ch{chapter}: last record is not a colophon")

if problems:
    print("ALIGNMENT PROBLEMS:")
    for problem in problems:
        print("  ", problem)
    sys.exit(1)
print("alignment ok: every chapter = canonical count + 1 colophon")

missing = [f"{c}/{v}.mp3" for c, n in COUNTS.items() for v in range(1, n + 1)
           if not (AUDIO / str(c) / f"{v}.mp3").exists()]
if missing:
    print(f"missing {len(missing)} source files, e.g. {missing[:3]}")
    print("run tools/fetch_audio.py first")
    sys.exit(1)

# ---- copy + manifest -------------------------------------------------------
manifest = {}
for chapter, count in COUNTS.items():
    (DEST / str(chapter)).mkdir(parents=True, exist_ok=True)
    for verse in range(1, count + 1):
        shutil.copyfile(AUDIO / str(chapter) / f"{verse}.mp3",
                        DEST / str(chapter) / f"{verse}.mp3")
        manifest[f"{chapter}.{verse}"] = f"audio/{chapter}/{verse}.mp3"

DEST.mkdir(parents=True, exist_ok=True)
(DEST / "manifest.json").write_text(
    json.dumps({"count": len(manifest), "files": manifest}, separators=(",", ":"))
)
total = sum(
    (DEST / str(c) / f"{v}.mp3").stat().st_size
    for c, n in COUNTS.items()
    for v in range(1, n + 1)
)
print(f"copied {len(manifest)} files, {total / 1e6:.1f} MB")
print(f"manifest entries: {len(manifest)}")
