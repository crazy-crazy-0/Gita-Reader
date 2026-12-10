# Data and Assets

Everything the reader sees is bundled in the APK. There is no server, no sync, and no
database.

## 1. Layout

```
app/src/main/assets/
├── data/                       30 MB, committed
│   ├── index.json              chapter list + commentator registry, 5.5 KB
│   ├── en/chapter_1..18.json   English bundle
│   ├── hi/chapter_1..18.json   Hindi bundle
│   ├── od/chapter_1..18.json   Odia bundle
│   └── sa/chapter_1..18.json   Sanskrit commentaries, language independent
└── audio/                      116 MB, NOT committed, built by a script
    ├── manifest.json           "chapter.verse" -> asset path, 17 KB
    └── <chapter>/<verse>.mp3   701 files
```

Bundle sizes on disk:

| Bundle | Size | Notes |
|---|---|---|
| `en` | 5.2 MB | 9 commentators |
| `hi` | 10.8 MB | 2 of these are long commentaries (Ramsukhdas, Chinmayananda) |
| `od` | 0.8 MB | one translation, no commentary |
| `sa` | 14.2 MB | 10 classical Sanskrit commentaries |
| `audio` | 116 MB | 701 MP3s, 32 kbps mono |

JSON compresses well in the APK; MP3 does not, which is why MP3s are stored with
`noCompress`.

## 2. Chapter document

```json
{
  "chapter": 2,
  "name": "सांख्ययोग",
  "translation": "Sankhya Yoga",
  "transliteration": "Sānkhya Yog",
  "meaning": "Transcendental Knowledge",
  "summary": "The second chapter of the Bhagavad Gita is Sankhya Yoga. …",
  "verses": [
    {
      "v": 47,
      "slok": "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन ।",
      "translit": "karmaṇy-evādhikāras te mā phaleṣu kadācana",
      "speaker": "The Blessed Lord said",
      "versions": {
        "siva":   { "a": "Swami Sivananda",   "tr": "Thy right is to work only…", "cm": "…" },
        "prabhu": { "a": "A.C. Bhaktivedanta Swami Prabhupada", "tr": "…", "cm": "…" }
      }
    }
  ]
}
```

Field by field:

| Field | Language-specific | Purpose |
|---|---|---|
| `chapter` | no | 1–18, used to validate the file matches the route |
| `name` | no | Sanskrit chapter name in Devanagari, e.g. सांख्ययोग |
| `translation` | no | Roman title, e.g. *Sankhya Yoga* |
| `transliteration` | no | IAST form of the name |
| `meaning` | **yes** | The chapter's meaning in this language, e.g. *Transcendental Knowledge* / अलौकिक ज्ञान / ଅଲୌକିକ ଜ୍ଞାନ |
| `summary` | **yes** | A paragraph or several describing the chapter |
| `verses[].v` | no | Verse number within the chapter |
| `verses[].slok` | no | The verse itself, Devanagari |
| `verses[].translit` | no | IAST transliteration of the verse |
| `verses[].speaker` | **yes** | Who speaks, e.g. *Sanjaya said* |
| `verses[].versions` | **yes** | Map of commentator key → their text |

The `versions` entry:

| Key | Meaning |
|---|---|
| `a` | Display name of the commentator |
| `tr` | Their translation of the verse |
| `cm` | Their commentary, or `""` when they only translate |

### Why `versions` is a map, not a list

Lookup is by key everywhere — the selected commentator, the chapter row preview, the Sanskrit
merge — so a map avoids a linear scan per verse per frame. It also makes "this commentator
did not cover this verse" a natural absence rather than a null field.

## 3. Sanskrit bundle

Deliberately smaller, because a Sanskrit commentary does not vary with the reader's language:

```json
{ "chapter": 13,
  "verses": [ { "v": 1,
                "versions": { "sankar": { "a": "Sri Shankaracharya", "tr": "", "cm": "…" } } } ] }
```

Only `v` and `versions` exist. The verse screen merges this with the language bundle at render
time, so the ten Sanskrit commentaries appear in an expandable section whichever language is
selected.

## 4. The index

`data/index.json` is the only file the app reads before it knows anything else.

```json
{
  "chapters": [
    { "n": 1, "verses": 48, "name": "अर्जुनविषादयोग",
      "translation": "Arjuna Visada Yoga",
      "meaning": { "en": "Arjuna's Dilemma", "hi": "अर्जुन विषाद योग", "od": "ଅର୍ଜୁନଙ୍କ ଦ୍ୱନ୍ଦ୍ୱ" } }
  ],
  "versions": {
    "en": [ { "key": "siva", "author": "Swami Sivananda" } ],
    "hi": [ { "key": "rams", "author": "Swami Ramsukhdas" } ],
    "od": [ { "key": "rams", "author": "ସ୍ୱାମୀ ରାମସୁଖଦାସ" } ],
    "sa": [ { "key": "sankar", "author": "Sri Shankaracharya" } ]
  }
}
```

