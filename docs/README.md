# Documentation

Detailed notes for the Gita Reader app. Start with the README at the repository root for the
short version.

| Page | What is in it |
|---|---|
| [Architecture](01-architecture.md) | MVVM and unidirectional data flow, the dependency graph, why there is no Hilt or Room, caching, playback ownership |
| [Data and assets](02-data-and-assets.md) | Asset layout, the chapter JSON schema, the version registry, the 719-vs-700 numbering rule, how to regenerate the text bundles |
| [Recitation audio](03-audio-recitation.md) | Where the 701 recordings come from, licensing, why they are not committed, the manifest, playback behaviour table, size trade-offs |
| [Build and release](04-build-and-release.md) | Pinned toolchain, why the AndroidX versions are held back, local build, the CI workflow step by step, signing and versioning |
| [Data quality](05-data-quality.md) | OCR damage in the English source, the Odia machine-translation caveat, known edge cases, what was and was not verified |
| [Contributing](06-contributing.md) | How to add a language, a commentator or a chapter; house rules for the data pipeline |

## At a glance

- **Kotlin + Jetpack Compose**, single Activity, MVVM with `StateFlow`, hand-rolled DI.
- **18 chapters × 3 languages**, 22 commentators from the upstream dataset, 10 of them
  Sanskrit-only and shown in every language.
- **701 bundled Sanskrit recitations**, fully offline, no network permission.
- **CI** builds an APK on every push to `main` and publishes it as a GitHub Release.

## The one-paragraph summary

The app is a read-only reader over a fixed corpus. Nothing is fetched at runtime, so the
interesting engineering is in how the corpus is shaped and how language switching stays
consistent: interface strings, chapter names and summaries, the list of commentators, the
verse translation and the commentary all change together, while the Sanskrit shloka and its
recitation deliberately do not — they are the verse itself, not a translation of it.
