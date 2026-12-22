package com.muzrc.tts.ui.i18n

import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    MS("ms", "Bahasa Melayu");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase(Locale.ROOT)) {
                "ms", "ms-my" -> MS
                "en", "en-us", "en-gb" -> EN
                else -> if (Locale.getDefault().language.equals("ms", ignoreCase = true)) MS else EN
            }
        }
    }
}

data class AppStrings(
    val appTitle: String,
    val appSubtitle: String,
    val tabStudio: String,
    val tabLibrary: String,
    val tabSettings: String,
    // Studio
    val studioScriptLabel: String,
    val studioScriptPlaceholder: String,
    val studioCharacters: String,
    val studioPaste: String,
    val studioCopy: String,
    val studioClear: String,
    val studioTemplates: String,
    val studioDictionary: String,
    val engineOpenAi: String,
    val engineGemini: String,
    val engineOffline: String,
    val generateOpenAiBtn: String,
    val generateGeminiBtn: String,
    val playOfflineBtn: String,
    val stopOfflineBtn: String,
    val exportOfflineWavBtn: String,
    // Library
    val libraryTitle: String,
    val libraryEmptyTitle: String,
    val libraryEmptySubtitle: String,
    val actionPlay: String,
    val actionPause: String,
    val actionShare: String,
    val actionSaveToDevice: String,
    val actionDelete: String,
    // Settings
    val settingsTitle: String,
    val settingsApiKeysSection: String,
    val settingsOpenAiKey: String,
    val settingsGeminiKey: String,
    val settingsByokHint: String,
    val settingsAppearanceSection: String,
    val settingsThemeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val settingsLanguageLabel: String,
    val settingsUpdateSection: String,
    val settingsCheckUpdate: String,
    val settingsCurrentVersion: String,
    // Phase 1 shell status
    val phase1ReadyBadge: String,
    val phase1StudioDesc: String,
    val phase1LibraryDesc: String,
    val phase1UpdatePlaceholder: String
)

val EnglishStrings = AppStrings(
    appTitle = "SuaraTTS Pro",
    appSubtitle = "OpenAI • Gemini • Offline TTS (BYOK)",
    tabStudio = "Studio",
    tabLibrary = "Library",
    tabSettings = "Settings",
    studioScriptLabel = "Reading Script",
    studioScriptPlaceholder = "Type or paste your text script here...",
    studioCharacters = "characters",
    studioPaste = "Paste",
    studioCopy = "Copy",
    studioClear = "Clear",
    studioTemplates = "Templates",
    studioDictionary = "Pronunciation",
    engineOpenAi = "OpenAI (MP3)",
    engineGemini = "Gemini (WAV)",
    engineOffline = "Offline TTS",
    generateOpenAiBtn = "Generate OpenAI Audio (MP3)",
    generateGeminiBtn = "Generate Gemini Audio (WAV)",
    playOfflineBtn = "Play Speech",
    stopOfflineBtn = "Stop",
    exportOfflineWavBtn = "Export Offline WAV",
    libraryTitle = "Audio Library",
    libraryEmptyTitle = "No generated audio yet",
    libraryEmptySubtitle = "Generated MP3 and WAV files from Studio will be saved here permanently.",
    actionPlay = "Play",
    actionPause = "Pause",
    actionShare = "Share",
    actionSaveToDevice = "Save",
    actionDelete = "Delete",
    settingsTitle = "Settings",
    settingsApiKeysSection = "API Keys (BYOK)",
    settingsOpenAiKey = "OpenAI API Key (sk-...)",
    settingsGeminiKey = "Gemini API Key (AIza...)",
    settingsByokHint = "Stored locally on your device only. No API keys are embedded inside the APK.",
    settingsAppearanceSection = "Appearance & Language",
    settingsThemeLabel = "App Theme",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    settingsLanguageLabel = "Interface Language",
    settingsUpdateSection = "App Updates",
    settingsCheckUpdate = "Check for Updates",
    settingsCurrentVersion = "Version",
    phase1ReadyBadge = "Phase 1 Foundation Ready",
    phase1StudioDesc = "Material 3 architecture, 3-tab navigation, Emerald/Slate theme, bilingual EN/BM, 100% BYOK design (zero embedded API keys), and split-ABI GitHub Actions signing are active. TTS engines & full Studio controls will be added in Phases 2 & 3.",
    phase1LibraryDesc = "Permanent audio history, built-in player, MediaStore export, and direct Share will be activated in Phases 2 & 3.",
    phase1UpdatePlaceholder = "Manual in-app updater via version.json (auto ABI split selection, screen-off download & freeze-free auto-install) is scheduled for Phase 4."
)

