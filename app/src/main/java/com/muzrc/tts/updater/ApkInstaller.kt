package com.muzrc.tts.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

object ApkInstaller {

    private const val UPDATES_SUBDIR = "updates"
    private const val APK_MIME = "application/vnd.android.package-archive"

    fun getUpdatesDir(context: Context): File {
        return File(context.cacheDir, UPDATES_SUBDIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun cleanOldApks(context: Context, keepFileName: String? = null) {
        val dir = getUpdatesDir(context)
        dir.listFiles()?.forEach { file ->
            if (keepFileName == null || file.name != keepFileName) {
                runCatching { file.delete() }
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return runCatching { context.packageManager.canRequestPackageInstalls() }
            .getOrDefault(false)
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun createInstallIntent(context: Context, apkFile: File): Intent? {
        if (!apkFile.exists() || apkFile.length() <= 0L) return null
        val contentUri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
        }.getOrNull() ?: return null

        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }

    /**
     * Dispatches the system package installer asynchronously on the main looper so
     * caller/UI threads never block or freeze during handoff.
     */
    fun launchInstallAsync(context: Context, apkFile: File): Boolean {
        val intent = createInstallIntent(context, apkFile) ?: return false
        val appContext = context.applicationContext
        Handler(Looper.getMainLooper()).post {
            runCatching {
                appContext.startActivity(intent)
            }
        }
        return true
    }
}
