package com.hex.gitareader.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.hex.gitareader.data.Language

/**
 * Interface text is kept in code rather than in res/values-* folders, so a
 * language change repaints instantly without recreating the activity, and Odia
 * works even on devices whose system locale has no Odia resources.
 */
data class Strings(
    val appTitle: String,
    val chapters: String,
    val settings: String,
    val bookmarks: String,
    val language: String,
    val version: String,
    val textSize: String,
    val darkTheme: String,
    val verse: String,
    val listen: String,
    val pauseAudio: String,
    val translation: String,
    val commentary: String,
    val sanskritCommentaries: String,
    val transliteration: String,
    val speaker: String,
    val chapterSummary: String,
    val noCommentary: String,
    val readNow: String,
    val continueReading: String,
    val back: String,
    val addBookmark: String,
    val removeBookmark: String,
    val bookmarked: String,
    val noBookmarks: String,
    val offlineNote: String,
    val odiaNote: String,
    val about: String,
    val verses: String,
    val previous: String,
    val next: String,
    val loading: String,
    val retry: String
)

private val English = Strings(
    appTitle = "Bhagavad Gita",
    chapters = "Chapters",
    settings = "Settings",
    bookmarks = "Bookmarks",
    language = "Language",
    version = "Commentary version",
    textSize = "Text size",
    darkTheme = "Dark theme",
    verse = "Verse",
    listen = "Listen to the shloka",
    pauseAudio = "Pause",
    translation = "Translation",
    commentary = "Commentary",
    sanskritCommentaries = "Sanskrit commentaries",
    transliteration = "Transliteration",
    speaker = "Speaker",
    chapterSummary = "Chapter summary",
    noCommentary = "This version has no commentary on this verse.",
    readNow = "Read",
    continueReading = "Continue reading",
    back = "Back",
    addBookmark = "Bookmark",
    removeBookmark = "Remove bookmark",
    bookmarked = "Bookmarked",
    noBookmarks = "No bookmarks yet. Tap the bookmark button on any verse.",
    offlineNote = "Every verse and commentary is stored on the device. No internet needed.",
    odiaNote = "Odia text is machine-generated from Swami Ramsukhdas's Hindi meaning and needs a human review before release.",
    about = "About",
    verses = "verses",
    previous = "Previous",
    next = "Next",
    loading = "Loading…",
    retry = "Retry"
)

private val Hindi = Strings(
    appTitle = "भगवद्गीता",
    chapters = "अध्याय",
    settings = "सेटिंग्स",
    bookmarks = "बुकमार्क",
    language = "भाषा",
    version = "टीका संस्करण",
    textSize = "पाठ का आकार",
    darkTheme = "गहरा रंग",
    verse = "श्लोक",
    listen = "श्लोक सुनें",
    pauseAudio = "रोकें",
    translation = "अनुवाद",
    commentary = "टीका",
    sanskritCommentaries = "संस्कृत टीकाएँ",
    transliteration = "लिप्यंतरण",
    speaker = "वक्ता",
    chapterSummary = "अध्याय सार",
    noCommentary = "इस संस्करण में इस श्लोक की टीका उपलब्ध नहीं है।",
    readNow = "पढ़ें",
    continueReading = "पढ़ना जारी रखें",
    back = "वापस",
    addBookmark = "बुकमार्क करें",
    removeBookmark = "बुकमार्क हटाएँ",
    bookmarked = "बुकमार्क किया गया",
    noBookmarks = "अभी कोई बुकमार्क नहीं है। किसी भी श्लोक पर बुकमार्क बटन दबाएँ।",
    offlineNote = "हर श्लोक और टीका डिवाइस में सुरक्षित है। इंटरनेट की ज़रूरत नहीं।",
    odiaNote = "ओड़िया पाठ स्वामी रामसुखदास के हिन्दी अर्थ से मशीन द्वारा बनाया गया है; प्रकाशन से पहले मानव समीक्षा आवश्यक है।",
    about = "परिचय",
    verses = "श्लोक",
    previous = "पिछला",
    next = "अगला",
    loading = "लोड हो रहा है…",
    retry = "पुनः प्रयास"
)

private val Odia = Strings(
    appTitle = "ଭଗବଦ୍ ଗୀତା",
    chapters = "ଅଧ୍ୟାୟ",
    settings = "ସେଟିଂସ୍",
    bookmarks = "ବୁକମାର୍କ",
    language = "ଭାଷା",
    version = "ଟୀକା ସଂସ୍କରଣ",
    textSize = "ଅକ୍ଷର ଆକାର",
    darkTheme = "ଗାଢ଼ ରଙ୍ଗ",
    verse = "ଶ୍ଳୋକ",
    listen = "ଶ୍ଳୋକ ଶୁଣନ୍ତୁ",
    pauseAudio = "ବିରାମ",
    translation = "ଅନୁବାଦ",
    commentary = "ଟୀକା",
    sanskritCommentaries = "ସଂସ୍କୃତ ଟୀକା",
    transliteration = "ଲିପ୍ୟନ୍ତରଣ",
    speaker = "କଥକ",
    chapterSummary = "ଅଧ୍ୟାୟ ସାରାଂଶ",
    noCommentary = "ଏହି ସଂସ୍କରଣରେ ଏହି ଶ୍ଳୋକର ଟୀକା ଉପଲବ୍ଧ ନାହିଁ।",
    readNow = "ପଢ଼ନ୍ତୁ",
    continueReading = "ପଢ଼ିବା ଜାରି ରଖନ୍ତୁ",
    back = "ପଛକୁ",
    addBookmark = "ବୁକମାର୍କ କରନ୍ତୁ",
    removeBookmark = "ବୁକମାର୍କ ହଟାନ୍ତୁ",
    bookmarked = "ବୁକମାର୍କ ହୋଇଛି",
    noBookmarks = "ଏପର୍ଯ୍ୟନ୍ତ କୌଣସି ବୁକମାର୍କ ନାହିଁ। ଯେକୌଣସି ଶ୍ଳୋକରେ ବୁକମାର୍କ ବଟନ ଦବାନ୍ତୁ।",
    offlineNote = "ପ୍ରତ୍ୟେକ ଶ୍ଳୋକ ଓ ଟୀକା ଡିଭାଇସରେ ସଞ୍ଚିତ। ଇଣ୍ଟରନେଟ ଦରକାର ନାହିଁ।",
    odiaNote = "ଓଡ଼ିଆ ପାଠ ସ୍ୱାମୀ ରାମସୁଖଦାସଙ୍କ ହିନ୍ଦୀ ଅର୍ଥରୁ ମେସିନ ଅନୁବାଦ ଦ୍ୱାରା ପ୍ରସ୍ତୁତ; ପ୍ରକାଶନ ପୂର୍ବରୁ ମାନବ ସମୀକ୍ଷା ଆବଶ୍ୟକ।",
    about = "ପରିଚୟ",
    verses = "ଶ୍ଳୋକ",
    previous = "ପୂର୍ବବର୍ତ୍ତୀ",
    next = "ପରବର୍ତ୍ତୀ",
    loading = "ଲୋଡ ହେଉଛି…",
    retry = "ପୁନଃ ଚେଷ୍ଟା"
)

fun stringsFor(language: Language): Strings = when (language) {
    Language.ENGLISH -> English
    Language.HINDI -> Hindi
    Language.ODIA -> Odia
}

val LocalStrings = staticCompositionLocalOf { English }
