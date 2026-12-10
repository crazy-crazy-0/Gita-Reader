#!/usr/bin/env python3
"""Assemble the Odia language bundle from the machine-translated batches and
normalise any Devanagari that leaked into the output.

Odia verse translation is derived from Swami Ramsukhdas's Hindi verse meaning
in the source repo (the English fields of that repo carry OCR damage).
"""
import json, os, re, glob

D = "/scratch/work/data"
OUT = f"{D}/od"
os.makedirs(OUT, exist_ok=True)

# Devanagari -> Odia is a flat +0x200 offset for the shared block.
DEV = re.compile(r"[\u0900-\u097F]")


def dev_to_odia(t):
    return DEV.sub(lambda m: chr(ord(m.group(0)) + 0x200), t)


LATIN_LEAK = {
    "tatt୍ୱ": "ତତ୍ତ୍ୱ", "tattva": "ତତ୍ତ୍ୱ", "tatt": "ତତ୍ତ୍",
}


def fix(t):
    for k, v in LATIN_LEAK.items():
        t = t.replace(k, v)
    t = re.sub(r"[ \t]+", " ", t)
    t = re.sub(r"\n{3,}", "\n\n", t)
    return t.strip()


# ---- load translated verse rows -------------------------------------------
tr = {}
for f in sorted(glob.glob(f"{D}/_translate/hi_rams/out/*.json")):
    tr.update(json.load(open(f)))
print("translated verse rows:", len(tr))

# ---- chapter metadata ------------------------------------------------------
meta = {}
for f in sorted(glob.glob(f"{D}/_translate/chapters/out/*.json")):
    meta.update(json.load(open(f)))


def split_chapter(txt):
    """First line is the title, the rest is the summary."""
    txt = txt.strip()
    parts = txt.split("\n", 1)
    return parts[0].strip(), (parts[1].strip() if len(parts) > 1 else "")


# ---- build per-chapter od bundles -----------------------------------------
hi_index = {}
for f in sorted(glob.glob(f"{D}/hi/chapter_*.json")):
    d = json.load(open(f))
    hi_index[d["chapter"]] = d

total = 0
for ch, hidoc in sorted(hi_index.items()):
    key = f"CH{ch}"
    title, summary = split_chapter(meta.get(key, ""))
    verses = []
    for v in hidoc["verses"]:
        k = f"{ch}.{v['v']}"
        t = tr.get(k, "")
        versions = {}
        if t:
            versions["rams"] = {
                "a": "ସ୍ୱାମୀ ରାମସୁଖଦାସ (ମଶୀନ ଅନୁବାଦ)",
                "tr": fix(dev_to_odia(t)),
                "cm": "",
            }
        verses.append({
            "v": v["v"],
            "slok": v["slok"],
            "translit": v["translit"],
            "speaker": v["speaker"],
            "versions": versions,
        })
    doc = {
        "chapter": ch,
        "name": hidoc["name"],
        "translation": hidoc["translation"],
        "transliteration": hidoc["transliteration"],
        "meaning": fix(dev_to_odia(title)),
        "summary": fix(dev_to_odia(summary)),
        "verses": verses,
    }
    json.dump(doc, open(f"{OUT}/chapter_{ch}.json", "w"),
              ensure_ascii=False, separators=(",", ":"))

n = sum(len(json.load(open(f))["verses"]) for f in glob.glob(f"{OUT}/*.json"))
withtr = sum(1 for f in glob.glob(f"{OUT}/*.json")
             for v in json.load(open(f))["verses"] if v["versions"])
print(f"od: {n} verses, {withtr} with Odia translation")
for f in sorted(glob.glob(f"{OUT}/*.json")):
    total += os.path.getsize(f)
print(f"od total: {total/1e6:.2f} MB")
