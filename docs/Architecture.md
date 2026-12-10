# Architecture

## 1. Shape of the app

One Activity, one `NavHost`, one `ViewModel`. Everything else is either data or drawing.

```mermaid
flowchart TD
    A[MainActivity] --> B[GitaTheme<br/>dark theme + text scale]
    B --> C[LocalStrings<br/>en / hi / od]
    C --> D[GitaNavHost]
    D --> E1[ChapterListScreen]
    D --> E2[ChapterScreen]
    D --> E3[VerseScreen]
    D --> E4[SettingsScreen]
    D --> E5[BookmarksScreen]
    E1 & E2 & E3 & E4 & E5 -- "StateFlow&lt;AppUiState&gt;  ▼" --> F[AppViewModel]
    E1 & E2 & E3 & E4 & E5 -- "function calls  ▲" --> F
    F --> G[AppContainer]
    G --> H1[GitaRepository<br/>assets + cache]
    G --> H2[SettingsStore<br/>DataStore]
    G --> H3[BookmarkStore<br/>JSON file]
    G --> H4[PlaybackController<br/>ExoPlayer]
```

There is exactly one source of truth for UI state. Screens never mutate state; they emit
events to the ViewModel and re-render from the flow.

## 2. Package map

```
com.hex.gitareader
├── GitaApplication.kt          creates the AppContainer once, at process start
├── MainActivity.kt             setContent, theme, strings, NavHost, onStop -> stop audio
├── di/
│   └── AppContainer.kt         the whole dependency graph, four objects
├── data/
│   ├── Models.kt               every serialisable type + the Language enum
│   ├── GitaRepository.kt       asset JSON, parsed once, cached, Mutex-guarded
│   ├── SettingsStore.kt        DataStore preferences, typed Settings snapshot
│   └── BookmarkStore.kt        a JSON file in filesDir + a StateFlow
├── player/
│   └── PlaybackController.kt   one ExoPlayer, PlaybackState, audio focus
└── ui/
    ├── AppViewModel.kt         AppUiState + every intent
    ├── Strings.kt              Strings data class, three instances, CompositionLocal
    ├── theme/Theme.kt          colour schemes, GitaTheme, font-scale override
    └── screens/
        ├── Chapters.kt         ChapterListScreen, ChapterScreen, VersionRow, VerseRow
        └── Verse.kt            VerseScreen, SettingsScreen, BookmarksScreen
```

## 3. Class responsibilities

### `GitaApplication`

Owns `AppContainer` for the process lifetime. Nothing else. This is why audio can outlive a
single screen but not the app.

```kotlin
class GitaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
```

### `AppContainer`

Four dependencies, constructed eagerly. No lazy singletons, no scopes to reason about.

```kotlin
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val repository: GitaRepository = GitaRepository(appContext.assets)
    val settingsStore: SettingsStore = SettingsStore(appContext)
    val bookmarkStore: BookmarkStore = BookmarkStore(appContext)
    val playback: PlaybackController = PlaybackController(appContext)
}
```

### `AppViewModel`

Holds `MutableStateFlow<AppUiState>`, exposes it as `StateFlow`, and owns every intent.
It also re-exposes `container.playback.state` as its own `playback` flow so the Activity can
collect one thing from one place.

### `GitaRepository`

Reads JSON from assets off the main thread and caches parsed documents in memory.

### `SettingsStore` / `BookmarkStore` / `PlaybackController`

See [Data and Assets](Data-and-Assets.md) and [Recitation Audio](Recitation-Audio.md) for detail.

## 4. State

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

Derived values are computed on the state object rather than in composables, so they are
testable and cannot diverge between screens:

```kotlin
fun versions(): List<VersionEntry>              // commentators for the current language
fun activeVersionKey(): String?                 // chosen, else the first available
fun verse(number: Int): VerseDoc?               // lookup in the loaded chapter
fun isBookmarked(chapter: Int, verse: Int): Boolean
fun audioFor(chapter: Int, verse: Int): String? // "audio/2/47.mp3" or null
```

**Why a single state object instead of several flows?** The screens genuinely need a
consistent view: the verse screen needs the chapter, the language, the chosen commentator
and the audio manifest at the same instant. Splitting them into four flows would create
transient states where the chapter has reloaded for a new language but the commentator key
has not, and the verse would flash empty.

