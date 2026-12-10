# Build and release

## Toolchain

All versions are pinned in `gradle/libs.versions.toml` and were checked against Google Maven
and Maven Central when the project was created.

| Component | Version |
|---|---|
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.14.8 |
| Kotlin | 2.5.0 |
| compileSdk / targetSdk | 36 |
| minSdk | 24 |
| Compose BOM | 2026.05.00 |
| Media3 (ExoPlayer) | 1.11.1 |
| navigation-compose | 2.9.8 |
| lifecycle | 2.9.4 |
| activity-compose | 1.10.1 |
| core-ktx | 1.16.0 |
| datastore-preferences | 1.1.7 |
| kotlinx-serialization-json | 1.13.0 |
| kotlinx-coroutines | 1.11.0 |

### Why the AndroidX versions are not the newest

The 2026.11 / 2026.12 releases of Compose, Navigation and Lifecycle require
`compileSdk 37` and AGP 9.1 or newer. AGP 8.13 does not support either. Moving up means
migrating to AGP 9's built-in Kotlin support, which is a separate piece of work.

Media3 1.11.1 sits exactly on the boundary: its AAR metadata declares
`minCompileSdk 36`, which this project satisfies.

## Building locally

```bash
# Android Studio: File > Open, let it sync.
# Command line:
./gradlew :app:assembleDebug
```

Requirements: JDK 17, Android SDK platform 36, build-tools 36.0.0.

Because the audio is not committed, a clean clone builds a silent app. To get the
recitations, run the two scripts first:

```bash
python3 tools/fetch_audio.py 600
python3 tools/build_audio_assets.py
```

## Continuous integration

`.github/workflows/android.yml` runs on every push to `main`, and on demand from the Actions
tab.

| Step | What it does |
|---|---|
| checkout, JDK 17, Gradle | standard setup with dependency caching |
| `actions/cache` on `build/audio-src` | keeps the 116 MB corpus between runs |
| Fetch recitation audio | up to four attempts, each with a 600 s budget |
| Build audio assets | asserts alignment, copies, writes `manifest.json` |
| `./gradlew :app:assembleDebug` | builds the APK |
| Name the APK | `GitaReader-<versionName>.apk`, version read from `build.gradle.kts` |
| Upload artifact | 30-day retention |
| Publish release | `gh release create v<version>-b<run> <apk>` |

Release tags look like `v1.1.2-b1`. The run number in the tag means repeated builds of the
same version never collide.

First run takes roughly 3–4 minutes including the audio download; later runs skip it from
cache.

## Signing

The workflow produces a **debug-signed** APK. It installs and runs on any device, and it is
what you want for testing, but it is not signed for distribution.

A store-bound build needs, as the repository owner's step:

- your own keystore, added as repository secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
  `KEY_ALIAS`, `KEY_PASSWORD`)
- a `signingConfigs` block and a `release` build type referencing them
- `./gradlew :app:bundleRelease` for an AAB
- an R8 configuration decision

None of that is configured here on purpose.

## Versioning

`versionCode` and `versionName` live in `app/build.gradle.kts`. Bump them before pushing if
you want a new release tag:

```kotlin
versionCode = 4
versionName = "1.1.2"
```

## Repository permissions needed for automation

If you wire this up on a fresh account, two GitHub App permissions matter:

- **Contents: Read and write** — to push code.
- **Workflows: Read and write** — without it, any push that touches `.github/workflows/` is
  rejected, even when Contents is correct.

The Actions workflow itself only needs `contents: write`, which is declared in the workflow
file via `permissions:`.
