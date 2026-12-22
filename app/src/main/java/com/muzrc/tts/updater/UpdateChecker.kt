package com.muzrc.tts.updater

import android.os.Build
import com.muzrc.tts.BuildConfig
import com.muzrc.tts.data.model.TtsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

sealed class UpdateCheckOutcome {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckOutcome()
    data class UpToDate(val latestVersion: String, val versionCode: Int) : UpdateCheckOutcome()
}

class UpdateChecker(private val httpClient: OkHttpClient) {

    suspend fun checkForUpdate(): TtsResult<UpdateCheckOutcome> = withContext(Dispatchers.IO) {
        val url = "${BuildConfig.VERSION_JSON_URL}?t=${System.currentTimeMillis()}"
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext TtsResult.Error(
                        message = "Failed to check updates (HTTP ${response.code}).",
                        httpCode = response.code
                    )
                }
                if (body.isBlank()) {
                    return@withContext TtsResult.Error("Update metadata (version.json) is empty.")
                }

                val json = JSONObject(body)
                val latestVersion = json.optString("latestVersion").trim()
                val remoteVersionCode = json.optInt("versionCode", 0)
                val releaseNotes = json.optString("releaseNotes").trim()
                val updatedAt = json.optString("updatedAt").trim()
                val fallbackUrl = json.optString("downloadUrl").trim()
                val downloadUrlsObj = json.optJSONObject("downloadUrls")

                val (selectedAbi, selectedUrl) = pickBestAbiUrl(downloadUrlsObj, fallbackUrl)
                if (selectedUrl.isBlank()) {
                    return@withContext TtsResult.Error("No compatible APK download URL found in version.json.")
                }

                val hasNewerBuild = remoteVersionCode > BuildConfig.VERSION_CODE ||
                    (remoteVersionCode == BuildConfig.VERSION_CODE &&
                        isNewerSemanticVersion(latestVersion, BuildConfig.VERSION_NAME))

                if (hasNewerBuild) {
                    TtsResult.Success(
                        UpdateCheckOutcome.UpdateAvailable(
                            UpdateInfo(
                                latestVersion = latestVersion.ifBlank { "v$remoteVersionCode" },
                                versionCode = remoteVersionCode,
                                releaseNotes = releaseNotes,
                                downloadUrl = selectedUrl,
                                selectedAbi = selectedAbi,
                                updatedAt = updatedAt
                            )
                        )
                    )
                } else {
                    TtsResult.Success(
                        UpdateCheckOutcome.UpToDate(
                            latestVersion = latestVersion.ifBlank { BuildConfig.VERSION_NAME },
                            versionCode = remoteVersionCode
                        )
                    )
                }
            }
        } catch (e: Exception) {
            TtsResult.Error(e.localizedMessage ?: "Unable to connect to GitHub update server.")
        }
    }

    private fun pickBestAbiUrl(
        downloadUrlsObj: JSONObject?,
        fallbackUrl: String
    ): Pair<String, String> {
        val supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        if (downloadUrlsObj != null) {
            for (abi in supportedAbis) {
                val url = downloadUrlsObj.optString(abi).trim()
                if (url.isNotBlank()) {
                    return abi to url
                }
            }
            val arm64 = downloadUrlsObj.optString("arm64-v8a").trim()
            if (arm64.isNotBlank()) return "arm64-v8a" to arm64
            val armv7 = downloadUrlsObj.optString("armeabi-v7a").trim()
            if (armv7.isNotBlank()) return "armeabi-v7a" to armv7
        }
        val detectedAbi = supportedAbis.firstOrNull() ?: "universal"
        return detectedAbi to fallbackUrl
    }

    private fun isNewerSemanticVersion(remote: String, local: String): Boolean {
        val rParts = remote.removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
        val lParts = local.removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
        if (rParts.isEmpty() || lParts.isEmpty()) return false
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }
}
