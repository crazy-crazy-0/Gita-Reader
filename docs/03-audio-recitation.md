# Recitation audio

Every verse can be played as Sanskrit chanting. No explanation is spoken — the recording is
the shloka alone, repeated for as long as the verse page stays open.

## Source and licence

| | |
|---|---|
| Source | [`gita/gita`](https://github.com/gita/gita), `data/verse_recitation/{chapter}/{verse}.mp3` |
| Files | 701, one per verse |
| Format | MP3, 32 kbps, 22.05 kHz, mono |
| Total | ~116 MB, average 165 KB per verse |
| Licence | Unlicense — public-domain dedication |

Per-chapter counts: 47, 72, 43, 42, 29, 47, 30, 28, 34, 42, 55, 20, 35, 27, 20, 24, 28, 78.

> **Licence caution.** The repository's `LICENSE` is a clean public-domain dedication, but
> its README does not name the reciter, and these are performances by somebody. Confirm the
> recordings were the uploader's to dedicate before shipping commercially.

## Why the audio is not committed

116 MB would enter git history permanently and slow every clone. Instead the repository
holds the two scripts that fetch and stage it, and CI runs them before assembling.

```
tools/fetch_audio.py         downloads build/audio-src/<c>/<v>.mp3, resumable, verifies
                             every file against the upstream sizes and MP3 magic bytes
tools/build_audio_assets.py  asserts the numbering alignment, copies into
                             app/src/main/assets/audio/, writes manifest.json
```

Both are repo-relative, so they behave identically on a laptop and on a runner:

```bash
python3 tools/fetch_audio.py 600   # exits 0 only when all 701 are present
python3 tools/build_audio_assets.py
./gradlew :app:assembleDebug
```

`fetch_audio.py` takes a time budget in seconds and exits non-zero if the corpus is
incomplete, which lets the workflow retry a partial download rather than build a half-silent
app.

## Numbering

Audio `c/v.mp3` maps to verse `c.v` with **no offset anywhere**, because the extra record in
each chapter is the colophon, which has no recitation. The build script verifies this
relationship rather than trusting it:

```
alignment ok: every chapter = canonical count + 1 colophon
copied 701 files, 115.6 MB
manifest entries: 701
```

## Manifest

```json
{ "count": 701, "files": { "1.1": "audio/1/1.mp3", "18.78": "audio/18/78.mp3" } }
```

Keyed by `"chapter.verse"`. It is loaded once at startup (17 KB) so the verse screen can
decide whether to show a play button without touching the filesystem.

## Playback behaviour

Implemented in `PlaybackController` on Media3 ExoPlayer 1.11.1.

| Situation | Behaviour |
|---|---|
| Tap **Listen to the shloka** | starts the verse; button becomes Pause, a progress bar fills in |
| Verse finishes | repeats, using `REPEAT_MODE_ONE` |
| Leave the page (next verse, back to chapter, system back) | **stops** — a `DisposableEffect` on the verse route tears it down |
| Come back to a verse | silent until you tap Listen |
| App goes to background | stops (`onStop`) — there is no foreground service yet |
| Headphones unplugged | pauses (`setHandleAudioBecomingNoisy`) |
| Phone call / another app takes audio focus | pauses or ducks, handled by ExoPlayer |
| Switch language | keeps playing — the recitation is language independent, like the shloka text |

The chapter list shows a small note glyph beside the verse that is currently playing, driven
from the same `StateFlow`, so the two screens can never disagree.

## Size impact

The debug APK is ~141 MB, of which ~116 MB is audio. MP3s are stored uncompressed
(`androidResources { noCompress += "mp3" }`) because re-compressing already-compressed audio
only costs build time.

If that is too large, the options are, in order of effort:

1. Ship chapters 1–2 in the APK and download the rest on demand.
2. Ship per-chapter packs.
3. Re-encode to Opus — these files are already 32 kbps, so expect roughly a 30 % saving, not
   a dramatic one.
