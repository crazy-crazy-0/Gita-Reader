# Roadmap

What is deliberately missing, why, and what should come next. Ordered by value per unit of
effort, not by ambition.

---

## 1. Known gaps in what exists

These are limitations of the current build rather than features never attempted.

| Gap | Impact | Effort |
|---|---|---|
| No foreground service | audio stops when the app is backgrounded; no lock-screen controls | medium |
| Rotation stops playback | the Activity is recreated, disposing the verse screen | small |
| Odia has no commentary | a third of the app's languages has translation only | large (translation work) |
| Odia is machine translated and unreviewed | cannot be presented as scripture yet | human review |
| English text carries OCR damage | visible typos in a minority of verses | large (data project) |
| No test suite | regressions rely on manual checking | medium |
| APK is 141 MB | heavy to sideload and to update | medium |

---

## 2. Next, in order

### 2.1 A `MediaSessionService`

The single highest-value change. It converts the app from "plays while you look at it" to a
real audio app: playback continues with the screen off, the lock screen shows verse title and
controls, and headphone buttons work.

What it needs:

- `MediaSessionService` with a `MediaSession` wrapping the existing `ExoPlayer`
- `POST_NOTIFICATIONS` (API 33+) and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (API 34+) in the
  manifest
- a notification channel and a `MediaNotification.Provider`
- moving ownership of the player out of `AppContainer` into the service, with the UI binding
  to it

`PlaybackController` was written so this is a replacement of ownership, not a rewrite: the
`PlaybackState` contract and every screen that reads it stay exactly as they are.

### 2.2 Keep playback across rotation

A one-line change: give the player a lifetime that survives configuration change — either hold
it in a `ViewModel` scoped to the Activity, or keep the current application-scope player and
remove the dispose-on-leave for rotation only. The subtlety is that "leaving the page" and
"rotating the page" must be distinguished, which means keying the `DisposableEffect` on
something that survives rotation.

### 2.3 Search

The most requested missing feature and the most obvious use of a 700-verse corpus.

Design: an in-memory index built once from the loaded chapters, matching across the shloka,
the transliteration, the translation and the commentary of the selected language. A new
`search` route, a query field in `AppUiState`, results as verse references.

Cost to watch: loading all 18 chapters to search them is ~30 MB of JSON. Either search only
the current language bundle (5–11 MB) or build a compact index at build time with the same
scripts that produce the bundles.

### 2.4 Verse sharing

Long-press or a share button emitting the shloka plus its translation as text. Cheap, and the
only thing standing between the app and being useful in a group chat.

---

## 3. Data work

### 3.1 Odia commentary

The gap that most affects a third of the app's users. Requires translating the Ramsukhdas and
Chinmayananda commentary into Odia — roughly the same volume as the verse translations already
done, but with far more text.

The pipeline already exists: `mkbatch.py` splits, `ingest.py` validates, `assemble_odia.py`
assembles. It is a matter of running batches and reviewing the output.

### 3.2 Review the Odia translation

Before anything is published widely, a native speaker should read the 699 translated verses.
Known mechanical repairs are documented in [Data Quality](Data-Quality.md#3-the-odia-layer-is-machine-translated);
what needs human judgement is idiom and scriptural register.

### 3.3 Repair the English OCR damage

The largest data task. Approach that would actually be safe:

1. Extract every token in the English fields.
2. Flag tokens absent from a dictionary.
3. Propose candidates by edit distance, filtered by whether reinserting "qu" produces a real
   word.
4. **Review by hand.** Automate the detection, never the decision.

`eal` could be *equal* or *real*; `eality` could be *equality* or *reality*. No rule resolves
that.

---

## 4. Product ideas, not commitments

- **Daily shloka** — one verse per day on the chapter list, deterministic from the date.
- **Reading progress** — verses marked as read, a percentage per chapter.
- **Notes** — the bookmark file already has a place for a text field; a note editor is a small
  step from there.
- **Two-column compare** — show two commentators side by side on one verse. The data model
  already supports it; only the screen is missing.
- **Font choice** — a Devanagari/Odia typeface would improve reading comfort, at the cost of
  a few MB in the APK.
- **Widget** — a home-screen widget showing the daily verse.

---

## 5. Things deliberately not planned

| Not doing | Why |
|---|---|
| Cloud sync, accounts, sign-in | Turns an offline reader into a service. Every one of these needs a backend, a privacy policy, and an ongoing cost. |
| Analytics and telemetry | There is no network permission, and that is the product's strongest guarantee. |
| Ads or in-app purchases | Same reason. |
| Rewriting in Compose Multiplatform for iOS | Interesting, but the corpus and the audio pipeline are the valuable parts, not the UI framework. |
| Migrating to AGP 9 / compileSdk 37 | No user-facing benefit today. Revisit when a dependency genuinely requires it — the migration means adopting AGP's built-in Kotlin support and re-validating every pinned version. |

---

## 6. If you want to help

The most useful contributions, in order:

1. **Read the Odia** and report verses that read badly.
2. **Report data errors** with chapter, verse, language and commentator — enough reports make
   a corrected bundle worth shipping.
3. **Write the first tests** — `AppUiState` helpers and `PlaybackController` transitions are
   pure logic and need no device.
4. **Build the media session** if you have done one before; the plumbing is the fiddly part.

See [Contributing](Contributing.md) for the workflow and the conventions.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
