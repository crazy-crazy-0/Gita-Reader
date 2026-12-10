# User Interface

## 1. Navigation

Five routes, one `NavHost`, no deep links (there is nothing external to link to).

| Route | Arguments | Screen |
|---|---|---|
| `chapters` | — | `ChapterListScreen` (start destination) |
| `chapter/{n}` | `n`: Int | `ChapterScreen` |
| `verse/{c}/{v}` | `c`: Int, `v`: Int | `VerseScreen` |
| `settings` | — | `SettingsScreen` |
| `bookmarks` | — | `BookmarksScreen` |

```mermaid
flowchart LR
    C[chapters] -->|tap chapter| CH[chapter/n]
    C -->|Continue reading| V[verse/c/v]
    C -->|Bookmarks| B[bookmarks]
    C -->|Settings| S[settings]
    CH -->|tap verse| V
    B -->|tap bookmark| V
    V -->|back| CH
    CH -->|back| C
    S -->|back| C
    B -->|back| C
```

### Previous / next without stacking

Tapping next on a verse must not push 700 destinations onto the back stack. The verse route
replaces itself:

```kotlin
navController.navigate("verse/$chapter/$target") {
    popUpTo(navController.currentBackStackEntry?.destination?.id ?: 0) { inclusive = true }
    launchSingleTop = true
}
```

`inclusive = true` removes the current verse, so the back stack stays
`chapters → chapter → verse` no matter how many verses you step through.

## 2. Screen by screen

### Chapter list

- Top bar: app title, plus text buttons for Bookmarks and Settings.
- "Continue reading" card, driven by `settings.lastChapter` / `settings.lastVerse`, opening
  that verse directly.
- 18 rows: a numbered circle, the chapter's localised meaning, then
  `<Sanskrit name> · <roman title>` and the verse count.
- A footer line stating that everything is stored on the device.

No loading spinner: the list renders from `index.json` (5.5 KB), which arrives in
milliseconds. An empty list for a frame is not worth a spinner.

### Chapter

- Header: Sanskrit name, roman title, the localised summary, and a "Commentary version"
  label.
- A horizontal row of `FilterChip`s, one per commentator in the current language. Selecting
  one writes `version_<lang>` to DataStore, so the choice persists per language.
- Verse rows: number, then a preview built from the selected commentator's translation,
  falling back to the shloka when that commentator has no text, truncated to 110 characters.
- A note glyph (♪) precedes the row of the verse currently playing, driven from
  `PlaybackState`, so the list and the player cannot disagree.

If the chapter has not loaded yet, the body shows a centred `CircularProgressIndicator` and
returns early.

### Verse detail

Order of content, top to bottom:

1. Speaker, in the primary colour, if present.
2. The shloka in Devanagari.
3. Roman transliteration, italic, in the muted colour.
4. **Play row** — `FilledTonalButton` reading *Listen to the shloka* / *Pause*, and once
   active, a `LinearProgressIndicator` bound to `PlaybackState.progress`.
5. **Translation card** — the selected commentator's `tr`, with their name as a subtitle.
6. **Commentary card** — only when `cm` is not blank.
7. **Sanskrit commentaries** — a collapsed card listing the ten names; tapping expands each
   commentary in turn.
8. Previous / Next buttons, disabled at the chapter boundaries.

The play row only exists when `audioFor(chapter, verse)` returns a path. A missing recording
means no button, never a disabled one.

### Settings

- **Language** — three rows with a `RadioButton`, each showing the native label and the
  English label underneath.
- **Commentary version** — radio rows for the current language only.
- **Text size** — a `Slider` from 0.8 to 1.8 in ten steps, with the percentage shown in the
  label.
- **Dark theme** — a `Switch`.
- **About** — the offline note, the Odia machine-translation caveat, and the dataset credit.

Changing language here re-renders the whole tree and reloads the open chapter; nothing is
recreated at the Activity level.

### Bookmarks

