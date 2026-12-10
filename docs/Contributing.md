# Contributing

## 1. House rules

1. **The corpus is data, not code.** Change content by regenerating JSON with the scripts in
   `tools/`, never by hand-editing files under `assets/data`.
2. **Never break the numbering invariant.** Every chapter must hold exactly
   `canonical_count + 1` records and the last must be a colophon. The audio build fails if that
   stops being true — that failure is the feature.
3. **Do not commit the audio.** It is 116 MB and regenerable in minutes.
4. **Keep the app offline.** No `INTERNET` permission, no runtime downloads. A feature that
   needs the network needs a design discussion first, because offline is the product.
5. **One source of truth for UI state.** Screens read `AppUiState` and call ViewModel
   functions. Nothing else holds mutable screen state.

## 2. Getting set up

```bash
git clone https://github.com/crazy-crazy-0/Gita-Reader.git
cd Gita-Reader
python3 tools/fetch_audio.py 600
python3 tools/build_audio_assets.py
./gradlew :app:assembleDebug
```

Requirements: JDK 17, Android SDK platform 36, build-tools 36.0.0.

Skipping the two Python steps gives you a working but silent app, which is fine for UI work.

## 3. Adding a language

The app supports English, Hindi and Odia. To add a fourth:

**Step 1 — the enum.** In `data/Models.kt`:

```kotlin
enum class Language(val key: String, val label: String, val nativeLabel: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    ODIA("od", "Odia", "ଓଡ଼ିଆ"),
    TAMIL("ta", "Tamil", "தமிழ்");   // add here
}
```

**Step 2 — interface strings.** In `ui/Strings.kt`, add a field-complete instance and a branch
in `stringsFor()`. The compiler will tell you if you miss a field, because `Strings` is a data
class with no defaults.

**Step 3 — the bundle.** Produce `assets/data/ta/chapter_1..18.json` in the schema described in
[Data and Assets](Data-and-Assets.md#2-chapter-document).

**Step 4 — the registry.** Add `versions.ta` to `assets/data/index.json` listing that
language's commentators.

**Step 5 — nothing else.** The language picker iterates `Language.entries`, the commentator
list comes from the registry, and the chapter list reads `meaning["ta"]`. No screen needs
changing.

## 4. Adding a commentator

1. Normalise their text into the bundle for the language they write in. `tools/normalize.py`
   is the template; it strips footnote markers, verse prefixes and filler sentences.
2. Add an entry to `versions.<lang>` in `index.json` with a stable `key` (short, lowercase,
   used only internally) and a display `author` name.
3. Populate `cm` if they wrote commentary; leave it `""` if they only translate, and the verse
   screen will omit the commentary card for them.

The same key can appear in more than one language bundle — `sankar` (Shankaracharya) carries
English text in `en` and Hindi text in `hi`.

## 5. Regenerating the Odia layer

Translation is a long-running external step, so it is batched:

```mermaid
flowchart LR
    A[normalize.py] -->|emits data/en,hi,sa + jobs.json| B[mkbatch.py]
    B -->|~11k-char batches with c.v keys| C[translator]
    C --> D[ingest.py]
    D -->|validates every key returned| E[assemble_odia.py]
    E --> F[data/od/]
```

`ingest.py` is the load-bearing one. It splits the returned text on the `[c.v]` markers and
**fails loudly if any key is missing, duplicated or unexpected**. Without it, a truncated
translation would silently shift one verse's text onto another and the error would be invisible
in review.

## 6. Code conventions

- Kotlin only, no Java sources.
- State classes are immutable `data class`es; mutation happens through `copy()` on the flow.
- Suspend functions for anything that touches IO; no blocking calls on the main thread.
- Every user-visible string comes from `LocalStrings.current`, never a hardcoded literal.
- Compose functions are small and take state plus lambdas; no ViewModel reference is passed
  into a screen.
- Comment the *why* for anything non-obvious. The existing code comments explain decisions
  (why `REPEAT_MODE_ONE`, why `noCompress`, why the numbering assertion), not mechanics.

## 7. Testing

There is no unit test suite yet. What guards correctness today:

| Guard | What it catches |
|---|---|
| `build_audio_assets.py` alignment assertion | a source dataset whose numbering shifted |
| `fetch_audio.py` size and magic-byte checks | truncated or error-page downloads |
| `./gradlew :app:assembleDebug` | compilation, resource and manifest errors |
| The CI workflow | the whole pipeline on a clean machine |

**The highest-value test to add first** is a JVM unit test over `AppUiState` helpers
(`activeVersionKey`, `audioFor`, `verse`) and over `PlaybackController` transitions with a fake
player. Both are pure logic with no Android dependency beyond the player interface.

## 8. Pull request checklist

- [ ] `./gradlew :app:assembleDebug` succeeds with no new warnings
- [ ] If data changed: `python3 tools/build_audio_assets.py` still prints
      `alignment ok`
- [ ] No `INTERNET` permission added
- [ ] New UI strings exist in all three `Strings` instances
- [ ] `versionCode` and `versionName` bumped if this is a release-worthy change
- [ ] The PR description says which chapter and verse you checked, and in which language

## 9. Reporting a problem

Include:

- chapter and verse (e.g. 2.47)
- language, and which commentator is selected
- what you expected versus what happened
- for audio issues, whether the app was in the foreground

Data problems (wrong text, missing translation) are usually upstream, but they are worth
reporting here too — if enough are reported, a corrected bundle can ship.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
