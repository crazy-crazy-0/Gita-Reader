# Build and Release

## 1. Toolchain

Every version is pinned in `gradle/libs.versions.toml` and was checked against Google Maven
or Maven Central when the project was created — none are guessed from memory.

| Component | Version | Note |
|---|---|---|
| Android Gradle Plugin | 8.13.2 | latest 8.x |
| Gradle | 8.14.8 | wrapper committed |
| Kotlin | 2.5.0 | |
| JDK | 17 | toolchain for compile and Gradle |
| compileSdk / targetSdk | 36 | |
| minSdk | 24 | Android 8.0 |
| Compose BOM | 2026.05.00 | holds all Compose versions |
| Media3 (ExoPlayer) | 1.11.1 | `minCompileSdk 36` — exactly at our ceiling |
| navigation-compose | 2.9.8 | |
| lifecycle | 2.9.4 | runtime-compose + viewmodel-compose |
| activity-compose | 1.10.1 | |
| core-ktx | 1.16.0 | |
| datastore-preferences | 1.1.7 | |
| kotlinx-serialization-json | 1.13.0 | |
| kotlinx-coroutines-android | 1.11.0 | |

### Why AndroidX is held back from the newest releases

The 2026.11 / 2026.12 releases of Compose, Navigation and Lifecycle require
`compileSdk 37` **and** AGP 9.1 or newer. AGP 8.13 tops out at compileSdk 36. Pinning the
newest would fail at `checkDebugAarMetadata` with:

```
Dependency 'androidx.navigation:navigation-compose-android:2.10.2' requires libraries and
applications that depend on it to compile against version 37 or later of the Android APIs.
```

Moving up means migrating to AGP 9's built-in Kotlin support (`org.jetbrains.kotlin.android`
becomes redundant), which is a separate piece of work with its own risk. The versions here are
the newest that satisfy AGP 8.13.

Media3 1.11.1 is the one dependency sitting exactly on the boundary: its AAR metadata declares
`minCompileSdk=36`, which this project meets.

## 2. Gradle configuration, explained

`app/build.gradle.kts`, the parts that matter:

```kotlin
android {
    namespace = "com.hex.gitareader"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hex.gitareader"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.1.2"
    }

    androidResources {
        // The recordings are already compressed; store them as-is.
        noCompress += "mp3"
    }

    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
```

Notes:

- `noCompress += "mp3"` keeps packaging fast and avoids inflating 116 MB of already-compressed
  audio through the zip compressor for no gain.
- The `kotlin { }` block is **outside** `android { }`. Putting `compilerOptions` inside
  `android` is the most common AGP 8 configuration mistake and fails at configuration time.
- No `signingConfigs`, no `buildTypes.release` tuning, no R8 rules beyond the default file —
  see [Signing](#signing).
- No KSP, no KAPT. There is no annotation processor anywhere, which removes the usual
  version-lockstep problem between Kotlin and KSP.

## 3. Building locally

```bash
./gradlew :app:assembleDebug
```

Requirements: JDK 17, Android SDK platform 36, build-tools 36.0.0. Android Studio users can
open the project and sync.

A fresh clone builds a **silent** app, because the audio is not committed. To get the
recitations:

```bash
python3 tools/fetch_audio.py 600      # 701 files, ~2–4 min
python3 tools/build_audio_assets.py   # verifies numbering, writes the manifest
./gradlew :app:assembleDebug
```

## 4. Continuous integration

`.github/workflows/android.yml`.

**Triggers:** push to `main`, and manual dispatch from the Actions tab.

**Permissions:** `contents: write`, needed to create the release.

**Concurrency:** grouped per ref with `cancel-in-progress: true`, so pushing twice in a row
cancels the first build instead of racing two releases.

| # | Step | Detail |
|---|---|---|
| 1 | Check out | `actions/checkout@v4` |
| 2 | JDK 17 | `actions/setup-java@v4`, Temurin |
| 3 | Gradle | `gradle/actions/setup-gradle@v4`, dependency caching |
| 4 | Cache audio | `actions/cache@v4` on `build/audio-src`, key `audio-<hash of fetch_audio.py>`, `restore-keys: audio-` |
| 5 | Fetch audio | up to 4 attempts × 600 s; succeeds only on exit 0 |
| 6 | Build assets | asserts alignment, copies, writes manifest |
| 7 | Assemble | `./gradlew :app:assembleDebug --no-daemon --stacktrace` |
| 8 | Name APK | reads `versionName` from `build.gradle.kts`, copies to `GitaReader-<version>.apk` |
| 9 | Upload artifact | 30-day retention |
| 10 | Publish release | `gh release create v<version>-b<run> <apk>` with generated notes |

The cache key includes a hash of `fetch_audio.py`, so changing the download logic invalidates
the cache automatically; the `restore-keys` prefix means a partial match is still reused.

### Observed timings

| Run | Duration | Why |
|---|---|---|
| First (cold) | 3 m 14 s | 116 MB audio download dominates |
| Second (warm cache) | 46 s | audio restored from cache, only Gradle runs |

### Release tags

`v<versionName>-b<run_number>`, for example `v1.1.2-b2`. The run number guarantees repeated
builds of the same version never collide, so you can push a fix without bumping the version
and still get a distinct release.

## 5. Signing

The workflow produces a **debug-signed** APK. It installs and runs on any device and is
adequate for testing and personal use, but it is not signed for distribution, and the debug
key is generated per runner, so each build has a different signer.

A store-bound build requires, as the repository owner's step:

1. A keystore, base64-encoded into a repository secret.
2. `signingConfigs` in `app/build.gradle.kts` reading `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
   `KEY_PASSWORD` from the environment.
3. A `release` build type referencing that config.
4. `./gradlew :app:bundleRelease` for an AAB rather than an APK.
5. An R8 decision — currently `isMinifyEnabled = false` for release, which is fine for an
   unsigned debug-style build and wrong for a shipped app.

None of this is configured here on purpose: signing keys are the owner's to hold, and a
committed keystore is a security incident.

## 6. Versioning policy

`versionCode` and `versionName` live in `app/build.gradle.kts` and are bumped by hand:

```kotlin
versionCode = 4          // must increase for every published build
versionName = "1.1.2"    // shown in the APK filename and the release title
```

History so far:

| versionName | versionCode | Change |
|---|---|---|
| 1.0.0 | 1 | first build, English + Hindi + Odia text |
| 1.1.0 | 2 | bundled 701 recitations, Media3 playback |
| 1.1.1 | 3 | launcher icon from supplied artwork |
| 1.1.2 | 4 | loop on page, stop on leaving the page |

## 7. Repository permissions for automation

If you wire this up on a fresh account, two GitHub App permissions matter and they are easy to
confuse:

- **Contents: Read and write** — to push code.
- **Workflows: Read and write** — without it, any push touching `.github/workflows/` is
  rejected even when Contents is correct.

A third, less obvious one: the App must be **installed** on the repository, not merely
authorized. Authorization identifies the user; installation grants the permissions. A token
from an authorized-but-not-installed app can read public data and nothing else, which
manifests as `403 Resource not accessible by integration` on every write.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
