package com.muzrc.tts.updater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.tts.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

class UpdateDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_DOWNLOAD -> {
                cancelAndStop()
                return START_NOT_STICKY
            }
            ACTION_START_DOWNLOAD -> {
                val url = intent.getStringExtra(EXTRA_URL).orEmpty()
                val version = intent.getStringExtra(EXTRA_VERSION).orEmpty()
                val abi = intent.getStringExtra(EXTRA_ABI).orEmpty()
                if (url.isBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startDownload(url, version, abi)
            }
            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startDownload(url: String, version: String, abi: String) {
        if (downloadJob?.isActive == true) return

        ensureNotificationChannels()
        val initialNotif = buildProgressNotification(version, 0, -1L, -1L)
        promoteToForeground(initialNotif)
        acquireWakeLock()

        UpdateStateHolder.update {
            it.copy(
                phase = UpdatePhase.DOWNLOADING,
                downloadedBytes = 0L,
                totalBytes = -1L,
                progressPercent = 0,
                apkFilePath = null,
                errorMessage = null,
                pendingAutoInstall = false
            )
        }

        downloadJob = serviceScope.launch {
            val safeVer = version.replace(Regex("[^0-9A-Za-z._-]"), "_").ifBlank { "latest" }
            val safeAbi = abi.replace(Regex("[^0-9A-Za-z._-]"), "_").ifBlank { "apk" }
            val finalName = "SuaraTTS-Pro-v${safeVer}-${safeAbi}.apk"
            val updatesDir = ApkInstaller.getUpdatesDir(applicationContext)
            val tempFile = File(updatesDir, "$finalName.tmp")
            val finalFile = File(updatesDir, finalName)

            try {
                ApkInstaller.cleanOldApks(applicationContext)

                val request = Request.Builder()
                    .url(url)
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${response.code}).")
                    }

                    val body = response.body ?: throw IllegalStateException("Empty download body.")
                    val totalBytes = body.contentLength()
                    var downloaded = 0L
                    var lastPublishMs = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = SystemClock.elapsedRealtime()
                                if (now - lastPublishMs >= PROGRESS_THROTTLE_MS || downloaded == totalBytes) {
                                    lastPublishMs = now
                                    val percent = if (totalBytes > 0L) {
                                        ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                    } else {
                                        -1
                                    }
                                    UpdateStateHolder.update {
                                        it.copy(
                                            phase = UpdatePhase.DOWNLOADING,
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes,
                                            progressPercent = percent
                                        )
                                    }
                                    notifyProgress(version, percent, downloaded, totalBytes)
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive) {
                        throw CancellationException("Download cancelled.")
                    }
                    if (totalBytes > 0L && downloaded < totalBytes) {
                        throw IllegalStateException("Incomplete APK download ($downloaded / $totalBytes bytes).")
                    }
                }

                if (!isValidApkFile(tempFile)) {
                    throw IllegalStateException("Downloaded file is not a valid APK archive.")
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                val hasInstallPerm = ApkInstaller.canInstallPackages(applicationContext)

                UpdateStateHolder.update {
                    it.copy(
                        phase = UpdatePhase.READY_TO_INSTALL,
                        downloadedBytes = finalFile.length(),
                        totalBytes = finalFile.length(),
                        progressPercent = 100,
                        apkFilePath = finalFile.absolutePath,
                        errorMessage = null,
                        waitingForInstallPermission = !hasInstallPerm,
                        pendingAutoInstall = hasInstallPerm
                    )
                }

                // Release foreground lock & WakeLock BEFORE launching installer to avoid any freeze
                releaseWakeLock()
                stopForegroundCompat()
                postReadyToInstallNotification(version, finalFile)

                if (hasInstallPerm) {
                    ApkInstaller.launchInstallAsync(applicationContext, finalFile)
                }
            } catch (_: CancellationException) {
                runCatching { tempFile.delete() }
                UpdateStateHolder.update { current ->
                    val nextPhase = if (current.updateInfo != null) {
                        UpdatePhase.AVAILABLE
                    } else {
                        UpdatePhase.IDLE
                    }
                    current.copy(
                        phase = nextPhase,
                        downloadedBytes = 0L,
                        totalBytes = -1L,
                        progressPercent = -1,
                        pendingAutoInstall = false
                    )
                }
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
                UpdateStateHolder.update {
                    it.copy(
                        phase = UpdatePhase.ERROR,
                        errorMessage = e.localizedMessage ?: "APK download failed.",
                        pendingAutoInstall = false
                    )
                }
            } finally {
                releaseWakeLock()
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private fun cancelAndStop() {
        downloadJob?.cancel()
        downloadJob = null
        releaseWakeLock()
        stopForegroundCompat()
        stopSelf()
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 64 * 1024L) return false
        return runCatching {
            file.inputStream().use { input ->
                val b0 = input.read()
                val b1 = input.read()
                b0 == 0x50 && b1 == 0x4B // ZIP/APK magic bytes 'PK'
            }
        }.getOrDefault(false)
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIF_ID_PROGRESS, notification)
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "SuaraTTSPro::UpdateDownloadWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(20 * 60 * 1000L) // Max 20 min safeguard
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun ensureNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS,
            "App Update Download",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows progress while downloading SuaraTTS Pro updates in the background."
            setShowBadge(false)
        }

        val readyChannel = NotificationChannel(
            CHANNEL_READY,
            "App Update Ready",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifies when an APK update is ready to install."
        }

        nm.createNotificationChannel(progressChannel)
        nm.createNotificationChannel(readyChannel)
    }

    private fun buildProgressNotification(
        version: String,
        percent: Int,
        downloaded: Long,
        total: Long
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, UpdateDownloadService::class.java).apply {
            action = ACTION_CANCEL_DOWNLOAD
        }
        val cancelPi = PendingIntent.getService(
            this,
            101,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sizeText = when {
            total > 0L -> "${formatMb(downloaded)} / ${formatMb(total)} ($percent%)"
            downloaded > 0L -> formatMb(downloaded)
            else -> "Preparing download..."
        }

        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("SuaraTTS Pro v$version")
            .setContentText(sizeText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPi)
            .setProgress(100, percent.coerceAtLeast(0), percent < 0)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelPi)
            .build()
    }

    private fun notifyProgress(version: String, percent: Int, downloaded: Long, total: Long) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_PROGRESS, buildProgressNotification(version, percent, downloaded, total))
    }

    private fun postReadyToInstallNotification(version: String, apkFile: File) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val installIntent = ApkInstaller.createInstallIntent(applicationContext, apkFile)
            ?: Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        val pi = PendingIntent.getActivity(
            this,
            102,
            installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, CHANNEL_READY)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("SuaraTTS Pro v$version")
            .setContentText("Download complete. Tap to install update.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .build()

        nm.notify(NOTIF_ID_READY, notif)
    }

    private fun formatMb(bytes: Long): String {
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    override fun onDestroy() {
        downloadJob?.cancel()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_DOWNLOAD = "com.muzrc.tts.updater.ACTION_START_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "com.muzrc.tts.updater.ACTION_CANCEL_DOWNLOAD"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_VERSION = "extra_version"
        const val EXTRA_ABI = "extra_abi"

        private const val CHANNEL_PROGRESS = "suaratts_updates_progress"
        private const val CHANNEL_READY = "suaratts_updates_ready"
        private const val NOTIF_ID_PROGRESS = 4001
        private const val NOTIF_ID_READY = 4002
        private const val PROGRESS_THROTTLE_MS = 300L

        fun start(context: Context, info: UpdateInfo) {
            val intent = Intent(context.applicationContext, UpdateDownloadService::class.java).apply {
                action = ACTION_START_DOWNLOAD
                putExtra(EXTRA_URL, info.downloadUrl)
                putExtra(EXTRA_VERSION, info.latestVersion)
                putExtra(EXTRA_ABI, info.selectedAbi)
            }
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun cancel(context: Context) {
            val intent = Intent(context.applicationContext, UpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL_DOWNLOAD
            }
            context.applicationContext.startService(intent)
        }
    }
}
