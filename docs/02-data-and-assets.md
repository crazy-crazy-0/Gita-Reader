# Data and assets

Everything the reader sees is bundled. There is no server, no sync and no database.

## Layout

```
app/src/main/assets/
├── data/
│   ├── index.json              chapter list + the version registry per language
│   ├── en/chapter_1..18.json   English bundle
│   ├── hi/chapter_1..18.json   Hindi bundle
│   ├── od/chapter_1..18.json   Odia bundle
│   └── sa/chapter_1..18.json   Sanskrit commentaries (language independent)
└── audio/                      NOT committed — built by tools/build_audio_assets.py
    ├── manifest.json
    └── <chapter>/<verse>.mp3
```

`assets/data` is about 30 MB of JSON; `assets/audio` is about 116 MB of MP3 and is generated
at build time (see [Recitation audio](03-audio-recitation.md)).

## Chapter document

```json
{
  "chapter": 2,
  "name": "सांख्ययोग",
  "translation": "Sankhya Yoga",
  "transliteration": "Sānkhya Yog",
  "meaning": "Transcendental Knowledge",
  "summary": "The second chapter of the Bhagavad Gita is Sankhya Yoga...",
  "verses": [
    {
      "v": 47,
      "slok": "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन...",
      "translit": "karmaṇy-evādhikāras te mā phaleṣu kadācana...",
      "speaker": "The Blessed Lord said",
      "versions": {
        "siva": { "a": "Swami Sivananda", "tr": "...", "cm": "..." },
        "prabhu": { "a": "A.C. Bhaktivedanta Swami Prabhupada", "tr": "...", "cm": "..." }
      }
    }
  ]
}
```

- `slok` and `translit` are the verse itself and are identical in every language.
- `meaning` and `summary` are localised.
- `versions` is a map keyed by author id. `a` is the display name, `tr` the verse
  translation, `cm` the commentary. `cm` is empty for authors who only translate.

## Version registry

`index.json` carries the list of commentators per language, so the UI never hardcodes them:

```json
{
  "chapters": [{ "n": 1, "verses": 48, "name": "अर्जुनविषादयोग", "translation": "Arjuna Visada Yoga",
                 "meaning": { "en": "Arjuna's Dilemma", "hi": "...", "od": "..." } }],
  "versions": {
    "en": [{ "key": "siva", "author": "Swami Sivananda" }, "..."],
    "hi": [{ "key": "rams", "author": "Swami Ramsukhdas" }, "..."],
    "od": [{ "key": "rams", "author": "ସ୍ୱାମୀ ରାମସୁଖଦାସ" }],
    "sa": [{ "key": "sankar", "author": "Sri Shankaracharya" }, "..."]
  }
}
```

Coverage as shipped:

| Language | Versions | Commentary available |
|---|---|---|
| English | 9 | 2 (Sivananda, Prabhupada) |
| Hindi | 3 (Tejomayananda, Ramsukhdas, Shankaracharya) | 2 (Ramsukhdas, Chinmayananda) |
| Odia | 1 | none |
| Sanskrit | 10 classical commentaries | shown in every language |

## Sanskrit bundle

`sa/chapter_N.json` is deliberately smaller, because a Sanskrit commentary does not change
with the reader's language:

```json
{ "chapter": 13, "verses": [{ "v": 1, "versions": { "sankar": { "a": "...", "tr": "", "cm": "..." } } }] }
```

The verse screen merges this with the language bundle at render time, so the ten Sanskrit
commentaries appear in an expandable section regardless of which language is selected.

## Chapter/verse numbering

The upstream dataset contains 719 verse records against the canonical 700. The extra record
per chapter is the closing colophon — `ॐ तत्सदिति श्रीमद्भगवद्गीतासूपनिषत्सु…` — which has no
translation and no recitation.

That relationship is exact and is used by the build:

> every chapter holds exactly `canonical_count + 1` records, and the last one is a colophon

`tools/build_audio_assets.py` asserts this before copying any audio and exits non-zero if it
ever stops being true. If you swap in a different source dataset, that check is the first
thing that will fail — deliberately.

## Regenerating the text bundles

`tools/normalize.py` reads the upstream `vedicscriptures/bhagavad-gita` repository and writes
`data/{en,hi,sa}/chapter_N.json`, stripping footnote noise such as `(टिप्पणी प0 1.2)` and
the `।।2.47।।` verse prefixes, and dropping the "did not comment on this sloka" filler that
the source uses in place of text.

`tools/assemble_odia.py` builds `data/od/` from the ingested translation batches and
normalises stray Devanagari that leaked into the machine output back to Odia script (the two
scripts share the same block layout, so a +0x200 codepoint offset maps them one to one).
