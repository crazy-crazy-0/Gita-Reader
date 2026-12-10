# Recitation Audio

Every verse can be played as Sanskrit chanting. No explanation is spoken — the recording is
the shloka alone, and it repeats for as long as the verse page stays open.

## 1. The corpus

| | |
|---|---|
| Source | [`gita/gita`](https://github.com/gita/gita), `data/verse_recitation/{chapter}/{verse}.mp3` |
| Files | 701, exactly one per canonical verse |
| Format | MP3, 32 kbps, 22.05 kHz, mono |
| Total | ~116 MB, average 165 KB |
| Duration | ~30–40 s per verse (the verse is chanted more than once per file) |
| Licence | Unlicense — public-domain dedication |

Per-chapter file counts: 47, 72, 43, 42, 29, 47, 30, 28, 34, 42, 55, 20, 35, 27, 20, 24, 28, 78.

Every file was verified against the upstream git tree by size, and the first bytes checked
for an MP3 header (`ID3`, `0xFFFB`, `0xFFF3`, `0xFFFA`) so an HTML error page can never be
mistaken for audio.

> ### Licence caution
> The repository's `LICENSE` is a clean public-domain dedication, but its README does not name
> the reciter, and these are performances by somebody. Confirm the recordings were the
> uploader's to dedicate before any commercial release. For personal use this is a non-issue.

## 2. Why the audio is not committed

116 MB would enter git history permanently, slowing every clone and every fetch. Instead the
repository holds the two scripts that produce it, and CI runs them before assembling.

```
tools/fetch_audio.py          downloads → build/audio-src/<c>/<v>.mp3
tools/build_audio_assets.py   verifies numbering → copies to app/src/main/assets/audio/
```

Both are git-ignored outputs:

```gitignore
build/audio-src/
build/audio-tree.json
app/src/main/assets/audio/
```

### `fetch_audio.py`

```
python3 tools/fetch_audio.py [budget_seconds]     # default 240
```

- Twelve parallel downloads, three attempts each with backoff.
- Skips files already present **and the right size**, so it is resumable across runs.
- Compares each download to the size recorded in the upstream git tree; a mismatch is
  treated as a failure, not a success.
- Stops itself after the time budget so it can never overrun a CI step.
- **Exit code 0 only when all 701 are present.** Anything less exits 1, which is what lets
  the workflow retry instead of building a half-silent app.
- Progress is printed as `downloaded this run: N, failed: M, total on disk: K/701`.

### `build_audio_assets.py`

```
python3 tools/build_audio_assets.py
```

1. Reads `assets/data/en/chapter_N.json` for all 18 chapters.
2. Asserts every chapter has exactly `canonical + 1` records and the last is a colophon.
3. Asserts all 701 source files exist.
4. Copies them into `app/src/main/assets/audio/<chapter>/`.
5. Writes `manifest.json`.

Expected output:

```
alignment ok: every chapter = canonical count + 1 colophon
copied 701 files, 115.6 MB
manifest entries: 701
```

Step 2 is the important one. If someone swaps in a different source dataset where the extra
record is not a colophon, this fails the build rather than silently attaching every chant to
the wrong verse.

## 3. Manifest

```json
{ "count": 701,
  "files": { "1.1": "audio/1/1.mp3", "2.47": "audio/2/47.mp3", "18.78": "audio/18/78.mp3" } }
```

17 KB, loaded once at startup into `AppUiState.audioFiles`. The verse screen asks
`audioFor(chapter, verse)` and gets either a path or null; it never touches the filesystem to
find out whether audio exists.

## 4. `PlaybackController`

One `ExoPlayer`, created lazily on first play, held by `AppContainer` for the process
lifetime. It never touches disk itself — assets are addressed as
`asset:///audio/<chapter>/<verse>.mp3`, which `DefaultDataSource` resolves.

### Setup

```kotlin
val created = ExoPlayer.Builder(appContext).build()
created.setAudioAttributes(
    AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .build(),
    /* handleAudioFocus = */ true,
)
created.setHandleAudioBecomingNoisy(true)   // pause on headphone unplug
created.repeatMode = Player.REPEAT_MODE_ONE // the verse loops while its page is open
created.addListener(listener)
```

`USAGE_MEDIA` + `CONTENT_TYPE_SPEECH` gives the system the right ducking behaviour for spoken
content rather than music.

### State

```kotlin
data class PlaybackState(
    val chapter: Int = 0,
    val verse: Int = 0,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val buffering: Boolean = false
)
```

Helpers: `isActive` (chapter > 0), `matches(c, v)`, `progress` (0..1, clamped, 0 when the
duration is unknown).

The whole of `PlaybackState` is one `StateFlow`. There is no separate "now playing" concept
anywhere else in the app.

### State machine

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Playing: toggle(c,v,path)
    Playing --> Paused: toggle(same verse)
    Paused --> Playing: toggle(same verse)
    Playing --> Playing: toggle(other verse) [setMediaItem + prepare]
    Playing --> Ended: track finishes
    Ended --> Playing: REPEAT_MODE_ONE restarts it
    Playing --> Idle: leave page / app backgrounded (stop)
    Paused --> Idle: leave page
    Idle --> [*]: release
```

### Behaviour rules

| Situation | Behaviour | Mechanism |
|---|---|---|
| Tap Listen | starts the verse, button becomes Pause, progress bar appears | `toggle()` |
| Tap Pause | pauses, keeps the verse loaded | `toggle()` same verse |
| Verse finishes | **repeats** | `REPEAT_MODE_ONE` |
| Leave the page — next verse, back to chapter, system back | **stops** | `DisposableEffect(chapter, verse) { onDispose { stopAudio() } }` |
| Return to a verse | silent until Listen is tapped | state reset by `stop()` |
| App goes to background | stops | `MainActivity.onStop()` |
| Headphones unplugged | pauses | `setHandleAudioBecomingNoisy(true)` |
| Incoming call / another app takes focus | pauses or ducks | ExoPlayer audio focus |
| Switch language mid-play | keeps playing | recitation is language independent |
| Rotate the device | stops (Activity is recreated) | known limitation, see below |

### Why `stop()` and not `pause()` on leave

`pause()` would leave the verse loaded and the position held, so returning to the page would
show a paused player at 00:12 with no obvious meaning. `stop()` clears the media item and
resets `PlaybackState` to defaults, so every visit to a verse starts from a clean, silent
state — which is what a reader expects from a page they just opened.

### The position ticker

While playing, a coroutine on `Dispatchers.Main.immediate` samples `currentPosition` and
`duration` every 250 ms and pushes them into the state. 250 ms is fast enough for a smooth
progress bar and slow enough that it costs nothing. It is cancelled on pause, end and stop.

`duration` is `C.TIME_UNSET` (negative) until the player has prepared, so the ticker only
overwrites `durationMs` when the value is positive — otherwise the bar would reset to zero
mid-playback.

## 5. Size and packaging

- MP3s are stored uncompressed: `androidResources { noCompress += "mp3" }`. Re-compressing
  already-compressed audio only costs build time.
- Debug APK: ~141 MB, of which ~116 MB is audio.
- Debug builds are not byte-reproducible (they embed timestamps), so the CI APK matches the
  local one in size, not in hash.

### If 141 MB is too large

| Option | Saving | Effort |
|---|---|---|
| Bundle chapters 1–2 only, download the rest | ~110 MB | medium — needs a cache dir, a download UI, and network permission |
| Per-chapter packs, downloaded on demand | up to ~110 MB | medium |
| Re-encode to Opus | ~30 % of the audio, so ~35 MB | low, but these files are already 32 kbps so the gain is limited |
| Play Asset Delivery | base APK under the store cap | high, and it is release work |

## 6. Not implemented

- **No foreground service**, so audio stops when the app is backgrounded. Adding a
  `MediaSessionService` would give lock-screen controls and background playback, and needs
  `POST_NOTIFICATIONS` (API 33+) and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (API 34+).
- **No seeking** — the progress bar is read-only.
- **No speed control** — 0.75× is the usual request for memorisation and is a one-line
  `setPlaybackSpeed`.
- **No "play whole chapter" queue** — `REPEAT_MODE_ONE` is deliberate for a single verse, but
  a chapter queue would need `REPEAT_MODE_OFF` plus an `onMediaItemTransition` handler.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
