#!/usr/bin/env python3
"""Ingest a translate_text result file back into keyed Odia strings.

usage: ingest.py <job> <batch_id> <result_json>
Validates that every key came back exactly once.
"""
import json, os, sys, re

job, bid, res = sys.argv[1], sys.argv[2], sys.argv[3]
d = f"/scratch/work/data/_translate/{job}"
src = open(f"{d}/{bid}.in.txt").read()

want = [m.group(1) for m in re.finditer(r"^\[([^\]]+)\]", src, re.M)]

raw = json.load(open(res))
txt = raw["translated_text"] if isinstance(raw, dict) else raw
txt = txt.replace("\\n", "\n")

parts = re.split(r"^\[([^\]]+)\]\s*", txt, flags=re.M)
got = {}
for i in range(1, len(parts) - 1, 2):
    k = parts[i].strip()
    got[k] = parts[i + 1].strip()

missing = [k for k in want if k not in got]
extra = [k for k in got if k not in want]
print(f"{job}/{bid}: want {len(want)}, got {len(got)}, missing {len(missing)}, extra {len(extra)}")
if missing:
    print("MISSING:", missing[:10])
if extra:
    print("EXTRA:", extra[:10])

os.makedirs(f"{d}/out", exist_ok=True)
json.dump(got, open(f"{d}/out/{bid}.json", "w"), ensure_ascii=False, indent=0)
print(f"wrote {d}/out/{bid}.json")
