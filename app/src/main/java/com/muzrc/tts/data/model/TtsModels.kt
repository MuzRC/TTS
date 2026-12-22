package com.muzrc.tts.data.model

import com.muzrc.tts.ui.i18n.AppLanguage
import com.muzrc.tts.ui.theme.ThemeMode

enum class TtsEngine(
    val id: String,
    val fileExtension: String,
    val mimeType: String
) {
    OPENAI("openai", "mp3", "audio/mpeg"),
    GEMINI("gemini", "wav", "audio/wav"),
    OFFLINE("offline", "wav", "audio/wav");

    companion object {
        fun fromId(id: String?): TtsEngine {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OPENAI
        }
    }
}

enum class VoiceGender {
    MALE,
    FEMALE
}

data class VoiceOption(
    val id: String,
    val name: String,
    val gender: VoiceGender,
    val descEn: String,
    val descMs: String
) {
    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> descEn
        AppLanguage.MS -> descMs
    }
}

data class OpenAiModelOption(
    val id: String,
    val labelEn: String,
    val labelMs: String,
    val supportsInstructions: Boolean
) {
    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> labelEn
        AppLanguage.MS -> labelMs
    }
}

data class GeminiModelOption(
    val id: String,
    val labelEn: String,
    val labelMs: String,
    val usesSpeechMetadata: Boolean
) {
    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> labelEn
        AppLanguage.MS -> labelMs
    }
}

object TtsCatalog {

    const val DEFAULT_GEMINI_TTS_MODEL = "gemini-3.8-flash-tts"
    const val GEMINI_TTS_MODEL = DEFAULT_GEMINI_TTS_MODEL

    const val DEFAULT_OPENAI_INSTRUCTIONS_MALE_MS =
        "Baca dalam Bahasa Melayu Malaysia dengan suara lelaki yang tenang, dalam, jelas, berwibawa, tidak terlalu laju, dan berikan jeda ringkas selepas setiap perenggan."
    const val DEFAULT_OPENAI_INSTRUCTIONS_FEMALE_MS =
        "Baca dalam Bahasa Melayu Malaysia dengan suara perempuan yang tenang, lembut, jelas, profesional, tidak terlalu laju, dan berikan jeda ringkas selepas setiap perenggan."
    const val DEFAULT_OPENAI_INSTRUCTIONS_MALE_EN =
        "Read clearly with a calm, deep, natural male voice at a steady pace, adding a brief pause after each paragraph."
    const val DEFAULT_OPENAI_INSTRUCTIONS_FEMALE_EN =
        "Read clearly with a calm, warm, natural female voice at a steady pace, adding a brief pause after each paragraph."

    // Style descriptors for Gemini 3.8 TTS (sent via speechMetadata.style, never read aloud)
    const val DEFAULT_GEMINI_38_STYLE_MALE_MS =
        "Bahasa Melayu Malaysia, suara lelaki dewasa yang jelas, dalam, tenang, rasmi, dan tidak terlalu laju"
    const val DEFAULT_GEMINI_38_STYLE_FEMALE_MS =
        "Bahasa Melayu Malaysia, suara perempuan dewasa yang jelas, lembut, tenang, rasmi, dan tidak terlalu laju"
    const val DEFAULT_GEMINI_38_STYLE_MALE_EN =
        "Deep, calm, clear, natural adult male voice at a steady pace"
    const val DEFAULT_GEMINI_38_STYLE_FEMALE_EN =
        "Warm, calm, clear, natural adult female voice at a steady pace"

    // Prompt prefixes for legacy Gemini 2.5 & 3.1 TTS models
    const val DEFAULT_GEMINI_STYLE_MALE_MS =
        "Baca teks berikut dalam Bahasa Melayu Malaysia dengan suara lelaki yang jelas, dalam, tenang, rasmi, dan tidak terlalu laju:"
    const val DEFAULT_GEMINI_STYLE_FEMALE_MS =
        "Baca teks berikut dalam Bahasa Melayu Malaysia dengan suara perempuan yang jelas, lembut, tenang, rasmi, dan tidak terlalu laju:"
    const val DEFAULT_GEMINI_STYLE_MALE_EN =
        "Read the following text clearly with a deep, calm, natural adult male voice at a steady pace:"
    const val DEFAULT_GEMINI_STYLE_FEMALE_EN =
        "Read the following text clearly with a warm, calm, natural adult female voice at a steady pace:"

