# Gita Reader — Android app for the `vedicscriptures/bhagavad-gita` dataset

An offline Bhagavad Gita reader in Kotlin + Jetpack Compose. Every verse, translation and
commentary is bundled as an asset, so the app works with no network at all.

Switching language changes **everything at once**: interface, chapter names and summaries,
verse translation, and the commentary list — because each language has its own set of
commentators in the source dataset.

## Documentation

Full documentation is in **[the wiki](https://github.com/crazy-crazy-0/Gita-Reader/wiki)**, mirrored
in [`docs/`](docs/Home.md) so it stays versioned with the code.

| Page | What you will find |
|---|---|
| [Home](docs/Home.md) | Overview, coverage per language, install, licences |
| [User Interface](docs/User-Interface.md) | Screen by screen, navigation graph, state rules, theming, text scaling |
| [Architecture](docs/Architecture.md) | Layers, every class and its responsibility, request lifecycles, threading, why no Hilt or Room |
| [Data and Assets](docs/Data-and-Assets.md) | Full JSON schema, the version registry, the numbering invariant with a worked example |
| [Recitation Audio](docs/Recitation-Audio.md) | Corpus and licensing, the fetch pipeline, `PlaybackController` internals and state machine |
| [Build and Release](docs/Build-and-Release.md) | Toolchain with reasons, Gradle config explained, the CI workflow annotated, versioning |
| [Data Quality](docs/Data-Quality.md) | OCR damage with examples, the Odia caveat, the bugs found and fixed |
| [Contributing](docs/Contributing.md) | Adding a language or commentator, regenerating Odia, conventions, PR checklist |
| [Troubleshooting](docs/Troubleshooting.md) | Every build error encountered, with cause and fix |
| [Roadmap](docs/Roadmap.md) | What is deliberately missing and what should come next |

---

## What is inside

| Layer | Choice |
|---|---|
| UI | Jetpack Compose + Material 3, single activity |
| Architecture | MVVM with unidirectional data flow (`AppViewModel` + `StateFlow<AppUiState>`) |
| DI | Hand-written `AppContainer` (no annotation processor — keeps the build fast and dependency-free) |
| Settings | DataStore Preferences (language, version per language, text size, theme, last read) |
| Bookmarks | JSON file in app-private storage |
| Data | `kotlinx.serialization` over JSON assets, loaded per chapter and cached |
| Network | None. No Retrofit, no INTERNET permission |

Screens: chapter list → chapter (with version picker) → verse detail (shloka, transliteration,
translation, commentary, the ten Sanskrit commentaries, bookmark, previous/next), plus
settings and bookmarks.

## Language coverage

| Language | UI | Chapter name + summary | Verse translation | Commentary |
|---|---|---|---|---|
| English | ✅ | ✅ | 9 versions | 2 versions (Sivananda, Prabhupada) |
| Hindi | ✅ | ✅ | 3 versions (Tejomayananda, Ramsukhdas, Shankaracharya) | 2 versions (Ramsukhdas, Chinmayananda) |
| Odia | ✅ | ✅ | 1 version, 699 of 719 verses | — |
| Sanskrit commentaries | n/a | n/a | — | 10 classical commentaries, shown in every language |

The Sanskrit shloka and its roman transliteration are identical in all three languages —
that is the verse itself, not a translation of it.

**Read this before shipping the Odia option.** The repository contains no Odia text.
The Odia layer in this build was produced by machine translation from Swami Ramsukhdas's
Hindi verse meaning (the cleanest text in the dataset), then assembled by
`tools/assemble_odia.py`. It is a starting point, not a reviewed translation of scripture:
have a competent Odia editor read it before release. Odia has no commentary because
translating the ~9.6 M characters of English + Hindi commentary was out of scope for one
pass; the app handles this by showing a localised "no commentary in this version" note
instead of falling back to another language.

## Shloka recitation (added in 1.1.0)

Tapping **Listen to the shloka** on a verse plays a Sanskrit recitation of that
verse. All 701 recordings are bundled in `assets/audio/<chapter>/<verse>.mp3`
with `assets/audio/manifest.json` mapping `"chapter.verse"` to the asset path,
so playback is fully offline and needs no permission.

- Source: [gita/gita](https://github.com/gita/gita), `data/verse_recitation/`,
  released under the Unlicense (public-domain dedication). 701 files, 32 kbps
  mono MP3, ~116 MB, every file byte-identical to upstream when fetched.
- The recitation is **language independent** — like the shloka text, it does not
  change when the reader switches to Hindi or Odia.
- Numbering: the app's dataset has one extra record per chapter beyond the
  canonical count, and that record is the chapter colophon, which has no
  recitation. So audio `c/v.mp3` maps to verse `c.v` with no offset anywhere.
  `tools/build_audio_assets.py` asserts this before copying anything.
- **Licence caution:** the repository LICENSE is a public-domain dedication, but
  the README does not name the reciter. Confirm the recordings themselves are
  covered before shipping commercially.

A verse repeats while its page is open (`REPEAT_MODE_ONE`), and playback stops the
moment you leave that page - next verse, back to the chapter, or anywhere else - via a
`DisposableEffect` on the verse route. It also stops when the app leaves the foreground.

Playback is `PlaybackController` (Media3 ExoPlayer 1.11.1) held by `AppContainer`,
exposing `StateFlow<PlaybackState>`. It handles audio focus and pauses when
headphones are unplugged. There is no foreground service yet, so audio stops when
the app leaves the foreground; adding a `MediaSessionService` is the next step if
lock-screen controls are wanted.

## Launcher icon

The launcher icon is built from the artwork supplied by the app owner (Krishna and
Arjuna on the chariot). It ships as a full adaptive icon set: `mipmap-anydpi-v26`
adaptive XML for Android 8+ and per-density PNGs (rounded square and circular) for
older launchers. The white background of the source art is blended into the app's
parchment background (#FDF7EE) with a darken pass, so there is no visible white box,
and the AI watermark in the source corner is cropped out.

## Data quality notes

These come from the upstream repository and are reproduced as-is:

- The **English** fields carry OCR damage in a minority of verses — the letters "qu" are
  often dropped, so "quality" appears as "ality" and "conquer" as "coner". About 5–20 % of
  verses per English author are affected; `prabhu.ec` is the worst at ~43 %. The Hindi
  fields are clean.
- The dataset holds 719 verse records against the canonical 700. The extras are chapter
  colophon verses (`ॐ तत्सदिति…`) plus a few duplicate-numbered entries. Colophons have no
  translation in the source, so they show the Sanskrit only.
- 20 verses have no Ramsukhdas Hindi text at all, hence no Odia line for them.

## Build

```bash
# Android Studio: File > Open, then let it sync.
# Command line:
./gradlew :app:assembleDebug
```

Requirements: JDK 17, Android SDK with platform 36 and build-tools 36.0.0.

Versions are pinned in `gradle/libs.versions.toml` and were all checked against Google
Maven / Maven Central when this project was generated:

- AGP 8.13.2, Gradle 8.14.8, Kotlin 2.5.0
- Compose BOM 2026.05.00, navigation-compose 2.9.8, lifecycle 2.9.4,
  activity-compose 1.10.1, core-ktx 1.16.0, datastore 1.1.7
- kotlinx-serialization-json 1.13.0, kotlinx-coroutines 1.11.0

The AndroidX versions are deliberately **not** the newest available: the 2026.11/2026.12
releases of Compose, Navigation and Lifecycle require `compileSdk 37` and AGP 9.1+, which
AGP 8.13 does not support. Moving to AGP 9.x means migrating to its built-in Kotlin support;
that migration is not done here.

`compileSdk`/`targetSdk` 36, `minSdk` 24. Media3 1.11.1 requires `minCompileSdk 36`, which matches.

## Continuous builds

`.github/workflows/android.yml` builds an APK on every push to `main` (and on demand
from the Actions tab) and publishes it as a GitHub Release.

- The 701 recitations are **not committed** — they would add ~116 MB to every clone.
  The workflow runs `tools/fetch_audio.py` (cached between runs by `actions/cache`)
  and `tools/build_audio_assets.py` before assembling.
- The APK is attached to a release tagged `v<version>-b<run number>` and also kept as a
  workflow artifact for 30 days.
- It is a **debug-signed** build: it installs and runs, but it is not signed for store
  distribution. Release signing, AAB output and R8 configuration are the owner's step.

Both scripts are repo-relative and were tested from a clean checkout: the fetch step
downloads all 701 files and exits 0, then the asset builder asserts the chapter/verse
alignment before copying.

## What was and was not verified

Verified by an actual Gradle run: dependency resolution, AAR metadata checks, resource
compilation, manifest merge, and `:app:compileDebugKotlin` — zero errors, one deprecation
warning (`org.jetbrains.kotlin.android` is superseded by AGP 9's built-in Kotlin).

Not verified: the final `dex` + `package` steps and running the app on a device. The build
machine had 2 GB of RAM and `mergeDebugGlobalSynthetics` did not finish. Run
`./gradlew :app:assembleDebug` on a normal workstation, then install the APK.

## Regenerating or extending the data

`tools/` holds the pipeline that produced `app/src/main/assets/data`:

| Script | Purpose |
|---|---|
| `normalize.py` | Reads the upstream repo, strips footnote noise, writes `data/{en,hi,sa}/chapter_N.json` and the translation jobs |
| `mkbatch.py` | Splits a translation job into ~11 k-character batches with stable `[c.v]` keys |
| `ingest.py` | Validates that a batch came back with every key, then stores it |
| `assemble_odia.py` | Builds `data/od/` from the ingested batches and normalises stray Devanagari to Odia script |

To add another Odia version, add the source author to the job list in `normalize.py`, run
the batches through a translator, and re-run `assemble_odia.py`.

## Assets layout

```
app/src/main/assets/data/
  index.json                 chapter list + the version registry per language
  en/chapter_1..18.json      English bundle
  hi/chapter_1..18.json      Hindi bundle
  od/chapter_1..18.json      Odia bundle
  sa/chapter_1..18.json      Sanskrit commentaries (language independent)
```

Each chapter file is
`{chapter, name, translation, transliteration, meaning, summary, verses:[{v, slok, translit, speaker, versions:{<authorKey>:{a,tr,cm}}}]}`.
Total ~30 MB of JSON; the APK stores it compressed.

## Attribution

Dataset: [vedicscriptures/bhagavad-gita](https://github.com/vedicscriptures/bhagavad-gita), MIT licence.
All translations and commentaries belong to their respective authors.
