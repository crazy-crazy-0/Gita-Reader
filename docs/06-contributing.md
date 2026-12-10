# Contributing

## House rules

1. **The corpus is data, not code.** Changing content means regenerating JSON with the
   scripts in `tools/`, not hand-editing files under `assets/data`.
2. **Never break the numbering invariant.** Every chapter must hold exactly
   `canonical_count + 1` records and the last must be a colophon. `tools/build_audio_assets.py`
   fails the build if that stops being true — that failure is the point.
3. **Do not commit the audio.** It is 116 MB and regenerable.
4. **Keep the app offline.** No `INTERNET` permission, no runtime downloads. If a feature
   needs the network, it needs a design discussion first.

## Adding a language

The app currently supports English, Hindi and Odia. To add another:

1. Add the language to `Language` in `data/Models.kt` with its key, English label and native
   label.
2. Add the interface strings — a `Strings(...)` instance in `ui/Strings.kt` and a branch in
   `stringsFor()`.
3. Produce `assets/data/<key>/chapter_1..18.json` in the schema described in
   [Data and assets](02-data-and-assets.md).
4. Add the language's commentators to `versions` in `assets/data/index.json`.
5. Nothing else. The language picker iterates `Language.entries`, the version list comes from
   the registry, and the chapter list reads `meaning[<key>]`.

## Adding a commentator

1. Normalise their text into the bundle for the language they write in, using
   `tools/normalize.py` as the template.
2. Add an entry to `versions.<lang>` in `index.json` with a stable `key` and a display name.
3. If they have commentary, populate `cm`; if they only translate, leave `cm` empty and the
   verse screen will skip the commentary card for them.

## Regenerating the Odia layer

The Odia bundle is built in two stages, because translation is a long-running external step:

```
tools/normalize.py       emits data/{en,hi,sa} and the translation jobs
tools/mkbatch.py         splits a job into ~11k-character batches with [c.v] keys
tools/ingest.py          validates that a batch came back with every key, then stores it
tools/assemble_odia.py   builds data/od/ from the ingested batches
```

`ingest.py` is the important one: it fails loudly if a batch loses or reorders a key, so a
truncated translation can never silently shift one verse's text onto another.

## Testing

There is no test suite yet. What exists instead:

- `tools/build_audio_assets.py` asserts the chapter/verse invariant on every CI run.
- The audio fetch verifies every file against upstream sizes and MP3 magic bytes.
- `./gradlew :app:assembleDebug` is the compile gate.

The highest-value test to add first would be a JVM unit test around `AppUiState` helpers and
`PlaybackController` state transitions with a fake player.

## Reporting a problem

Include the chapter and verse, the language, the version (commentator) selected, and what you
expected. For playback issues, say whether the app was in the foreground.