val MalayStrings = AppStrings(
    appTitle = "SuaraTTS Pro",
    appSubtitle = "OpenAI • Gemini • TTS Offline (BYOK)",
    tabStudio = "Studio",
    tabLibrary = "Pustaka",
    tabSettings = "Tetapan",
    studioScriptLabel = "Skrip Bacaan",
    studioScriptPlaceholder = "Taip atau tampal teks bacaan anda di sini...",
    studioCharacters = "aksara",
    studioPaste = "Tampal",
    studioCopy = "Salin",
    studioClear = "Kosongkan",
    studioTemplates = "Templat",
    studioDictionary = "Sebutan",
    engineOpenAi = "OpenAI (MP3)",
    engineGemini = "Gemini (WAV)",
    engineOffline = "TTS Offline",
    generateOpenAiBtn = "Jana Audio OpenAI (MP3)",
    generateGeminiBtn = "Jana Audio Gemini (WAV)",
    playOfflineBtn = "Main Bacaan",
    stopOfflineBtn = "Berhenti",
    exportOfflineWavBtn = "Eksport WAV Offline",
    libraryTitle = "Pustaka Audio",
    libraryEmptyTitle = "Belum ada audio dijana",
    libraryEmptySubtitle = "Fail MP3 dan WAV yang dijana di Studio akan disimpan kekal di sini.",
    actionPlay = "Main",
    actionPause = "Jeda",
    actionShare = "Kongsi",
    actionSaveToDevice = "Simpan",
    actionDelete = "Padam",
    settingsTitle = "Tetapan",
    settingsApiKeysSection = "Kunci API (BYOK)",
    settingsOpenAiKey = "Kunci API OpenAI (sk-...)",
    settingsGeminiKey = "Kunci API Gemini (AIza...)",
    settingsByokHint = "Disimpan secara tempatan dalam peranti anda sahaja. Tiada kunci API ditanam dalam APK.",
    settingsAppearanceSection = "Paparan & Bahasa",
    settingsThemeLabel = "Tema Aplikasi",
    themeSystem = "Sistem",
    themeLight = "Terang",
    themeDark = "Gelap",
    settingsLanguageLabel = "Bahasa Antaramuka",
    settingsUpdateSection = "Kemas Kini Aplikasi",
    settingsCheckUpdate = "Semak Kemas Kini",
    settingsCurrentVersion = "Versi",
    phase1ReadyBadge = "Asas Fasa 1 Sedia",
    phase1StudioDesc = "Asas Material 3, navigasi 3 tab, tema Emerald/Slate, dwibahasa EN/BM, mod 100% BYOK (tiada kunci API dalam APK), serta binaan APK split ABI GitHub Actions telah siap. Enjin TTS & kawalan Studio penuh akan ditambah pada Fasa 2 & 3.",
    phase1LibraryDesc = "Sejarah audio kekal, pemain audio terbina, eksport MediaStore, dan butang Kongsi terus akan diaktifkan pada Fasa 2 & 3.",
    phase1UpdatePlaceholder = "Kemas kini manual melalui version.json (pilih ABI automatik, muat turun screen-off & auto-pasang bebas freeze) dijadualkan pada Fasa 4."
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.EN -> EnglishStrings
    AppLanguage.MS -> MalayStrings
}

val LocalAppStrings = compositionLocalOf { EnglishStrings }