A `LazyColumn` of saved verses keyed by `"chapter.verse"`, each showing the reference, the
chapter title and a 140-character preview. Tapping opens the verse. Empty state is a single
centred sentence telling the reader how to create one.

## 3. State rendering rules

| Condition | What renders |
|---|---|
| `index.chapters` empty | nothing below the Continue card (first few frames only) |
| `chapter == null` or wrong chapter number | spinner |
| `loadingChapter` | spinner on first load; the previous chapter stays visible otherwise |
| selected commentator has no `tr` | localised "no commentary in this version" note |
| `cm` blank | commentary card omitted entirely |
| no audio for the verse | play row omitted |
| `error != null` | currently only recorded on the state; the spinner remains |

## 4. Language and strings

Interface text is **not** in `res/values-*`. It lives in a `Strings` data class with three
instances and is provided through a `CompositionLocal`:

```kotlin
data class Strings(
    val appTitle: String, val chapters: String, val settings: String, /* … 30 fields … */
)

private val English = Strings(appTitle = "Bhagavad Gita", /* … */)
private val Hindi   = Strings(appTitle = "भगवद्गीता", /* … */)
private val Odia    = Strings(appTitle = "ଭଗବଦ୍ ଗୀତା", /* … */)

val LocalStrings = staticCompositionLocalOf { English }
```

Two reasons for this instead of Android resources:

1. **Instant switching.** Changing the selected language recomposes the tree; there is no
   `Activity.recreate()`, no flicker, and no lost scroll position.
2. **Odia works everywhere.** If the device locale is English, `values-or` resources would
   still be used only when the locale matches. Here the choice is explicit and independent of
   the system.

The cost is that these strings are not translated by the Android tooling and do not appear in
the system language list. For an app with three fixed languages chosen in-app, that is the
right trade.

## 5. Theme

`GitaTheme` wraps Material 3 with a saffron-and-parchment palette.

| Token | Light | Dark |
|---|---|---|
| primary | `#8C4A16` saffron | `#E9B478` |
| background | `#FDF7EE` parchment | `#14100C` |
| surface | `#FFFBF5` | `#1C1712` |
| onBackground | `#2A211A` ink | `#EDE3D7` |

Dark mode follows the reader's choice in Settings, not the system setting, so the preference
survives a device theme change and stays where the reader put it.

### Text scaling

The reader's size slider is applied by overriding the **font scale of `LocalDensity`**, not by
multiplying individual text sizes:

```kotlin
val density = LocalDensity.current
CompositionLocalProvider(
    LocalDensity provides Density(density.density, density.fontScale * textScale)
) { MaterialTheme(colorScheme = …, typography = Typography(), content = content) }
```

Because every `sp` value in the tree is multiplied by the same factor, text, line height and
any spacing derived from text metrics grow together. The alternative — scaling each
`fontSize` — desynchronises padding from text and looks broken at the extremes.

## 6. Accessibility notes

- Tap targets are at least 48 dp: the verse row is a full-width card, the play button is a
  Material button, and the chips are standard height.
- Colour contrast: ink `#2A211A` on parchment `#FDF7EE` is far above the 4.5:1 threshold;
  the muted variant is used only for secondary text.
- Devanagari and Odia render at the system's default font; no custom typeface is bundled, so
  the device's own script fonts apply.
- Nothing is conveyed by colour alone — the playing verse also carries a glyph.

## 7. What is not in the UI

- **No search.** The corpus is 700 verses; search is the most requested missing feature.
- **No font family choice** — size only.
- **No share** — no intent filters, so the app cannot receive or send text.
- **No audio scrub bar** — the progress bar is read-only; seeking is not wired.
- **No chapter-complete state** — reading position is stored, but not "finished" flags.

---

[Home](Home.md) · [UI](User-Interface.md) · [Architecture](Architecture.md) · [Data](Data-and-Assets.md) · [Audio](Recitation-Audio.md) · [Build](Build-and-Release.md) · [Quality](Data-Quality.md) · [Contributing](Contributing.md) · [Troubleshooting](Troubleshooting.md) · [Roadmap](Roadmap.md)