    val openAiModels: List<OpenAiModelOption> = listOf(
        OpenAiModelOption(
            id = "gpt-4o-mini-tts",
            labelEn = "gpt-4o-mini-tts (Recommended + Style Instructions)",
            labelMs = "gpt-4o-mini-tts (Disyorkan + Arahan Nada)",
            supportsInstructions = true
        ),
        OpenAiModelOption(
            id = "tts-1",
            labelEn = "tts-1 (Fast)",
            labelMs = "tts-1 (Pantas)",
            supportsInstructions = false
        ),
        OpenAiModelOption(
            id = "tts-1-hd",
            labelEn = "tts-1-hd (High Quality)",
            labelMs = "tts-1-hd (Kualiti Tinggi)",
            supportsInstructions = false
        )
    )

    val geminiModels: List<GeminiModelOption> = listOf(
        GeminiModelOption(
            id = "gemini-3.8-flash-tts",
            labelEn = "Gemini 3.8 Flash TTS (Recommended • Studio Quality)",
            labelMs = "Gemini 3.8 Flash TTS (Disyorkan • Kualiti Studio)",
            usesSpeechMetadata = true
        ),
        GeminiModelOption(
            id = "gemini-3.8-flash-lite-tts",
            labelEn = "Gemini 3.8 Flash-Lite TTS (Fast & Efficient)",
            labelMs = "Gemini 3.8 Flash-Lite TTS (Pantas & Ringan)",
            usesSpeechMetadata = true
        ),
        GeminiModelOption(
            id = "gemini-3.1-flash-tts-preview",
            labelEn = "Gemini 3.1 Flash TTS (Preview)",
            labelMs = "Gemini 3.1 Flash TTS (Pratonton)",
            usesSpeechMetadata = false
        ),
        GeminiModelOption(
            id = "gemini-2.5-flash-preview-tts",
            labelEn = "Gemini 2.5 Flash TTS (Legacy • Retires Jan 2027)",
            labelMs = "Gemini 2.5 Flash TTS (Legasi • Tamat Jan 2027)",
            usesSpeechMetadata = false
        )
    )

    val openAiVoices: List<VoiceOption> = listOf(
        // Male voices
        VoiceOption("onyx", "Onyx", VoiceGender.MALE, "Deep & authoritative", "Lelaki dalam & tegas"),
        VoiceOption("echo", "Echo", VoiceGender.MALE, "Calm & clear", "Lelaki tenang & jelas"),
        VoiceOption("ash", "Ash", VoiceGender.MALE, "Professional & crisp", "Lelaki profesional"),
        VoiceOption("fable", "Fable", VoiceGender.MALE, "Expressive storyteller", "Lelaki bercerita"),
        VoiceOption("ballad", "Ballad", VoiceGender.MALE, "Warm & smooth", "Lelaki mesra & lembut"),
        // Female voices
        VoiceOption("nova", "Nova", VoiceGender.FEMALE, "Clear & bright", "Perempuan jelas & ceria"),
        VoiceOption("shimmer", "Shimmer", VoiceGender.FEMALE, "Soft & warm", "Perempuan lembut & mesra"),
        VoiceOption("alloy", "Alloy", VoiceGender.FEMALE, "Balanced & neutral", "Perempuan seimbang"),
        VoiceOption("coral", "Coral", VoiceGender.FEMALE, "Expressive & natural", "Perempuan ekspresif"),
        VoiceOption("sage", "Sage", VoiceGender.FEMALE, "Calm & composed", "Perempuan tenang & yakin")
    )

    val geminiVoices: List<VoiceOption> = listOf(
        // Male voices
        VoiceOption("Charon", "Charon", VoiceGender.MALE, "Calm & deep", "Lelaki tenang & dalam"),
        VoiceOption("Orus", "Orus", VoiceGender.MALE, "Firm & formal", "Lelaki tegas & rasmi"),
        VoiceOption("Fenrir", "Fenrir", VoiceGender.MALE, "Strong & bold", "Lelaki kuat & berwibawa"),
        VoiceOption("Puck", "Puck", VoiceGender.MALE, "Casual & upbeat", "Lelaki santai & ceria"),
        VoiceOption("Alnilam", "Alnilam", VoiceGender.MALE, "Steady & clear", "Lelaki mantap & jelas"),
        // Female voices
        VoiceOption("Kore", "Kore", VoiceGender.FEMALE, "Firm & articulate", "Perempuan tegas & jelas"),
        VoiceOption("Aoede", "Aoede", VoiceGender.FEMALE, "Warm & breezy", "Perempuan lembut & mesra"),
        VoiceOption("Leda", "Leda", VoiceGender.FEMALE, "Fresh & clear", "Perempuan segar & jelas"),
        VoiceOption("Zephyr", "Zephyr", VoiceGender.FEMALE, "Bright & lively", "Perempuan ceria & bertenaga"),
        VoiceOption("Callirrhoe", "Callirrhoe", VoiceGender.FEMALE, "Calm & soothing", "Perempuan tenang & lembut")
    )