## 5. Lifecycles

### Opening a chapter

```mermaid
sequenceDiagram
    participant UI as ChapterScreen
    participant VM as AppViewModel
    participant R as GitaRepository
    participant A as assets
    UI->>VM: openChapter(2)
    VM->>VM: loadingChapter = true
    VM->>R: chapter(language, 2)
    R->>R: cache hit?
    alt miss
        R->>A: open data/en/chapter_2.json
        A-->>R: JSON text
        R->>R: decode + cache
    end
    R-->>VM: ChapterDoc
    VM->>R: sanskritCommentaries(2)
    R-->>VM: SaChapter
    VM->>VM: state = copy(chapter, sanskritVerses, loadingChapter = false)
    VM-->>UI: new state
```

`openChapter` is idempotent: if the same chapter is already loaded it returns immediately,
unless `force = true`, which the language switch uses.

### Switching language

```mermaid
sequenceDiagram
    participant S as SettingsScreen
    participant VM as AppViewModel
    participant DS as DataStore
    S->>VM: setLanguage(ODIA)
    VM->>DS: setLanguage(ODIA)
    DS-->>VM: settings flow emits
    VM->>VM: language changed and a chapter is open?
    VM->>VM: openChapter(current, force = true)
    VM-->>S: whole tree re-renders in Odia
```

This is why the language switch is instant and total: the settings flow is the trigger, and
the chapter is re-read from the Odia bundle in place.

### Playing a verse

The verse screen never touches ExoPlayer. It calls `viewModel.toggleAudio(chapter, verse)`,
which resolves the asset path from `audioFiles` and delegates to `PlaybackController`.

## 6. Threading

| Work | Dispatcher |
|---|---|
| Asset reads and JSON decoding | `Dispatchers.IO` inside the repository |
| DataStore and bookmark writes | their own suspend contexts |
| ExoPlayer creation, control, listener callbacks | main thread |
| Position polling | `Dispatchers.Main.immediate`, 250 ms tick |

The repository guards its caches with a `Mutex` rather than relying on a single-threaded
dispatcher, so a future caller on any dispatcher is safe.

## 7. Why no Hilt, no Room, no Retrofit

| Library | Why absent | What we do instead |
|---|---|---|
| **Hilt** | Four objects, constructed once. Hilt would add an annotation processor, a KSP version locked to the Kotlin version, and a generated graph, for no reduction in wiring. | `AppContainer`, passed to `AppViewModel.Factory`. |
| **Room** | Nothing is queried. Content is read-only assets; the only mutable data is a list of bookmarks. | One small JSON file written on change. |
| **Retrofit / OkHttp** | There is no network, and no `INTERNET` permission in the manifest. | Nothing. |
| **Paging 3** | A chapter is at most 79 verses; it fits in one `LazyColumn`. | Plain lists. |

The trade-off is explicit: a smaller, faster, more predictable build at the cost of manual
wiring that a larger team would want generated. If the app grows a server, a database and
several feature modules, this decision should be revisited — but the migration would be
incremental, because screens only depend on `AppUiState` and ViewModel methods.

## 8. Error handling

Deliberately shallow, because the failure modes are few:

- **Asset read or decode fails** — `runCatching` in the ViewModel records `error` on the state
  and leaves `loadingChapter = false`. The chapter screen shows a spinner until the state
  arrives; a corrupt bundle is a build error, not a runtime one, because the JSON is
  validated at build time by the asset scripts.
- **Audio file missing** — `audioFor()` returns null and the play button is simply not
  rendered. There is no dead button.
- **Bookmark file corrupt** — `BookmarkStore.load()` falls back to an empty list rather than
  crashing.

## 9. Extension points

Where to add things, given this structure:

| Want | Touch |
|---|---|
| A fourth language | `Language` enum, a `Strings` instance, `assets/data/<key>/`, `versions.<key>` in `index.json` |
| A new commentator | the language bundle JSON and `index.json` |
| Search | a new repository query over cached chapters, a new route, state in `AppUiState` |
| Background audio | replace `PlaybackController` ownership with a `MediaSessionService`; the `PlaybackState` contract stays |
| Sync / accounts | this is the point where Hilt and Room start earning their place |

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
