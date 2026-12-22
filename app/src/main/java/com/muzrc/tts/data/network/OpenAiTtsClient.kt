package com.muzrc.tts.data.network

import com.muzrc.tts.data.model.TtsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class OpenAiTtsClient(private val httpClient: OkHttpClient) {

    suspend fun synthesizeToMp3(
        apiKey: String,
        text: String,
        model: String,
        voice: String,
        speed: Float,
        instructions: String? = null
    ): TtsResult<ByteArray> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanText = text.trim()

        if (cleanKey.isBlank()) {
            return@withContext TtsResult.Error("OpenAI API key is missing. Add your key in Settings.")
        }
        if (cleanText.isBlank()) {
            return@withContext TtsResult.Error("Script text cannot be empty.")
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("voice", voice)
            put("input", cleanText)
            put("speed", speed.coerceIn(0.25f, 4.0f).toDouble())
            put("response_format", "mp3")
            if (model == "gpt-4o-mini-tts" && !instructions.isNullOrBlank()) {
                put("instructions", instructions.trim())
            }
        }

        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(ENDPOINT)
            .header("Authorization", "Bearer $cleanKey")
            .header("Content-Type", "application/json")
            .post(requestBody)
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val bytes = response.body?.bytes()
                if (!response.isSuccessful) {
                    val serverMsg = extractErrorMessage(bytes)
                    val friendly = when (response.code) {
                        401 -> "Invalid or expired OpenAI API key (401)."
                        429 -> "OpenAI rate limit or credit quota exceeded (429)."
                        else -> serverMsg ?: "OpenAI API error (${response.code})."
                    }
                    return@withContext TtsResult.Error(friendly, response.code)
                }

                if (bytes == null || bytes.isEmpty()) {
                    return@withContext TtsResult.Error("OpenAI returned an empty audio response.")
                }

                TtsResult.Success(bytes)
            }
        } catch (e: Exception) {
            TtsResult.Error(e.localizedMessage ?: "Failed to connect to OpenAI API.")
        }
    }

    private fun extractErrorMessage(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        return runCatching {
            val json = JSONObject(bytes.toString(Charsets.UTF_8))
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    companion object {
        private const val ENDPOINT = "https://api.openai.com/v1/audio/speech"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