    fun geminiModelById(modelId: String): GeminiModelOption {
        return geminiModels.firstOrNull { it.id.equals(modelId, ignoreCase = true) }
            ?: geminiModels.first()
    }

    fun openAiVoiceGender(voiceId: String): VoiceGender {
        return openAiVoices.firstOrNull { it.id.equals(voiceId, ignoreCase = true) }?.gender
            ?: VoiceGender.MALE
    }

    fun geminiVoiceGender(voiceName: String): VoiceGender {
        return geminiVoices.firstOrNull { it.id.equals(voiceName, ignoreCase = true) }?.gender
            ?: VoiceGender.MALE
    }

    fun defaultOpenAiInstructions(
        language: AppLanguage,
        voiceId: String = "onyx"
    ): String {
        val isMale = openAiVoiceGender(voiceId) == VoiceGender.MALE
        return when (language) {
            AppLanguage.EN -> if (isMale) DEFAULT_OPENAI_INSTRUCTIONS_MALE_EN else DEFAULT_OPENAI_INSTRUCTIONS_FEMALE_EN
            AppLanguage.MS -> if (isMale) DEFAULT_OPENAI_INSTRUCTIONS_MALE_MS else DEFAULT_OPENAI_INSTRUCTIONS_FEMALE_MS
        }
    }

    fun defaultGeminiStyle(
        language: AppLanguage,
        voiceName: String = "Charon",
        modelId: String = DEFAULT_GEMINI_TTS_MODEL
    ): String {
        val isMale = geminiVoiceGender(voiceName) == VoiceGender.MALE
        val usesMetadata = geminiModelById(modelId).usesSpeechMetadata
        return if (usesMetadata) {
            when (language) {
                AppLanguage.EN -> if (isMale) DEFAULT_GEMINI_38_STYLE_MALE_EN else DEFAULT_GEMINI_38_STYLE_FEMALE_EN
                AppLanguage.MS -> if (isMale) DEFAULT_GEMINI_38_STYLE_MALE_MS else DEFAULT_GEMINI_38_STYLE_FEMALE_MS
            }
        } else {
            when (language) {
                AppLanguage.EN -> if (isMale) DEFAULT_GEMINI_STYLE_MALE_EN else DEFAULT_GEMINI_STYLE_FEMALE_EN
                AppLanguage.MS -> if (isMale) DEFAULT_GEMINI_STYLE_MALE_MS else DEFAULT_GEMINI_STYLE_FEMALE_MS
            }
        }
    }
}

data class ScriptTemplate(
    val id: String,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class PronunciationRule(
    val id: String,
    val find: String,
    val replaceWith: String,
    val ignoreCase: Boolean = true,
    val enabled: Boolean = true
)

data class AudioRecord(
    val id: String,
    val fileName: String,
    val filePath: String,
    val engine: TtsEngine,
    val voiceName: String,
    val modelName: String,
    val scriptPreview: String,
    val extension: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val createdAt: Long
)

data class DeviceTtsVoice(
    val name: String,
    val localeTag: String,
    val displayLabel: String,
    val isNetworkRequired: Boolean,
    val quality: Int,
    val priorityScore: Int
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.fromCode(null),
    val openAiApiKey: String = "",
    val geminiApiKey: String = "",
    val selectedEngine: TtsEngine = TtsEngine.OPENAI,
    val openAiModel: String = "gpt-4o-mini-tts",
    val openAiVoice: String = "onyx",
    val openAiSpeed: Float = 0.88f,
    val openAiInstructions: String = "",
    val geminiModel: String = TtsCatalog.DEFAULT_GEMINI_TTS_MODEL,
    val geminiVoice: String = "Charon",
    val geminiStyle: String = "",
    val offlineVoiceName: String = "",
    val offlineRate: Float = 0.85f,
    val offlinePitch: Float = 0.75f,
    val draftScript: String = "",
    val applyPronunciationRules: Boolean = true
)

sealed class TtsResult<out T> {
    data class Success<T>(val data: T) : TtsResult<T>()
    data class Error(val message: String, val httpCode: Int? = null) : TtsResult<Nothing>()
}
