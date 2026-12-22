package com.muzrc.tts.data.network

import android.util.Base64
import com.muzrc.tts.data.audio.WavEncoder
import com.muzrc.tts.data.model.TtsCatalog
import com.muzrc.tts.data.model.TtsResult
import com.muzrc.tts.data.model.VoiceGender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class GeminiTtsClient(private val httpClient: OkHttpClient) {

    suspend fun synthesizeToWav(
        apiKey: String,
        text: String,
        voiceName: String,
        styleInstruction: String? = null,
        model: String = TtsCatalog.DEFAULT_GEMINI_TTS_MODEL
    ): TtsResult<ByteArray> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanText = text.trim()

        if (cleanKey.isBlank()) {
            return@withContext TtsResult.Error("Gemini API key is missing. Add your key in Settings.")
        }
        if (cleanText.isBlank()) {
            return@withContext TtsResult.Error("Script text cannot be empty.")
        }

        val modelOption = TtsCatalog.geminiModelById(model)
        val resolvedModelId = modelOption.id
        val voiceGender = TtsCatalog.geminiVoiceGender(voiceName)

        val partJson = if (modelOption.usesSpeechMetadata) {
            // Gemini 3.8 TTS reads `text` verbatim; keep delivery style strictly in `speechMetadata.style`
            val styleText = buildSpeechMetadataStyle(
                styleInstruction = styleInstruction,
                gender = voiceGender
            )
            JSONObject().apply {
                put("text", cleanText)
                if (styleText.isNotBlank()) {
                    put("speechMetadata", JSONObject().put("style", styleText))
                }
            }
        } else {
            // Legacy Gemini 2.5 & 3.1 TTS use prompt prefix + low temperature to prevent voice drift
            val combinedText = buildLegacyAnchoredPrompt(
                cleanText = cleanText,
                styleInstruction = styleInstruction,
                gender = voiceGender
            )
            JSONObject().put("text", combinedText)
        }

        val generationConfigJson = JSONObject().apply {
            if (!modelOption.usesSpeechMetadata) {
                put("temperature", LEGACY_VOICE_LOCK_TEMPERATURE)
            }
            put("responseModalities", JSONArray().put("AUDIO"))
            put(
                "speechConfig",
                JSONObject().put(
                    "voiceConfig",
                    JSONObject().put(
                        "prebuiltVoiceConfig",
                        JSONObject().put("voiceName", voiceName)
                    )
                )
            )
        }

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(partJson))
                    }
                )
            )
            put("generationConfig", generationConfigJson)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$resolvedModelId:generateContent"
        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", cleanKey)
            .header("Content-Type", "application/json")
            .post(requestBody)
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverMsg = extractErrorMessage(rawBody)
                    val friendly = when (response.code) {
                        400 -> serverMsg ?: "Invalid Gemini TTS request (400)."
                        401, 403 -> "Invalid or unauthorized Gemini API key (${response.code})."
                        429 -> "Rate limit / daily quota reached for $resolvedModelId (429). Switch to another Gemini TTS model to use its separate 10 RPD quota."
                        else -> serverMsg ?: "Gemini API error (${response.code})."
                    }
                    return@withContext TtsResult.Error(friendly, response.code)
                }

                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates")
                val parts = candidates?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")

                var base64Audio: String? = null
                var mimeType: String? = null

                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val inlineData = parts.optJSONObject(i)?.optJSONObject("inlineData")
                        val data = inlineData?.optString("data")
                        if (!data.isNullOrBlank()) {
                            base64Audio = data
                            mimeType = inlineData.optString("mimeType")
                            break
                        }
                    }
                }

                if (base64Audio.isNullOrBlank()) {
                    return@withContext TtsResult.Error("Gemini API returned no audio data.")
                }

                val decodedBytes = Base64.decode(base64Audio, Base64.DEFAULT)
                if (decodedBytes.isEmpty()) {
                    return@withContext TtsResult.Error("Decoded Gemini audio is empty.")
                }

                val wavBytes = if (WavEncoder.isRiffWav(decodedBytes)) {
                    decodedBytes
                } else {
                    val sampleRate = WavEncoder.parseSampleRateFromMime(mimeType, 24000)
                    WavEncoder.pcm16ToWav(decodedBytes, sampleRate = sampleRate)
                }

                TtsResult.Success(wavBytes)
            }
        } catch (e: Exception) {
            TtsResult.Error(e.localizedMessage ?: "Failed to connect to Gemini API.")
        }
    }

    private fun buildSpeechMetadataStyle(
        styleInstruction: String?,
        gender: VoiceGender
    ): String {
        val genderAnchor = when (gender) {
            VoiceGender.MALE -> "consistent, clear, deep adult male voice"
            VoiceGender.FEMALE -> "consistent, clear, natural adult female voice"
        }
        val userStyle = styleInstruction?.trim()?.trimEnd(':')?.trim().orEmpty()
        return if (userStyle.isNotBlank()) {
            "$genderAnchor; $userStyle"
        } else {
            genderAnchor
        }
    }

    private fun buildLegacyAnchoredPrompt(
        cleanText: String,
        styleInstruction: String?,
        gender: VoiceGender
    ): String {
        val genderDirective = when (gender) {
            VoiceGender.MALE ->
                "Read the following script verbatim using a consistent, clear, deep adult male voice (masculine baritone tone) throughout. Never switch to a female voice."
            VoiceGender.FEMALE ->
                "Read the following script verbatim using a consistent, clear, natural adult female voice throughout. Never switch to a male voice."
        }
        val userStyle = styleInstruction?.trim().orEmpty()
        val header = if (userStyle.isNotBlank()) {
            "$genderDirective $userStyle"
        } else {
            genderDirective
        }
        return "$header\n\n$cleanText"
    }

    private fun extractErrorMessage(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    companion object {
        private const val LEGACY_VOICE_LOCK_TEMPERATURE = 0.2
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
