package com.muzrc.tts.data.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.muzrc.tts.data.model.AudioRecord
import com.muzrc.tts.data.model.TtsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class ExportFolder {
    MUSIC,
    DOWNLOADS
}

data class ExportedAudioInfo(
    val displayName: String,
    val relativeLocation: String
)

class MediaStoreExporter(private val context: Context) {

    suspend fun exportToDevice(
        record: AudioRecord,
        folder: ExportFolder = ExportFolder.MUSIC
    ): TtsResult<ExportedAudioInfo> = withContext(Dispatchers.IO) {
        val sourceFile = File(record.filePath)
        if (!sourceFile.exists()) {
            return@withContext TtsResult.Error("Audio file no longer exists on device.")
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                exportViaMediaStoreQ(sourceFile, record, folder)
            } else {
                exportLegacyPreQ(sourceFile, record, folder)
            }
        } catch (e: Exception) {
            TtsResult.Error(e.localizedMessage ?: "Failed to export audio file.")
        }
    }

    private fun exportViaMediaStoreQ(
        sourceFile: File,
        record: AudioRecord,
        folder: ExportFolder
    ): TtsResult<ExportedAudioInfo> {
        val resolver = context.contentResolver
        val (collectionUri, relativePath) = when (folder) {
            ExportFolder.MUSIC -> {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to
                    "${Environment.DIRECTORY_MUSIC}/$SUBFOLDER_NAME"
            }
            ExportFolder.DOWNLOADS -> {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI to
                    "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER_NAME"
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, record.fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, record.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(collectionUri, values)
            ?: return TtsResult.Error("Could not create MediaStore entry.")

        try {
            resolver.openOutputStream(itemUri)?.use { outStream ->
                FileInputStream(sourceFile).use { inStream ->
                    inStream.copyTo(outStream)
                }
            } ?: return TtsResult.Error("Could not open output stream for export.")

            val completeValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, completeValues, null, null)

            return TtsResult.Success(
                ExportedAudioInfo(
                    displayName = record.fileName,
                    relativeLocation = "$relativePath/${record.fileName}"
                )
            )
        } catch (e: Exception) {
            runCatching { resolver.delete(itemUri, null, null) }
            return TtsResult.Error(e.localizedMessage ?: "Error while writing exported file.")
        }
    }

    @Suppress("DEPRECATION")
    private fun exportLegacyPreQ(
        sourceFile: File,
        record: AudioRecord,
        folder: ExportFolder
    ): TtsResult<ExportedAudioInfo> {
        val baseDirType = when (folder) {
            ExportFolder.MUSIC -> Environment.DIRECTORY_MUSIC
            ExportFolder.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
        }
        val baseDir = Environment.getExternalStoragePublicDirectory(baseDirType)
        val targetDir = File(baseDir, SUBFOLDER_NAME).apply { if (!exists()) mkdirs() }
        val targetFile = File(targetDir, record.fileName)

        FileInputStream(sourceFile).use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf(record.mimeType),
            null
        )

        return TtsResult.Success(
            ExportedAudioInfo(
                displayName = record.fileName,
                relativeLocation = "$baseDirType/$SUBFOLDER_NAME/${record.fileName}"
            )
        )
    }

    companion object {
        private const val SUBFOLDER_NAME = "SuaraTTS Pro"
    }
}
