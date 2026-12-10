# Troubleshooting

Every problem below was hit while building this project. Each entry gives the symptom, the
cause, and the fix.

---

## Build errors

### `requires libraries and applications that depend on it to compile against version 37`

```
Dependency 'androidx.navigation:navigation-compose-android:2.10.2' requires libraries and
applications that depend on it to compile against version 37 or later of the Android APIs.
:app is currently compiled against android-36.
Also, the maximum recommended compile SDK version for Android Gradle plugin 8.13.2 is 36.
```

**Cause:** the newest AndroidX releases moved to `compileSdk 37` and AGP 9.1+, which AGP 8.13
does not support.

**Fix:** pin the newest versions that still target 36 — Compose BOM `2026.05.00`,
navigation-compose `2.9.8`, lifecycle `2.9.4`. Do not bump these without also moving to AGP 9.

---

### `Unresolved reference: compilerOptions` / `kotlin { }` block ignored

**Cause:** the `kotlin { compilerOptions { … } }` block was placed inside `android { }`.

**Fix:** move it to the top level of `app/build.gradle.kts`, after the `android` block:

```kotlin
android { … }

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
```

---

### `Could not resolve plugin artifact 'com.android.application:…'`

**Cause:** Gradle could not reach Google Maven. On a machine behind a proxy, Gradle does not
read `HTTPS_PROXY` from the environment the way `curl` does.

**Fix:** pass proxy settings as system properties:

```bash
./gradlew :app:assembleDebug \
  -Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port> \
  -Dhttp.proxyHost=<host>  -Dhttp.proxyPort=<port>
```

---

### `Unable to start the daemon process` / `Could not reserve enough space for object heap`

**Cause:** `org.gradle.jvmargs=-Xmx2048m` in `gradle.properties` on a machine without 2 GB
free.

**Fix:** lower it for that machine only, without editing the project:

```bash
./gradlew :app:assembleDebug -Dorg.gradle.jvmargs="-Xmx1024m -XX:MaxMetaspaceSize=512m"
```

Also add `-Dkotlin.compiler.execution.strategy=in-process` on low-memory machines — it stops
the Kotlin daemon from claiming a second heap.

---

### Build hangs at `mergeDebugGlobalSynthetics`

**Cause seen in practice:** the task had **zero inputs** (no global synthetics were produced)
and was blocked waiting on a worker child process that never returned. The hang was
reproducible even with `--offline`, which rules out dependency resolution.

**Fix:** if you hit this, skip the task — it has nothing to do:

```kotlin
// build.gradle.kts, local workaround only
tasks.matching { it.name == "mergeDebugGlobalSynthetics" }.configureEach { enabled = false }
```

or pass it as an init script with `-I`. Downstream tasks tolerate the missing output because
there was nothing in it. Do not commit this workaround; on a normal machine the task completes
in milliseconds.

---

### `Daemon disappeared unexpectedly` mid-build

**Cause:** the OS killed the JVM for memory. Compose compilation plus AGP plus 116 MB of assets
is not a small build.

**Fix:** give Gradle more headroom, or reduce parallelism:
`--max-workers=1`, `-Dorg.gradle.parallel=false`, and raise `-Xmx` if the machine has it.

---

## CI failures

### `Permission to <owner>/<repo>.git denied` (403)

**Cause:** the GitHub App is **authorized but not installed**. Authorization identifies the
user; installation grants repository permissions. A token from an authorized-only app can read
public data and nothing else.

**Diagnose:**

```bash
gh api /user/installations --jq '.total_count'   # 0 means not installed
```

**Fix:** install the app on the repository with **Contents: Read and write**.

---

### Push rejected only for `.github/workflows/…`

**Cause:** GitHub blocks workflow changes without the **Workflows** permission, even when
Contents write is granted.

**Fix:** add `Workflows: Read and write` to the app installation.

---

### `could not download the full audio corpus`

**Cause:** the fetch step exhausted its four attempts. Usually transient network trouble, or
the upstream repository is rate-limiting.

**Fix:** re-run the job from the Actions tab — the step is resumable, so the second attempt
only fetches what is missing.

---

### Release step fails with `gh: command not found` / auth error

**Cause:** `GH_TOKEN` was not passed to the step, or the workflow lacks `permissions:
contents: write`.

**Fix:** check both — the token is supplied via `env: GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}`
and the permission is declared at workflow level.

---

## Runtime and data

### The app opens but every chapter is blank

**Cause:** `assets/data` is missing from the APK — usually because the project was built from
a tree where the assets were excluded.

**Fix:** confirm `app/src/main/assets/data/index.json` exists, then rebuild.

---

### Audio plays but the play button never appears

**Cause:** `assets/audio/manifest.json` is missing, so `audioFor()` returns null for every
verse.

**Fix:** run the two scripts before building:

```bash
python3 tools/fetch_audio.py 600
python3 tools/build_audio_assets.py
```

---

### Audio plays the wrong verse

**Cause:** the numbering invariant was broken — a source dataset where the extra record per
chapter is not a colophon.

**Fix:** `tools/build_audio_assets.py` should already have failed. If it did not, the data was
copied by hand; regenerate with the script and rebuild.

---

### Odia shows Devanagari characters

**Cause:** the translator returned mixed script and `assemble_odia.py` was not re-run.

**Fix:** re-run `python3 tools/assemble_odia.py`. It maps Devanagari to Odia with a `+0x200`
codepoint offset, which is valid because the two scripts share block layout.

---

### Playback continues after leaving the verse

**Cause:** this was a real bug, fixed in 1.1.2. If you see it, you are on an older APK.

**Fix:** update to 1.1.2 or later. The fix is a `DisposableEffect` on the verse route calling
`stopAudio()` on dispose.

---

### The shloka repeats forever and the Pause button does nothing useful

**Cause:** also fixed in 1.1.2. The original ended-state handler rewound the player while
`playWhenReady` was still true, restarting it.

**Fix:** update. Looping is now explicit via `REPEAT_MODE_ONE`.

---

## Development environment

### Android Studio does not see the SDK

**Cause:** `local.properties` is git-ignored and machine-specific.

**Fix:** let Studio write it, or set `sdk.dir=/path/to/Android/Sdk` manually.

---

### `gradlew: Permission denied`

**Fix:** `chmod +x gradlew`. Git preserves the exec bit, so this only happens if the file was
copied through an archive that dropped it — the CI workflow sets it explicitly for that reason.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
