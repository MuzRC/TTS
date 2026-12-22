package com.muzrc.tts.data.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.muzrc.tts.data.model.DeviceTtsVoice
import com.muzrc.tts.data.model.TtsResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

class OfflineTtsEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var initDeferred = CompletableDeferred<Boolean>()
    private val voiceMap = ConcurrentHashMap<String, Voice>()
    private val exportCallbacks = ConcurrentHashMap<String, (Result<Unit>) -> Unit>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<DeviceTtsVoice>>(emptyList())
    val availableVoices: StateFlow<List<DeviceTtsVoice>> = _availableVoices.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _paragraphs = MutableStateFlow<List<String>>(emptyList())
    val paragraphs: StateFlow<List<String>> = _paragraphs.asStateFlow()

    private val _currentParagraphIndex = MutableStateFlow(-1)
    val currentParagraphIndex: StateFlow<Int> = _currentParagraphIndex.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    @Volatile
    private var activeSpeechLines: List<String> = emptyList()
    @Volatile
    private var activeSpeechIndex: Int = 0
    @Volatile
    private var activeSessionId: String = ""

    fun initialize() {
        if (tts != null) return
        initDeferred = CompletableDeferred()
        tts = TextToSpeech(context.applicationContext) { status ->
            val ok = status == TextToSpeech.SUCCESS
            _isReady.value = ok
            if (ok) {
                attachListener()
                refreshVoices()
            }
            if (!initDeferred.isCompleted) {
                initDeferred.complete(ok)
            }
        }
    }

    private suspend fun ensureInitialized(): Boolean {
        if (tts == null) initialize()
        return initDeferred.await()
    }

    private fun attachListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId != null && utteranceId.startsWith("PLAY_")) {
                    val idx = utteranceId.substringAfterLast("_").toIntOrNull()
                    if (idx != null) {
                        _currentParagraphIndex.value = idx
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == null) return
                val exportCb = exportCallbacks.remove(utteranceId)
                if (exportCb != null) {
                    exportCb(Result.success(Unit))
                    return
                }
                if (utteranceId.startsWith("PLAY_${activeSessionId}_")) {
                    activeSpeechIndex++
                    speakNextLine()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleError(utteranceId, "Offline TTS error")
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleError(utteranceId, "Offline TTS error (code $errorCode)")
            }

            private fun handleError(utteranceId: String?, message: String) {
                if (utteranceId != null) {
                    val exportCb = exportCallbacks.remove(utteranceId)
                    if (exportCb != null) {
                        exportCb(Result.failure(IllegalStateException(message)))
                        return
                    }
                }
                _isSpeaking.value = false
                _currentParagraphIndex.value = -1
            }
        })
    }

    fun refreshVoices() {
        val engine = tts ?: return
        val systemVoices = runCatching { engine.voices }.getOrNull().orEmpty()
        voiceMap.clear()

        val mapped = systemVoices.map { voice ->
            voiceMap[voice.name] = voice
            val tag = voice.locale?.toLanguageTag().orEmpty()
            val lower = tag.lowercase(Locale.ROOT)
            val score = when {
                lower == "ms-my" || lower == "ms_my" -> 100
                lower.startsWith("ms") -> 80
                lower == "id-id" || lower == "id_id" -> 50
                lower.startsWith("id") -> 40
                lower.startsWith("en") -> 20
                else -> 0
            }
            val localeName = voice.locale?.displayName?.takeIf { it.isNotBlank() } ?: tag
            val suffix = if (voice.isNetworkConnectionRequired) " [Net]" else " [Offline]"
            DeviceTtsVoice(
                name = voice.name,
                localeTag = tag,
                displayLabel = "$localeName • ${voice.name}$suffix",
                isNetworkRequired = voice.isNetworkConnectionRequired,
                quality = voice.quality,
                priorityScore = score
            )
        }.sortedWith(
            compareByDescending<DeviceTtsVoice> { it.priorityScore }
                .thenBy { it.isNetworkRequired }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        )

        _availableVoices.value = mapped
    }

    fun speakParagraphs(
        text: String,
        voiceName: String?,
        rate: Float,
        pitch: Float
    ): Boolean {
        val engine = tts
        if (engine == null || !_isReady.value) return false

        val lines = text.split(Regex("\\n+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.isEmpty()) return false

        stop()
        applyVoiceConfig(engine, voiceName, rate, pitch)

        activeSessionId = UUID.randomUUID().toString().take(8)
        activeSpeechLines = lines
        activeSpeechIndex = 0
        _paragraphs.value = lines
        _isSpeaking.value = true
        speakNextLine()
        return true
    }

    private fun speakNextLine() {
        val engine = tts ?: return
        if (!_isSpeaking.value) return
        if (activeSpeechIndex >= activeSpeechLines.size) {
            _isSpeaking.value = false
            _currentParagraphIndex.value = -1
            return
        }

        val idx = activeSpeechIndex
        val line = activeSpeechLines[idx]
        _currentParagraphIndex.value = idx
        val utteranceId = "PLAY_${activeSessionId}_$idx"
        engine.speak(line, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        activeSessionId = ""
        activeSpeechLines = emptyList()
        activeSpeechIndex = 0
        _isSpeaking.value = false
        _currentParagraphIndex.value = -1
        runCatching { tts?.stop() }
    }

    suspend fun synthesizeToWavFile(
        text: String,
        voiceName: String?,
        rate: Float,
        pitch: Float,
        outputFile: File
    ): TtsResult<File> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext TtsResult.Error("Script text cannot be empty.")
        }

        val ready = ensureInitialized()
        val engine = tts
        if (!ready || engine == null) {
            return@withContext TtsResult.Error("Android Offline TextToSpeech engine is not available.")
        }

        _isExporting.value = true
        try {
            stop()
            applyVoiceConfig(engine, voiceName, rate, pitch)

            val maxChunkLen = (TextToSpeech.getMaxSpeechInputLength() - 120).coerceIn(1000, 3800)
            val chunks = splitIntoChunks(cleanText, maxChunkLen)

            if (chunks.size == 1) {
                val singleResult = synthesizeChunk(engine, chunks.first(), outputFile)
                if (singleResult.isFailure) {
                    return@withContext TtsResult.Error(
                        singleResult.exceptionOrNull()?.message ?: "Failed to export offline WAV."
                    )
                }
            } else {
                val tempFiles = mutableListOf<File>()
                try {
                    chunks.forEachIndexed { index, chunk ->
                        val tempFile = File(
                            context.cacheDir,
                            "tts_chunk_${System.currentTimeMillis()}_$index.wav"
                        )
                        val chunkRes = synthesizeChunk(engine, chunk, tempFile)
                        if (chunkRes.isFailure) {
                            return@withContext TtsResult.Error(
                                chunkRes.exceptionOrNull()?.message ?: "Failed to export offline WAV chunk."
                            )
                        }
                        tempFiles.add(tempFile)
                    }
                    val merged = WavEncoder.mergeWavFiles(tempFiles, outputFile)
                    if (!merged) {
                        return@withContext TtsResult.Error("Failed to merge offline WAV chunks.")
                    }
                } finally {
                    tempFiles.forEach { runCatching { it.delete() } }
                }
            }

            if (!outputFile.exists() || outputFile.length() == 0L) {
                return@withContext TtsResult.Error("Exported WAV file is empty.")
            }

            TtsResult.Success(outputFile)
        } catch (e: Exception) {
            TtsResult.Error(e.localizedMessage ?: "Offline WAV export failed.")
        } finally {
            _isExporting.value = false
        }
    }

    private suspend fun synthesizeChunk(
        engine: TextToSpeech,
        chunk: String,
        targetFile: File
    ): Result<Unit> = suspendCancellableCoroutine { cont ->
        val utteranceId = "EXPORT_${UUID.randomUUID()}"
        exportCallbacks[utteranceId] = { result ->
            if (cont.isActive) cont.resume(result)
        }
        cont.invokeOnCancellation {
            exportCallbacks.remove(utteranceId)
            runCatching { engine.stop() }
        }
        val params = Bundle()
        val code = engine.synthesizeToFile(chunk, params, targetFile, utteranceId)
        if (code != TextToSpeech.SUCCESS) {
            exportCallbacks.remove(utteranceId)
            if (cont.isActive) {
                cont.resume(Result.failure(IllegalStateException("TTS synthesizeToFile failed (code $code)")))
            }
        }
    }

    private fun applyVoiceConfig(
        engine: TextToSpeech,
        voiceName: String?,
        rate: Float,
        pitch: Float
    ) {
        val selected = voiceName?.takeIf { it.isNotBlank() }?.let { voiceMap[it] }
        if (selected != null) {
            engine.voice = selected
        } else {
            val malayFallback = Locale.forLanguageTag("ms-MY")
            val res = engine.setLanguage(malayFallback)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
        }
        engine.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val chunks = mutableListOf<String>()
        val paragraphs = text.split(Regex("\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        val current = StringBuilder()

        for (para in paragraphs) {
            if (para.length > maxLen) {
                if (current.isNotEmpty()) {
                    chunks.add(current.toString().trim())
                    current.clear()
                }
                var start = 0
                while (start < para.length) {
                    val end = (start + maxLen).coerceAtMost(para.length)
                    chunks.add(para.substring(start, end).trim())
                    start = end
                }
            } else if (current.length + para.length + 1 > maxLen) {
                chunks.add(current.toString().trim())
                current.clear()
                current.append(para)
            } else {
                if (current.isNotEmpty()) current.append("\n")
                current.append(para)
            }
        }
        if (current.isNotEmpty()) {
            chunks.add(current.toString().trim())
        }
        return chunks
    }

    fun release() {
        stop()
        exportCallbacks.clear()
        runCatching { tts?.shutdown() }
        tts = null
        _isReady.value = false
    }
}
