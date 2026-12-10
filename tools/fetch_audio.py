#!/usr/bin/env python3
"""Download the 701 per-verse Sanskrit recitations from gita/gita.

Resumable: re-run until it prints DONE. Stops itself after a time budget
(default 240s) so it never exceeds a CI or shell step limit.

Usage:
    python3 tools/fetch_audio.py [budget_seconds]

Files land in build/audio-src/<chapter>/<verse>.mp3 (git-ignored).
"""
import json
import os
import sys
import time
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build" / "audio-src"
TREE = ROOT / "build" / "audio-tree.json"

BUDGET = float(sys.argv[1]) if len(sys.argv) > 1 else 240.0
WORKERS = 12
BASE = "https://raw.githubusercontent.com/gita/gita/main/data/verse_recitation"

# Canonical verse count per chapter; each has exactly one MP3.
COUNTS = {1: 47, 2: 72, 3: 43, 4: 42, 5: 29, 6: 47, 7: 30, 8: 28, 9: 34,
          10: 42, 11: 55, 12: 20, 13: 35, 14: 27, 15: 20, 16: 24, 17: 28, 18: 78}
TOTAL = sum(COUNTS.values())

OUT.mkdir(parents=True, exist_ok=True)

if not TREE.exists():
    with urllib.request.urlopen(
        "https://api.github.com/repos/gita/gita/git/trees/main?recursive=1", timeout=60
    ) as response:
        TREE.write_bytes(response.read())

tree = json.loads(TREE.read_text())
expected = {
    item["path"]: item.get("size", 0)
    for item in tree["tree"]
    if item["path"].endswith(".mp3") and "verse_recitation" in item["path"]
}

jobs = []
for chapter, count in COUNTS.items():
    for verse in range(1, count + 1):
        remote = f"data/verse_recitation/{chapter}/{verse}.mp3"
        dest = OUT / str(chapter) / f"{verse}.mp3"
        want = expected.get(remote, 0)
        if dest.exists() and (want == 0 or dest.stat().st_size == want):
            continue
        jobs.append((chapter, verse, want, dest))

present = sum(
    1 for c, n in COUNTS.items() for v in range(1, n + 1) if (OUT / str(c) / f"{v}.mp3").exists()
)
print(f"already complete: {present}/{TOTAL}, pending: {len(jobs)}", flush=True)
if not jobs:
    print("DONE")
    sys.exit(0)


def fetch(job):
    chapter, verse, want, dest = job
    dest.parent.mkdir(parents=True, exist_ok=True)
    url = f"{BASE}/{chapter}/{verse}.mp3"
    error = "unknown"
    for attempt in range(3):
        try:
            request = urllib.request.Request(url, headers={"User-Agent": "gita-audio-fetch"})
            with urllib.request.urlopen(request, timeout=45) as response:
                data = response.read()
            if want and len(data) != want:
                raise IOError(f"size {len(data)} != {want}")
            if not data.startswith((b"ID3", b"\xff\xfb", b"\xff\xf3", b"\xff\xfa")):
                raise IOError("not an mp3")
            tmp = dest.with_suffix(".part")
            tmp.write_bytes(data)
            os.replace(tmp, dest)
            return chapter, verse, None
        except Exception as exc:  # noqa: BLE001
            error = str(exc)
            time.sleep(1 + attempt)
    return chapter, verse, error


start = time.time()
ok = fail = 0
failures = []
with ThreadPoolExecutor(max_workers=WORKERS) as pool:
    futures = {pool.submit(fetch, job): job for job in jobs}
    for future in as_completed(futures):
        chapter, verse, error = future.result()
        if error:
            fail += 1
            failures.append(f"{chapter}.{verse}: {error}")
        else:
            ok += 1
        if time.time() - start > BUDGET:
            for pending in futures:
                pending.cancel()
            break

present = sum(
    1 for c, n in COUNTS.items() for v in range(1, n + 1) if (OUT / str(c) / f"{v}.mp3").exists()
)
print(f"downloaded this run: {ok}, failed: {fail}, total on disk: {present}/{TOTAL}")
for line in failures[:5]:
    print("  fail:", line)
if present == TOTAL:
    print("DONE")
    sys.exit(0)
print("incomplete - run again to resume")
sys.exit(1)