Two jobs:

1. The chapter list renders from it without opening any chapter file.
2. The commentator list is data, not code. The settings screen and the chapter chip row both
   iterate `index.versionsFor(language)`, so adding a commentator is a JSON edit, not a
   code change.

Coverage as shipped:

| Language | Keys | Count |
|---|---|---|
| `en` | siva, purohit, san, adi, gambir, raman, abhinav, sankar, prabhu | 9 |
| `hi` | tej, rams, sankar | 3 |
| `od` | rams | 1 |
| `sa` | madhav, anand, jaya, vallabh, ms, srid, dhan, venkat, puru, neel | 10 |

Note `sankar` (Shankaracharya) appears in both `en` and `hi`: he has both an English
translation and a Hindi one in the source, so the same key carries different text per bundle.

## 5. The numbering invariant

The upstream dataset contains **719 verse records** against the canonical 700. The extra
record in each chapter is the closing colophon:

```
ॐ तत्सदिति श्रीमद्भगवद्गीतासूपनिषत्सु ब्रह्मविद्यायां योगशास्त्रे …
```

Colophons have no translation in the source and no recitation, so they render as Sanskrit only.

The relationship is exact:

> every chapter holds exactly `canonical_count + 1` records, and the last one is a colophon

Worked example, chapter 1:

| | App bundle | Canonical / audio |
|---|---|---|
| Verses | 1 … 47 **+ 48** | 1 … 47 |
| Record 48 | colophon, no translation | no recording exists |

This is why the audio build can map `audio/1/47.mp3` to verse `1.47` with **no offset
anywhere**. `tools/build_audio_assets.py` asserts the invariant before copying a single file
and exits non-zero if it ever breaks — deliberately, so a different source dataset fails the
build instead of silently misaligning every chant by one.

Per-chapter counts, app bundle vs canonical:

| Ch | App | Canon | Ch | App | Canon | Ch | App | Canon |
|---|---|---|---|---|---|---|---|---|
| 1 | 48 | 47 | 7 | 31 | 30 | 13 | 36 | 35 |
| 2 | 73 | 72 | 8 | 29 | 28 | 14 | 28 | 27 |
| 3 | 44 | 43 | 9 | 35 | 34 | 15 | 21 | 20 |
| 4 | 43 | 42 | 10 | 43 | 42 | 16 | 25 | 24 |
| 5 | 30 | 29 | 11 | 56 | 55 | 17 | 29 | 28 |
| 6 | 48 | 47 | 12 | 21 | 20 | 18 | 79 | 78 |

Chapter 13 uses the recension that includes the extra 13.1 (*prakṛtiṃ puruṣaṃ caiva…*,
Arjuna's question), which is why its canonical count is 35 rather than 34.

## 6. How a verse renders

For verse 2.47 with the reader on Hindi and Ramsukhdas selected:

1. `AppUiState.verse(47)` returns the `VerseDoc` from the loaded `ChapterDoc`.
2. `slok` and `translit` render as-is — identical in every language.
3. `activeVersionKey()` resolves to `rams`; `versions["rams"]` supplies `tr` and `cm`.
4. `sanskritVerses[47]` supplies the ten Sanskrit commentaries for the collapsible section.
5. `audioFor(2, 47)` returns `audio/2/47.mp3`, so the play button appears.

If the selected commentator has no entry for that verse — Prabhupada on a colophon, for
example — the translation card shows the localised "no commentary in this version" note
rather than an empty box or a fallback into another language.

## 7. Regenerating the text bundles

`tools/normalize.py` reads the upstream repository and writes `data/{en,hi,sa}`. It does four
things beyond copying:

1. **Strips footnote markers** such as `(टिप्पणी प0 1.2)` that the Hindi source embeds inline.
2. **Strips verse prefixes** such as `।।2.47।।` from the Hindi fields.
3. **Removes the filler** `"Swami Sivananda did not comment on this sloka"`, which the source
   uses in place of text. Removing it is what lets the app show a localised note instead of
   an English sentence sitting inside Hindi content.
4. **Normalises whitespace** and drops duplicate `(chapter, verse)` records, keeping the
   first.

`tools/assemble_odia.py` builds `data/od/`. Besides assembling translated batches it
normalises stray Devanagari that leaked into the machine output — Devanagari and Odia share
the same block layout, so a `+0x200` codepoint offset maps them one to one. It also repairs a
handful of Latin fragments the translator left behind (`tatt୍ୱ` → `ତତ୍ତ୍ୱ`).

## 8. Validation

There is no schema validator in the build, because the app is the validator: every field has
a default in the `@Serializable` model, so a missing key degrades to an empty string rather
than a crash. The two things that *are* checked at build time are the numbering invariant
(above) and the audio corpus (sizes and MP3 magic bytes, see
[Recitation Audio](Recitation-Audio.md)).

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
