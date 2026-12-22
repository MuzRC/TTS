package com.muzrc.tts.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.muzrc.tts.data.audio.WavEncoder
import com.muzrc.tts.data.model.AudioRecord
import com.muzrc.tts.data.model.TtsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AudioLibraryRepository(private val context: Context) {

    private val mutex = Mutex()
    private val audioDir: File
        get() = File(context.filesDir, "audio").apply { if (!exists()) mkdirs() }
    private val indexFile: File
        get() = File(audioDir, "library_index.json")

    private val _records = MutableStateFlow<List<AudioRecord>>(emptyList())
    val records: StateFlow<List<AudioRecord>> = _records.asStateFlow()

    suspend fun loadRecords() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val loaded = readIndexUnlocked().filter { File(it.filePath).exists() }
            if (loaded.size != _records.value.size) {
                writeIndexUnlocked(loaded)
            }
            _records.value = loaded.sortedByDescending { it.createdAt }
        }
    }

    fun createOutputFile(engine: TtsEngine, voiceName: String): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeVoice = voiceName.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "voice" }
        val fileName = "suaratts_${engine.id}_${safeVoice}_$timestamp.${engine.fileExtension}"
        return File(audioDir, fileName)
    }

    suspend fun saveGeneratedBytes(
        bytes: ByteArray,
        engine: TtsEngine,
        voiceName: String,
        modelName: String,
        scriptText: String
    ): AudioRecord = withContext(Dispatchers.IO) {
        val targetFile = createOutputFile(engine, voiceName)
        FileOutputStream(targetFile).use { it.write(bytes) }
        registerExistingFile(targetFile, engine, voiceName, modelName, scriptText)
    }

    suspend fun registerExistingFile(
        file: File,
        engine: TtsEngine,
        voiceName: String,
        modelName: String,
        scriptText: String
    ): AudioRecord = withContext(Dispatchers.IO) {
        val durationMs = WavEncoder.readAudioDurationMs(file)
        val preview = scriptText.trim()
            .replace(Regex("\\s+"), " ")
            .take(110)

        val record = AudioRecord(
            id = UUID.randomUUID().toString(),
            fileName = file.name,
            filePath = file.absolutePath,
            engine = engine,
            voiceName = voiceName,
            modelName = modelName,
            scriptPreview = preview,
            extension = engine.fileExtension,
            mimeType = engine.mimeType,
            sizeBytes = file.length(),
            durationMs = durationMs,
            createdAt = System.currentTimeMillis()
        )

        mutex.withLock {
            val updated = (listOf(record) + readIndexUnlocked())
                .filter { File(it.filePath).exists() }
                .sortedByDescending { it.createdAt }
            writeIndexUnlocked(updated)
            _records.value = updated
        }
        record
    }

    suspend fun deleteRecord(id: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = readIndexUnlocked()
            val target = current.firstOrNull { it.id == id } ?: return@withLock false
            runCatching { File(target.filePath).delete() }
            val updated = current.filterNot { it.id == id }
            writeIndexUnlocked(updated)
            _records.value = updated.sortedByDescending { it.createdAt }
            true
        }
    }

    suspend fun clearAll(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = readIndexUnlocked()
            current.forEach { runCatching { File(it.filePath).delete() } }
            writeIndexUnlocked(emptyList())
            _records.value = emptyList()
            true
        }
    }

    fun getShareUri(record: AudioRecord): Uri {
        val file = File(record.filePath)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun readIndexUnlocked(): List<AudioRecord> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(indexFile.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AudioRecord(
                            id = obj.getString("id"),
                            fileName = obj.getString("fileName"),
                            filePath = obj.getString("filePath"),
                            engine = TtsEngine.fromId(obj.optString("engine")),
                            voiceName = obj.optString("voiceName", "Voice"),
                            modelName = obj.optString("modelName", ""),
                            scriptPreview = obj.optString("scriptPreview", ""),
                            extension = obj.optString("extension", "mp3"),
                            mimeType = obj.optString("mimeType", "audio/mpeg"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            durationMs = obj.optLong("durationMs", 0L),
                            createdAt = obj.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeIndexUnlocked(records: List<AudioRecord>) {
        val arr = JSONArray()
        records.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("fileName", item.fileName)
                    put("filePath", item.filePath)
                    put("engine", item.engine.id)
                    put("voiceName", item.voiceName)
                    put("modelName", item.modelName)
                    put("scriptPreview", item.scriptPreview)
                    put("extension", item.extension)
                    put("mimeType", item.mimeType)
                    put("sizeBytes", item.sizeBytes)
                    put("durationMs", item.durationMs)
                    put("createdAt", item.createdAt)
                }
            )
        }
        val tmpFile = File(audioDir, "library_index.json.tmp")
        tmpFile.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmpFile.renameTo(indexFile)) {
            indexFile.writeText(arr.toString(2), Charsets.UTF_8)
            tmpFile.delete()
        }
    }
}
