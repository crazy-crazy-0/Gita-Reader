# Architecture

## Shape of the app

One `Activity`, one `NavHost`, one `ViewModel`. Everything else is either data or drawing.

```
MainActivity (single Activity, Compose)
└── GitaTheme            theme + global text scale
    └── LocalStrings     interface strings for the selected language
        └── GitaNavHost  routes: chapters / chapter / verse / settings / bookmarks
            └── screens  ChapterList, Chapter, Verse, Settings, Bookmarks
                     ▲
                     │ StateFlow<AppUiState>  (state down)
                     │ function calls         (events up)
                     ▼
              AppViewModel
                     │
                     ▼
              AppContainer  (manual dependency graph, application scope)
              ├── GitaRepository   asset JSON, parsed + cached
              ├── SettingsStore    DataStore preferences
              ├── BookmarkStore    JSON file in filesDir
              └── PlaybackController  one ExoPlayer
```

## Unidirectional data flow

`AppViewModel` owns a single `MutableStateFlow<AppUiState>`. Screens read that state and
call functions on the ViewModel; nothing mutates UI state directly.

```kotlin
data class AppUiState(
    val settings: Settings = Settings(),
    val index: GitaIndex = GitaIndex(),
    val chapter: ChapterDoc? = null,
    val sanskritVerses: Map<Int, Map<String, VersionText>> = emptyMap(),
    val bookmarks: List<Bookmark> = emptyList(),
    val audioFiles: Map<String, String> = emptyMap(),
    val loadingChapter: Boolean = false,
    val ready: Boolean = false,
    val error: String? = null
)
```

Derived values live on the state object rather than being recomputed in composables —
`activeVersionKey()`, `audioFor(chapter, verse)`, `isBookmarked(...)`, `verse(number)`.

## Why no Hilt, no Room, no Retrofit

Each of these would be defensible in a larger app. Here they would add build surface
without buying anything:

| Library | Why it is absent |
|---|---|
| Hilt | The graph is four objects. `AppContainer` is constructed once in `GitaApplication` and passed to the ViewModel factory. No annotation processor, no KSP version to keep in step with Kotlin. |
| Room | Nothing is queried. Content is read-only assets; the only mutable data is a list of bookmarks, written as one small JSON file. |
| Retrofit / OkHttp | There is no network. The manifest has no `INTERNET` permission at all. |

The trade-off is explicit: fewer moving parts and a faster, more predictable build, at the
cost of some manual wiring that a larger team would want generated.

## Repository and caching

`GitaRepository` reads JSON from assets on `Dispatchers.IO` and keeps parsed documents in
memory, guarded by a `Mutex` so two screens asking for the same chapter cannot parse it
twice.

```kotlin
suspend fun chapter(language: Language, number: Int): ChapterDoc = lock.withLock {
    val key = "${language.key}:$number"
    chapterCache[key] ?: read("data/${language.key}/chapter_$number.json", ChapterDoc.serializer())
        .also { chapterCache[key] = it }
}
```

A chapter file is 50–300 KB, so holding a few in memory is cheap; the cache is not evicted
because a reader realistically touches a handful of chapters per session.

## Settings

`SettingsStore` wraps DataStore Preferences. Every knob the reader can change is here:

- `language` — `en`, `hi`, `od`
- `version_<lang>` — chosen commentator, stored **per language**, because each language has
  a different set of authors
- `font_scale`, `dark_theme`
- `last_chapter`, `last_verse` — drives "Continue reading"

`AppViewModel` collects this flow. When the language changes, it reloads the currently open
chapter in the new language, which is what makes a language switch repaint everything at
once without restarting the Activity.

## Playback

`PlaybackController` holds one `ExoPlayer` at application scope so audio survives navigation
between screens, and exposes `StateFlow<PlaybackState>`. Rules:

- One verse plays at a time; starting another replaces it.
- `REPEAT_MODE_ONE` while the verse page is open, so the shloka repeats.
- A `DisposableEffect` on the verse route stops playback the moment you leave that page.
- `MainActivity.onStop()` stops playback when the app leaves the foreground — there is no
  foreground service yet, so audio deliberately does not outlive the visible app.
- Audio focus is handled by ExoPlayer (`handleAudioFocus = true`) and
  `setHandleAudioBecomingNoisy(true)` pauses on headphone unplug.

## Theme and text scale

`GitaTheme` overrides `LocalDensity.fontScale` rather than multiplying individual text
sizes, so the reader's text-size slider grows every `sp` value in the tree proportionally,
including spacing that depends on text metrics.
