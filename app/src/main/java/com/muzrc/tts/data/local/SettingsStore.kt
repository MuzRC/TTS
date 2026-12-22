package com.muzrc.tts.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.muzrc.tts.data.model.AppSettings
import com.muzrc.tts.data.model.PronunciationRule
import com.muzrc.tts.data.model.ScriptTemplate
import com.muzrc.tts.data.model.TtsCatalog
import com.muzrc.tts.data.model.TtsEngine
import com.muzrc.tts.ui.i18n.AppLanguage
import com.muzrc.tts.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "suaratts_pro_settings"
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val SELECTED_ENGINE = stringPreferencesKey("selected_engine")
        val OPENAI_MODEL = stringPreferencesKey("openai_model")
        val OPENAI_VOICE = stringPreferencesKey("openai_voice")
        val OPENAI_SPEED = floatPreferencesKey("openai_speed")
        val OPENAI_INSTRUCTIONS = stringPreferencesKey("openai_instructions")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GEMINI_VOICE = stringPreferencesKey("gemini_voice")
        val GEMINI_STYLE = stringPreferencesKey("gemini_style")
        val OFFLINE_VOICE_NAME = stringPreferencesKey("offline_voice_name")
        val OFFLINE_RATE = floatPreferencesKey("offline_rate")
        val OFFLINE_PITCH = floatPreferencesKey("offline_pitch")
        val DRAFT_SCRIPT = stringPreferencesKey("draft_script")
        val APPLY_PRONUNCIATION = booleanPreferencesKey("apply_pronunciation")
        val TEMPLATES_JSON = stringPreferencesKey("templates_json")
        val PRONUNCIATION_JSON = stringPreferencesKey("pronunciation_json")
    }

    private val safePreferences: Flow<Preferences> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val settingsFlow: Flow<AppSettings> = safePreferences.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val storedGeminiModel = prefs[Keys.GEMINI_MODEL]
        val resolvedGeminiModel = if (
            !storedGeminiModel.isNullOrBlank() &&
            TtsCatalog.geminiModels.any { it.id == storedGeminiModel }
        ) {
            storedGeminiModel
        } else {
            TtsCatalog.DEFAULT_GEMINI_TTS_MODEL
        }

        AppSettings(
            themeMode = theme,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            openAiApiKey = prefs[Keys.OPENAI_API_KEY].orEmpty(),
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            selectedEngine = TtsEngine.fromId(prefs[Keys.SELECTED_ENGINE]),
            openAiModel = prefs[Keys.OPENAI_MODEL] ?: "gpt-4o-mini-tts",
            openAiVoice = prefs[Keys.OPENAI_VOICE] ?: "onyx",
            openAiSpeed = prefs[Keys.OPENAI_SPEED] ?: 0.88f,
            openAiInstructions = prefs[Keys.OPENAI_INSTRUCTIONS].orEmpty(),
            geminiModel = resolvedGeminiModel,
            geminiVoice = prefs[Keys.GEMINI_VOICE] ?: "Charon",
            geminiStyle = prefs[Keys.GEMINI_STYLE].orEmpty(),
            offlineVoiceName = prefs[Keys.OFFLINE_VOICE_NAME].orEmpty(),
            offlineRate = prefs[Keys.OFFLINE_RATE] ?: 0.85f,
            offlinePitch = prefs[Keys.OFFLINE_PITCH] ?: 0.75f,
            draftScript = prefs[Keys.DRAFT_SCRIPT].orEmpty(),
            applyPronunciationRules = prefs[Keys.APPLY_PRONUNCIATION] ?: true
        )
    }

    // Templates start completely empty (no pre-populated scripts)
    val templatesFlow: Flow<List<ScriptTemplate>> = safePreferences.map { prefs ->
        parseTemplates(prefs[Keys.TEMPLATES_JSON])
    }

    // Pronunciation dictionary starts completely empty
    val pronunciationRulesFlow: Flow<List<PronunciationRule>> = safePreferences.map { prefs ->
        parsePronunciationRules(prefs[Keys.PRONUNCIATION_JSON])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setOpenAiApiKey(apiKey: String) {
        context.settingsDataStore.edit { it[Keys.OPENAI_API_KEY] = apiKey.trim() }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.settingsDataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun setSelectedEngine(engine: TtsEngine) {
        context.settingsDataStore.edit { it[Keys.SELECTED_ENGINE] = engine.id }
    }

    suspend fun setGeminiModel(model: String) {
        val validId = TtsCatalog.geminiModelById(model).id
        context.settingsDataStore.edit { it[Keys.GEMINI_MODEL] = validId }
    }

    suspend fun updateOpenAiConfig(
        model: String,
        voice: String,
        speed: Float,
        instructions: String
    ) {
        context.settingsDataStore.edit {
            it[Keys.OPENAI_MODEL] = model
            it[Keys.OPENAI_VOICE] = voice
            it[Keys.OPENAI_SPEED] = speed.coerceIn(0.25f, 4.0f)
            it[Keys.OPENAI_INSTRUCTIONS] = instructions
        }
    }

    suspend fun updateGeminiConfig(
        model: String,
        voice: String,
        style: String
    ) {
        val validModelId = TtsCatalog.geminiModelById(model).id
        context.settingsDataStore.edit {
            it[Keys.GEMINI_MODEL] = validModelId
            it[Keys.GEMINI_VOICE] = voice
            it[Keys.GEMINI_STYLE] = style
        }
    }

    suspend fun updateOfflineConfig(
        voiceName: String,
        rate: Float,
        pitch: Float
    ) {
        context.settingsDataStore.edit {
            it[Keys.OFFLINE_VOICE_NAME] = voiceName
            it[Keys.OFFLINE_RATE] = rate.coerceIn(0.5f, 2.0f)
            it[Keys.OFFLINE_PITCH] = pitch.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun setDraftScript(script: String) {
        context.settingsDataStore.edit { it[Keys.DRAFT_SCRIPT] = script }
    }

    suspend fun setApplyPronunciationRules(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.APPLY_PRONUNCIATION] = enabled }
    }

    suspend fun saveTemplate(template: ScriptTemplate) {
        context.settingsDataStore.edit { prefs ->
            val current = parseTemplates(prefs[Keys.TEMPLATES_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == template.id }
            if (idx >= 0) {
                current[idx] = template
            } else {
                current.add(0, template)
            }
            prefs[Keys.TEMPLATES_JSON] = encodeTemplates(current)
        }
    }

    suspend fun deleteTemplate(id: String) {
        context.settingsDataStore.edit { prefs ->
            val current = parseTemplates(prefs[Keys.TEMPLATES_JSON]).filterNot { it.id == id }
            prefs[Keys.TEMPLATES_JSON] = encodeTemplates(current)
        }
    }

    suspend fun savePronunciationRule(rule: PronunciationRule) {
        context.settingsDataStore.edit { prefs ->
            val current = parsePronunciationRules(prefs[Keys.PRONUNCIATION_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == rule.id }
            if (idx >= 0) {
                current[idx] = rule
            } else {
                current.add(0, rule)
            }
            prefs[Keys.PRONUNCIATION_JSON] = encodePronunciationRules(current)
        }
    }

    suspend fun togglePronunciationRule(id: String, enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            val current = parsePronunciationRules(prefs[Keys.PRONUNCIATION_JSON]).map {
                if (it.id == id) it.copy(enabled = enabled) else it
            }
            prefs[Keys.PRONUNCIATION_JSON] = encodePronunciationRules(current)
        }
    }

    suspend fun deletePronunciationRule(id: String) {
        context.settingsDataStore.edit { prefs ->
            val current = parsePronunciationRules(prefs[Keys.PRONUNCIATION_JSON]).filterNot { it.id == id }
            prefs[Keys.PRONUNCIATION_JSON] = encodePronunciationRules(current)
        }
    }

    private fun parseTemplates(raw: String?): List<ScriptTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ScriptTemplate(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            content = obj.getString("content"),
                            updatedAt = obj.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeTemplates(list: List<ScriptTemplate>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("content", item.content)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun parsePronunciationRules(raw: String?): List<PronunciationRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        PronunciationRule(
                            id = obj.getString("id"),
                            find = obj.getString("find"),
                            replaceWith = obj.getString("replaceWith"),
                            ignoreCase = obj.optBoolean("ignoreCase", true),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePronunciationRules(list: List<PronunciationRule>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("find", item.find)
                    put("replaceWith", item.replaceWith)
                    put("ignoreCase", item.ignoreCase)
                    put("enabled", item.enabled)
                }
            )
        }
        return arr.toString()
    }
}
