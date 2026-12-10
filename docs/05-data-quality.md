# Data quality and known issues

These are properties of the upstream data, not bugs introduced by the app. They are
documented so nobody re-discovers them the hard way.

## 1. OCR damage in the English fields

The English translations and commentaries in `vedicscriptures/bhagavad-gita` were captured
through OCR and the letters **"qu" are frequently dropped**:

| Appears as | Should be |
|---|---|
| `ality` | quality |
| `coner` | conquer |
| `eal` | equal |
| `ickly` | quickly |
| `estions` | questions |
| `ï1thatï1` | that |

Roughly 5–20 % of verses per English author are affected. Prabhupada's commentary is the
worst at about 43 %.

**The Hindi fields are clean.** That is why the Odia layer was translated from Hindi rather
than English: translating corrupted English would have propagated the damage into a third
language.

The app ships the English text as-is. Fixing it is a data job, not a code job, and any
automated repair ("ality" → "quality") risks changing meaning — `eal` could be *equal* or
*real*, `eality` could be *equality* or *reality*. A dictionary-backed pass with human review
is the only safe route.

## 2. 719 records against the canonical 700

The dataset has one extra record per chapter: the closing colophon
(`ॐ तत्सदिति श्रीमद्भगवद्गीतासूपनिषत्सु…`). Colophons have no translation and no recitation,
so they render as Sanskrit only. See [Data and assets](02-data-and-assets.md) for how the
build depends on this being exactly true.

## 3. The Odia layer is machine translated

The upstream repository contains **no Odia text at all**. The Odia bundle was produced by
machine translation from Swami Ramsukhdas's Hindi verse meaning, then assembled by
`tools/assemble_odia.py`.

What that means in practice:

- It covers 699 of 719 verses; 20 verses have no Ramsukhdas Hindi text to translate from.
- **There is no Odia commentary.** Rather than silently showing English commentary in Odia
  mode, the app shows a localised "no commentary in this version" note. A language switch
  that leaves half the screen in another language would be worse than an honest gap.
- It has not been reviewed by an Odia speaker. Treat it as a draft, not as scripture.

A competent editor should read it before release.

## 4. Small things in the source

- Some verses repeat text because the source merges verse ranges (e.g. 1.4, 1.5 and 1.6
  share one Ramsukhdas meaning).
- Chapter 13 follows the recension that includes the extra 13.1, so the canonical count for
  that chapter is 35 rather than 34.
- `prabhu` (Prabhupada) covers 700 verses; the colophons are absent there, which is handled
  by the per-verse `versions` map simply not containing that key.

## 5. Playback edge cases

- Rotating the device recreates the Activity, which disposes the verse screen and therefore
  stops playback. This is consistent with "leaving the page" but is not what every reader
  expects. Keeping the player alive across configuration changes is a one-line change.
- Audio does not survive the app going to the background. That needs a `MediaSessionService`
  and the associated permissions (`POST_NOTIFICATIONS` on API 33+,
  `FOREGROUND_SERVICE_MEDIA_PLAYBACK` on API 34+).

## 6. What was verified, and what was not

Verified by running the build: dependency resolution, AAR metadata checks, resource
compilation, manifest merge, Kotlin compilation (zero errors), APK assembly, and the full CI
pipeline including the 701-file audio fetch.

Not verified: the app running on a physical device. Every screen and every playback rule was
checked by reading the code and by building, not by tapping through it.
