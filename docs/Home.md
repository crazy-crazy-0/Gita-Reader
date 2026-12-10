# Gita Reader

An offline Bhagavad Gita reader for Android, written in Kotlin with Jetpack Compose.

Every verse, translation, commentary and Sanskrit recitation is bundled on the device. The
app declares **no network permission at all** — not "works offline", but physically incapable
of reaching the internet.

---

## What the app does

| | |
|---|---|
| Chapters | 18 |
| Verse records | 719 (the canonical 700 plus colophons and the 13.1 recension) |
| Commentators | 22, from the source dataset |
| Reading languages | English, Hindi, Odia |
| Sanskrit recitations | 701 recordings, ~116 MB, bundled |
| Minimum Android | 8.0 (API 24), target 36 |
| APK size | ~141 MB (debug) |

### The central idea: one switch, everything changes

Choosing a language changes the interface, the chapter names and summaries, **the list of
commentators**, the verse translation and the commentary — all at once, with no restart.

What deliberately does *not* change is the Sanskrit shloka and its recitation. They are the
verse itself, not a translation of it, so switching to Hindi leaves the Devanagari and the
chant untouched. That distinction runs through the whole data model and is the reason the
audio lives outside the language bundles.

### Coverage is uneven, because the source is uneven

| Language | Verse translations | Commentary | Notes |
|---|---|---|---|
| English | 9 versions | 2 | Source text carries OCR damage — see [Data Quality](Data-Quality.md) |
| Hindi | 3 versions | 2 | The cleanest text in the dataset |
| Odia | 1 version | none | Machine translated from Hindi; a draft, not scripture |
| Sanskrit | — | 10 classical commentaries | Shown in *every* language, since Sanskrit does not translate |

---

## The screens

```
Chapter list ──► Chapter ──► Verse detail
     │              │             │
     ├── Bookmarks  │             └── play / pause the shloka
     └── Settings ──┘
```

- **Chapter list** — 18 chapters with their localised meaning, the Sanskrit name, the
  transliterated title, the verse count, and a "Continue reading" card.
- **Chapter** — the chapter summary, a horizontal row of commentator chips, and every verse
  in order. A small note glyph marks the verse currently playing.
- **Verse detail** — the shloka in Devanagari, roman transliteration, the speaker, the
  selected commentator's translation, their commentary if they wrote one, a collapsible
  section with all ten Sanskrit commentaries, a bookmark button, a play button with a
  progress bar, and previous/next navigation.
- **Settings** — language, commentator per language, text size 80–180 %, dark theme, and the
  notes about the data.
- **Bookmarks** — saved verses with a text preview.

---

## Installing

Every push to `main` builds an APK and publishes it as a release:

**https://github.com/crazy-crazy-0/Gita-Reader/releases**

Download the newest `GitaReader-<version>.apk`, copy it to the phone, and allow installs from
unknown sources when prompted.

> These are **debug-signed** builds. They install and run normally, but they are not signed
> for store distribution. See [Build and Release](Build-and-Release.md#signing) for what a
> store-bound build would need.

---

## Documentation map

| Page | What you will find |
|---|---|
| [Architecture](Architecture.md) | Layers, every class and its responsibility, request lifecycles, threading, caching, why there is no Hilt or Room |
| [Data and Assets](Data-and-Assets.md) | Complete JSON schema field by field, the version registry, the numbering invariant with a worked example, bundle sizes |
| [User Interface](User-Interface.md) | Screen by screen, the navigation graph, state rendering rules, theming and text scaling |
| [Recitation Audio](Recitation-Audio.md) | Corpus, licensing, the fetch pipeline, `PlaybackController` internals and its state machine |
| [Build and Release](Build-and-Release.md) | Toolchain with reasons, Gradle configuration explained, the CI workflow annotated, versioning policy |
| [Data Quality](Data-Quality.md) | OCR damage with examples, the Odia caveat, the bugs found and fixed, what remains unverified |
| [Contributing](Contributing.md) | Adding a language or commentator, regenerating the Odia layer, code conventions, PR checklist |
| [Troubleshooting](Troubleshooting.md) | Every build error encountered, with its cause and fix |
| [Roadmap](Roadmap.md) | What is deliberately missing and what should come next |

---

## Source and licences

- **Text, translations, commentaries** — [vedicscriptures/bhagavad-gita](https://github.com/vedicscriptures/bhagavad-gita), MIT. Each translator and commentator retains their own rights; this project redistributes their work unmodified apart from whitespace and footnote cleanup.
- **Recitations** — [gita/gita](https://github.com/gita/gita), Unlicense. The reciter is not named in that repository; confirm provenance before any commercial release.
- **App code** — this repository.

The Gita itself is public domain; the translations and the performances are not necessarily so.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
