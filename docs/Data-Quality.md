# Data Quality

These are properties of the upstream data, not bugs in the app. They are documented so nobody
re-discovers them the hard way, and so any future contributor knows which "mistakes" are
inherited.

## 1. OCR damage in the English fields

The English translations and commentaries in `vedicscriptures/bhagavad-gita` were captured
through OCR, and the letters **"qu" are systematically dropped**:

| Appears as | Should be | Example sentence |
|---|---|---|
| `ality` | quality | "remain in the ality of Sattva" |
| `coner` / `conered` | conquer / conquered | "who have conered the sleep" |
| `eal` | equal | "heroes, eal in battle to Bhima" |
| `ickly` | quickly | |
| `estions` | questions | |
| `acisition` | acquisition | "freed from acisition and preservation" |
| `ï1thatï1` | that | OCR artefact with stray glyphs |

Roughly **5–20 % of verses per English author** are affected. Measured rates:

| Field | Affected verses |
|---|---|
| `prabhu.ec` (Prabhupada commentary) | ~43 % |
| `sankar.et` (Shankaracharya) | ~21 % |
| `siva.ec` (Sivananda commentary) | ~18 % |
| `raman.et` | ~16 % |
| `prabhu.et` | ~9 % |
| `abhinav`, `adi`, `gambir`, `purohit`, `siva.et` | 5–6 % |
| `san.et` | ~3 % |
| **all Hindi fields** | **0 %** |

### Why the Odia layer came from Hindi

This is the direct consequence. Translating corrupted English into a third language would
have propagated the damage and made it harder to spot. Hindi is clean, so the Odia layer was
machine translated from Swami Ramsukhdas's Hindi verse meaning.

### Why it is not auto-fixed

A rule-based repair is tempting and wrong. The damage is not reversible by pattern:

- `eal` could be *equal* or *real*
- `eality` could be *equality* or *reality*
- `coner` could be *conquer* or *corner*

Any automated pass would silently change meaning in a scripture. The safe route is a
dictionary-backed pass with human review, verse by verse, and that is a data project of its
own. The app ships the text as-is and this page documents it, rather than pretending it is
clean.

## 2. 719 records against the canonical 700

The dataset has one extra record per chapter: the closing colophon
(`ॐ तत्सदिति श्रीमद्भगवद्गीतासूपनिषत्सु…`). Colophons have no translation and no recitation, so
they render as Sanskrit only, with the localised "no commentary in this version" note.

The relationship is exact — `canonical + 1`, last record is a colophon — and the audio build
depends on it. See [Data and Assets](Data-and-Assets.md#5-the-numbering-invariant).

## 3. The Odia layer is machine translated

The upstream repository contains **no Odia text at all**. The Odia bundle was produced by
machine translation from Hindi, then assembled by `tools/assemble_odia.py`.

| Property | Value |
|---|---|
| Source language | Hindi (Ramsukhdas verse meaning) |
| Coverage | 699 of 719 records |
| Missing | 20 records that have no Ramsukhdas Hindi text (mostly colophons) |
| Commentary | **none** |
| Human review | **none** |

### Why there is no Odia commentary

The English and Hindi commentary in the source totals roughly 9.6 million characters. Machine
translating that into Odia in one pass was out of scope, and shipping a partial commentary
(only some verses with commentary) would be worse than shipping none.

Rather than fall back to English commentary in Odia mode — which would break the promise that
a language switch changes everything — the app shows a localised note:

> ଏହି ସଂସ୍କରଣରେ ଏହି ଶ୍ଳୋକର ଟୀକା ଉପଲବ୍ଧ ନାହିଁ।

An honest gap beats a silent mix of languages.

### Quality caveat

The output reads as competent Odia but has not been reviewed by a native speaker. Known
artefacts that were repaired mechanically:

- Devanagari characters leaking into the output — repaired by a `+0x200` codepoint shift,
  which is valid because the two scripts share block layout.
- A few Latin fragments such as `tatt୍ୱ` — replaced with `ତତ୍ତ୍ୱ`.

Treat it as a draft. A competent editor should read it before release.

## 4. Quirks in the source

- **Merged verse ranges.** Ramsukhdas's Hindi merges some ranges, so 1.4, 1.5 and 1.6 carry
  identical text. Faithful to the source; not deduplicated.
- **Chapter 13 recension.** The bundle follows the version that includes the extra 13.1
  (*prakṛtiṃ puruṣaṃ caiva…*, Arjuna's question), so the canonical count for chapter 13 is 35
  rather than 34. Some recensions omit it and print 34.
- **Prabhupada covers 700 verses.** His entry is simply absent from the colophon records.
- **Filler text.** The source uses sentences like "Swami Sivananda did not comment on this
  sloka" in place of content. These are stripped at build time so the app can show a localised
  note instead of an English sentence sitting inside Hindi content.

## 5. Bugs found and fixed

Worth recording, because both were user-visible and both came from plausible-looking code.

### The verse restarted itself forever

Original ended-state handling:

```kotlin
if (playbackState == Player.STATE_ENDED) {
    player?.seekTo(0L)                       // rewind…
    _state.update { it.copy(isPlaying = false) }
}
```

`playWhenReady` was still true, so seeking to zero immediately began playing again. The shloka
looped forever, unintentionally.

Fix: looping is now explicit via `REPEAT_MODE_ONE`, and the ended branch pauses before
rewinding so a stray seek can never restart playback.

### Audio kept playing after leaving the page

The player lives at application scope so it survives navigation — but nothing was responsible
for stopping it. It kept chanting after the reader left the verse, the chapter, or anything
else.

Fix: a `DisposableEffect` on the verse route stops playback when that screen is disposed,
which covers every exit route including the system back gesture. Backgrounding the app was
already handled by `onStop()`.

## 6. Known limitations

- **Rotation stops playback**, because the Activity is recreated and the verse screen is
  disposed. Consistent with "leaving the page", but not what every reader expects.
- **No background audio** — no foreground service.
- **No test suite.** The build-time assertions (numbering, audio integrity) are the safety
  net; there are no unit tests.
- **No instrumentation testing** — the app has not been driven on a device by an automated
  suite.

## 7. What was verified, and what was not

**Verified by running things:**

- Gradle dependency resolution and AAR metadata checks
- Resource compilation and manifest merge
- Kotlin compilation: zero errors, one deprecation warning about the Kotlin Android plugin
- APK assembly and packaging
- The full CI pipeline, including a cold 701-file audio fetch, the alignment assertion, and
  release publication
- Every asset JSON file parsed and schema-checked against the Kotlin models
- All 701 audio files byte-identical in size to the upstream git tree

**Not verified:**

- The app running on a physical device or emulator. Every screen and every playback rule was
  reasoned about and compiled, not tapped through.
- iOS, obviously.
- Behaviour on API 24–25 devices specifically (the legacy launcher icons exist, but the app
  was not run there).

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
