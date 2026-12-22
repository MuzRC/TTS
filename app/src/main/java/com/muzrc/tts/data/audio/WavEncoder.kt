package com.muzrc.tts.data.audio

import android.media.MediaMetadataRetriever
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavEncoder {

    private val RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

    fun parseSampleRateFromMime(mimeType: String?, defaultRate: Int = 24000): Int {
        if (mimeType.isNullOrBlank()) return defaultRate
        val match = RATE_REGEX.find(mimeType) ?: return defaultRate
        return match.groupValues.getOrNull(1)?.toIntOrNull()?.takeIf { it in 8000..192000 }
            ?: defaultRate
    }

    fun isRiffWav(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    fun pcm16ToWav(
        pcmBytes: ByteArray,
        sampleRate: Int = 24000,
        numChannels: Int = 1,
        bitsPerSample: Int = 16
    ): ByteArray {
        val byteRate = sampleRate * numChannels * (bitsPerSample / 8)
        val blockAlign = numChannels * (bitsPerSample / 8)
        val dataSize = pcmBytes.size
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1) // AudioFormat = 1 (PCM)
            putShort(numChannels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val output = ByteArray(header.size + pcmBytes.size)
        System.arraycopy(header, 0, output, 0, header.size)
        System.arraycopy(pcmBytes, 0, output, header.size, pcmBytes.size)
        return output
    }

    /**
     * Merges multiple PCM WAV files (generated with the same TTS voice/format) into one WAV file.
     */
    fun mergeWavFiles(inputFiles: List<File>, outputFile: File): Boolean {
        if (inputFiles.isEmpty()) return false
        if (inputFiles.size == 1) {
            inputFiles.first().copyTo(outputFile, overwrite = true)
            return true
        }

        var sampleRate = 24000
        var channels = 1
        var bitsPerSample = 16
        val pcmAccumulator = ByteArrayOutputStream()

        inputFiles.forEachIndexed { index, file ->
            val raw = file.readBytes()
            val parsed = extractWavData(raw) ?: return false
            if (index == 0) {
                sampleRate = parsed.sampleRate
                channels = parsed.channels
                bitsPerSample = parsed.bitsPerSample
            }
            pcmAccumulator.write(parsed.pcmData)
        }

        val merged = pcm16ToWav(
            pcmBytes = pcmAccumulator.toByteArray(),
            sampleRate = sampleRate,
            numChannels = channels,
            bitsPerSample = bitsPerSample
        )
        FileOutputStream(outputFile).use { it.write(merged) }
        return true
    }

    private data class ParsedWav(
        val sampleRate: Int,
        val channels: Int,
        val bitsPerSample: Int,
        val pcmData: ByteArray
    )

    private fun extractWavData(bytes: ByteArray): ParsedWav? {
        if (!isRiffWav(bytes) || bytes.size < 44) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 12
        var channels = 1
        var sampleRate = 24000
        var bitsPerSample = 16
        var pcmData: ByteArray? = null

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            val dataStart = offset + 8
            if (chunkSize < 0 || dataStart + chunkSize > bytes.size) break

            when (chunkId) {
                "fmt " -> if (chunkSize >= 16) {
                    channels = buf.getShort(dataStart + 2).toInt()
                    sampleRate = buf.getInt(dataStart + 4)
                    bitsPerSample = buf.getShort(dataStart + 14).toInt()
                }
                "data" -> {
                    pcmData = bytes.copyOfRange(dataStart, dataStart + chunkSize)
                }
            }
            offset = dataStart + chunkSize + (chunkSize % 2)
        }

        val data = pcmData ?: return null
        return ParsedWav(sampleRate, channels, bitsPerSample, data)
    }

    fun readAudioDurationMs(file: File): Long {
        if (!file.exists()) return 0L
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationStr?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
