#!/usr/bin/env python3
"""Normalize the vedicscriptures/bhagavad-gita dataset into per-language,
per-chapter bundles for the Android app.

Source schema per verse file:
  { chapter, verse, speaker, slok, transliteration,
    <key>: { author, et?, ec?, ht?, hc?, sc? } }

  et = English translation   ec = English commentary
  ht = Hindi translation     hc = Hindi commentary
  sc = Sanskrit commentary (language independent)

Output: data/<lang>/chapter_<n>.json and data/sa/chapter_<n>.json
"""
import json, glob, os, re, collections

SRC = "/scratch/work/bhagavad-gita"
OUT = "/scratch/work/data"

files = glob.glob(f"{SRC}/slok/*.json")


def fkey(p):
    m = re.search(r"chapter_(\d+)_slok_(\d+)\.json$", p)
    return (int(m.group(1)), int(m.group(2)))


files.sort(key=fkey)
print(f"{len(files)} verse files")

# ---- discover which author keys carry which language -----------------------
en_authors, hi_authors, sa_authors = {}, {}, {}
for f in files:
    d = json.load(open(f))
    for k, v in d.items():
        if not isinstance(v, dict):
            continue
        a = v.get("author", k)
        if v.get("et"):
            en_authors[k] = a
        if v.get("ht"):
            hi_authors[k] = a
        if v.get("sc") and not v.get("et") and not v.get("ht"):
            sa_authors[k] = a

print("EN:", en_authors)
print("HI:", hi_authors)
print("SA-only:", sa_authors)


import re as _re
_NOISE = [
    _re.compile(r"\(\s*टिप्पणी[^)]*\)"),
    _re.compile(r"^।।[\d\.\s\-–]+।।\s*"),
    _re.compile(r"^\s*[\d]+\.[\d]+\s+"),
]
_FILLER = _re.compile(r"[A-Z][^.]*did not comment on this sloka\.?", _re.I)


def clean(t):
    if not t:
        return ""
    t = t.replace("\r", "")
    for p in _NOISE:
        t = p.sub("", t)
    t = _FILLER.sub("", t)
    t = _re.sub(r"[ \t]+", " ", t)
    t = _re.sub(r"\n{3,}", "\n\n", t)
    return t.strip()


chapters = {}
for n in range(1, 19):
    chapters[n] = json.load(open(f"{SRC}/chapter/bhagavadgita_chapter_{n}.json"))

# ---- collect verses --------------------------------------------------------
per_ch = collections.defaultdict(list)
seen = collections.Counter()
for f in files:
    d = json.load(open(f))
    ch, vs = d["chapter"], d["verse"]
    seen[(ch, vs)] += 1
    if seen[(ch, vs)] > 1:
        continue  # duplicate numbering in source; keep first
    per_ch[ch].append(d)

print("verses kept:", sum(len(v) for v in per_ch.values()))
print("chapter verse counts:", {c: len(v) for c, v in sorted(per_ch.items())})

os.makedirs(OUT, exist_ok=True)


def build_lang(lang, authors, tr_field, cm_field, ch_meta_lang):
    d = f"{OUT}/{lang}"
    os.makedirs(d, exist_ok=True)
    for ch in sorted(per_ch):
        verses = []
        for v in per_ch[ch]:
            versions = {}
            for k in authors:
                if k not in v:
                    continue
                src = v[k]
                tr = clean(src.get(tr_field) or "")
                cm = clean(src.get(cm_field) or "")
                if not tr and not cm:
                    continue
                versions[k] = {"a": src.get("author", k), "tr": tr, "cm": cm}
            verses.append({
                "v": v["verse"],
                "slok": v["slok"].strip(),
                "translit": (v.get("transliteration") or "").strip(),
                "speaker": (v.get("speaker") or "").strip(),
                "versions": versions,
            })
        c = chapters[ch]
        payload = {
            "chapter": ch,
            "name": c["name"],
            "translation": c.get("translation", ""),
            "transliteration": c.get("transliteration", ""),
            "meaning": clean(c.get("meaning", {}).get(ch_meta_lang, "")),
            "summary": clean(c.get("summary", {}).get(ch_meta_lang, "")),
            "verses": verses,
        }
        json.dump(payload, open(f"{d}/chapter_{ch}.json", "w"),
                  ensure_ascii=False, separators=(",", ":"))
    total = sum(os.path.getsize(f"{d}/{f}") for f in os.listdir(d))
    print(f"{lang}: {total/1e6:.2f} MB")


build_lang("en", en_authors, "et", "ec", "en")
build_lang("hi", hi_authors, "ht", "hc", "hi")

# ---- Sanskrit commentaries (language independent) --------------------------
d = f"{OUT}/sa"
os.makedirs(d, exist_ok=True)
for ch in sorted(per_ch):
    verses = []
    for v in per_ch[ch]:
        versions = {}
        for k in sa_authors:
            if k in v and v[k].get("sc"):
                versions[k] = {"a": v[k].get("author", k),
                               "tr": "", "cm": clean(v[k]["sc"])}
        if versions:
            verses.append({"v": v["verse"], "versions": versions})
    json.dump({"chapter": ch, "verses": verses},
              open(f"{d}/chapter_{ch}.json", "w"),
              ensure_ascii=False, separators=(",", ":"))
total = sum(os.path.getsize(f"{d}/{f}") for f in os.listdir(d))
print(f"sa: {total/1e6:.2f} MB")

# ---- export the strings that still need Odia translation -------------------
os.makedirs(f"{OUT}/_translate", exist_ok=True)
jobs = {}

# chapter metadata
meta = []
for n in range(1, 19):
    c = chapters[n]
    meta.append({"n": n, "meaning": c.get("meaning", {}).get("en", ""),
                 "summary": c.get("summary", {}).get("en", "")})
jobs["chapters"] = meta

# verse translations: one job per English author
for k, a in en_authors.items():
    rows = []
    for ch in sorted(per_ch):
        for v in per_ch[ch]:
            if k in v and v[k].get("et", "").strip():
                rows.append({"c": ch, "v": v["verse"], "t": clean(v[k]["et"])})
    jobs[f"tr_{k}"] = rows
    print(f"job tr_{k}: {len(rows)} verses, {sum(len(r['t']) for r in rows):,} chars")

json.dump(jobs, open(f"{OUT}/_translate/jobs.json", "w"), ensure_ascii=False)
print("jobs written")

