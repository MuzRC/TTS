package com.muzrc.tts.data

import android.content.Context
import com.muzrc.tts.data.audio.AudioPlayerController
import com.muzrc.tts.data.audio.MediaStoreExporter
import com.muzrc.tts.data.audio.OfflineTtsEngine
import com.muzrc.tts.data.local.AudioLibraryRepository
import com.muzrc.tts.data.local.SettingsStore
import com.muzrc.tts.data.network.GeminiTtsClient
import com.muzrc.tts.data.network.OpenAiTtsClient
import com.muzrc.tts.updater.UpdateChecker
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val settingsStore: SettingsStore = SettingsStore(appContext)
    val openAiClient: OpenAiTtsClient = OpenAiTtsClient(httpClient)
    val geminiClient: GeminiTtsClient = GeminiTtsClient(httpClient)
    val offlineTtsEngine: OfflineTtsEngine = OfflineTtsEngine(appContext)
    val libraryRepository: AudioLibraryRepository = AudioLibraryRepository(appContext)
    val mediaStoreExporter: MediaStoreExporter = MediaStoreExporter(appContext)
    val audioPlayer: AudioPlayerController = AudioPlayerController(appContext)
    val updateChecker: UpdateChecker = UpdateChecker(httpClient)

    fun release() {
        offlineTtsEngine.release()
        audioPlayer.release()
    }
}
