package com.muzrc.tts.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.muzrc.tts.data.AppContainer
import com.muzrc.tts.data.audio.ExportFolder
import com.muzrc.tts.data.audio.PlaybackState
import com.muzrc.tts.data.model.AppSettings
import com.muzrc.tts.data.model.AudioRecord
import com.muzrc.tts.data.model.DeviceTtsVoice
import com.muzrc.tts.data.model.PronunciationRule
import com.muzrc.tts.data.model.ScriptTemplate
import com.muzrc.tts.data.model.TtsEngine
import com.muzrc.tts.data.model.TtsResult
import com.muzrc.tts.data.util.PronunciationProcessor
import com.muzrc.tts.ui.i18n.AppLanguage
import com.muzrc.tts.ui.i18n.stringsFor
import com.muzrc.tts.ui.theme.ThemeMode
import com.muzrc.tts.updater.ApkInstaller
import com.muzrc.tts.updater.UpdateCheckOutcome
import com.muzrc.tts.updater.UpdateDownloadService
import com.muzrc.tts.updater.UpdatePhase
import com.muzrc.tts.updater.UpdateStateHolder
import com.muzrc.tts.updater.UpdateUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class MainViewModel(private val app: Application) : ViewModel() {

    private val container = AppContainer(app)

    val settings: StateFlow<AppSettings> = container.settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val templates: StateFlow<List<ScriptTemplate>> = container.settingsStore.templatesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pronunciationRules: StateFlow<List<PronunciationRule>> = container.settingsStore.pronunciationRulesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val libraryRecords: StateFlow<List<AudioRecord>> = container.libraryRepository.records
    val playbackState: StateFlow<PlaybackState> = container.audioPlayer.state

    val offlineVoices: StateFlow<List<DeviceTtsVoice>> = container.offlineTtsEngine.availableVoices
    val offlineReady: StateFlow<Boolean> = container.offlineTtsEngine.isReady
    val offlineSpeaking: StateFlow<Boolean> = container.offlineTtsEngine.isSpeaking
    val offlineParagraphs: StateFlow<List<String>> = container.offlineTtsEngine.paragraphs
    val offlineParagraphIndex: StateFlow<Int> = container.offlineTtsEngine.currentParagraphIndex
    val offlineExporting: StateFlow<Boolean> = container.offlineTtsEngine.isExporting

    val updateState: StateFlow<UpdateUiState> = UpdateStateHolder.state

    private val _scriptText = MutableStateFlow("")
    val scriptText: StateFlow<String> = _scriptText.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _generationError = MutableStateFlow<String?>(null)
    val generationError: StateFlow<String?> = _generationError.asStateFlow()

    private val _activeRecord = MutableStateFlow<AudioRecord?>(null)
    val activeRecord: StateFlow<AudioRecord?> = _activeRecord.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var draftSaveJob: Job? = null

    init {
        container.offlineTtsEngine.initialize()
        viewModelScope.launch {
            val initialSettings = container.settingsStore.settingsFlow.first()
            _scriptText.value = initialSettings.draftScript
            container.libraryRepository.loadRecords()
        }
    }

    private fun currentStrings() = stringsFor(settings.value.language)

    fun postMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    // --- Script & Draft ---

    fun updateScriptText(newText: String) {
        _scriptText.value = newText
        _generationError.value = null
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(350L)
            container.settingsStore.setDraftScript(newText)
        }
    }

    fun clearScript() {
        updateScriptText("")
    }

    fun clearGenerationError() {
        _generationError.value = null
    }

    private fun prepareSpeechText(raw: String): String {
        val current = settings.value
        return if (current.applyPronunciationRules) {
            PronunciationProcessor.applyRules(raw, pronunciationRules.value)
        } else {
            raw
        }
    }

    // --- Engine & Settings Updates ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settingsStore.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { container.settingsStore.setLanguage(language) }
    }

    fun saveOpenAiApiKey(key: String) {
        viewModelScope.launch {
            container.settingsStore.setOpenAiApiKey(key)
            val s = currentStrings()
            postMessage(if (key.isBlank()) s.msgKeyCleared else s.msgKeySaved)
        }
    }

    fun saveGeminiApiKey(key: String) {
        viewModelScope.launch {
            container.settingsStore.setGeminiApiKey(key)
            val s = currentStrings()
            postMessage(if (key.isBlank()) s.msgKeyCleared else s.msgKeySaved)
        }
    }

    fun setSelectedEngine(engine: TtsEngine) {
        _generationError.value = null
        viewModelScope.launch { container.settingsStore.setSelectedEngine(engine) }
    }

    fun setGeminiModel(model: String) {
        _generationError.value = null
        viewModelScope.launch { container.settingsStore.setGeminiModel(model) }
    }

    fun updateOpenAiConfig(
        model: String = settings.value.openAiModel,
        voice: String = settings.value.openAiVoice,
        speed: Float = settings.value.openAiSpeed,
        instructions: String = settings.value.openAiInstructions
    ) {
        viewModelScope.launch {
            container.settingsStore.updateOpenAiConfig(model, voice, speed, instructions)
        }
    }

    fun updateGeminiConfig(
        model: String = settings.value.geminiModel,
        voice: String = settings.value.geminiVoice,
        style: String = settings.value.geminiStyle
    ) {
        _generationError.value = null
        viewModelScope.launch {
            container.settingsStore.updateGeminiConfig(model, voice, style)
        }
    }

    fun updateOfflineConfig(
        voiceName: String = settings.value.offlineVoiceName,
        rate: Float = settings.value.offlineRate,
        pitch: Float = settings.value.offlinePitch
    ) {
        viewModelScope.launch {
            container.settingsStore.updateOfflineConfig(voiceName, rate, pitch)
        }
    }

    fun applyOfflineMalePreset() {
        updateOfflineConfig(rate = 0.85f, pitch = 0.70f)
        postMessage(currentStrings().msgPresetApplied)
    }

    fun refreshOfflineVoices() {
        container.offlineTtsEngine.refreshVoices()
        postMessage(currentStrings().msgVoicesRefreshed)
    }

    // --- TTS Generation ---

    fun generateOpenAiAudio() {
        val current = settings.value
        val s = currentStrings()
        val rawText = _scriptText.value.trim()
        if (rawText.isBlank()) {
            _generationError.value = s.msgScriptEmpty
            return
        }
        if (current.openAiApiKey.isBlank()) {
            _generationError.value = s.missingOpenAiKeyTitle
            return
        }

        val processedText = prepareSpeechText(rawText)
        viewModelScope.launch {
            _isGenerating.value = true
            _generationError.value = null
            container.offlineTtsEngine.stop()

            when (
                val result = container.openAiClient.synthesizeToMp3(
                    apiKey = current.openAiApiKey,
                    text = processedText,
                    model = current.openAiModel,
                    voice = current.openAiVoice,
                    speed = current.openAiSpeed,
                    instructions = current.openAiInstructions
                )
            ) {
                is TtsResult.Success -> {
                    val saved = container.libraryRepository.saveGeneratedBytes(
                        bytes = result.data,
                        engine = TtsEngine.OPENAI,
                        voiceName = current.openAiVoice,
                        modelName = current.openAiModel,
                        scriptText = rawText
                    )
                    _activeRecord.value = saved
                    container.audioPlayer.play(saved)
                    postMessage(s.msgAudioGenerated)
                }
                is TtsResult.Error -> {
                    _generationError.value = result.message
                }
            }
            _isGenerating.value = false
        }
    }

    fun generateGeminiAudio() {
        val current = settings.value
        val s = currentStrings()
        val rawText = _scriptText.value.trim()
        if (rawText.isBlank()) {
            _generationError.value = s.msgScriptEmpty
            return
        }
        if (current.geminiApiKey.isBlank()) {
            _generationError.value = s.missingGeminiKeyTitle
            return
        }

        val processedText = prepareSpeechText(rawText)
        val selectedModel = current.geminiModel
        viewModelScope.launch {
            _isGenerating.value = true
            _generationError.value = null
            container.offlineTtsEngine.stop()

            when (
                val result = container.geminiClient.synthesizeToWav(
                    apiKey = current.geminiApiKey,
                    text = processedText,
                    voiceName = current.geminiVoice,
                    styleInstruction = current.geminiStyle,
                    model = selectedModel
                )
            ) {
                is TtsResult.Success -> {
                    val saved = container.libraryRepository.saveGeneratedBytes(
                        bytes = result.data,
                        engine = TtsEngine.GEMINI,
                        voiceName = current.geminiVoice,
                        modelName = selectedModel,
                        scriptText = rawText
                    )
                    _activeRecord.value = saved
                    container.audioPlayer.play(saved)
                    postMessage(s.msgAudioGenerated)
                }
                is TtsResult.Error -> {
                    _generationError.value = result.message
                }
            }
            _isGenerating.value = false
        }
    }

    fun playOfflineSpeech() {
        val current = settings.value
        val s = currentStrings()
        val rawText = _scriptText.value.trim()
        if (rawText.isBlank()) {
            _generationError.value = s.msgScriptEmpty
            return
        }
        _generationError.value = null
        container.audioPlayer.pause()

        val processedText = prepareSpeechText(rawText)
        val started = container.offlineTtsEngine.speakParagraphs(
            text = processedText,
            voiceName = current.offlineVoiceName.ifBlank { offlineVoices.value.firstOrNull()?.name },
            rate = current.offlineRate,
            pitch = current.offlinePitch
        )
        if (!started) {
            _generationError.value = "Android TTS engine is still initializing."
        }
    }

    fun stopOfflineSpeech() {
        container.offlineTtsEngine.stop()
    }

    fun exportOfflineWav() {
        val current = settings.value
        val s = currentStrings()
        val rawText = _scriptText.value.trim()
        if (rawText.isBlank()) {
            _generationError.value = s.msgScriptEmpty
            return
        }

        val chosenVoice = current.offlineVoiceName.ifBlank {
            offlineVoices.value.firstOrNull()?.name ?: "device_tts"
        }
        val processedText = prepareSpeechText(rawText)

        viewModelScope.launch {
            _generationError.value = null
            val outFile = container.libraryRepository.createOutputFile(TtsEngine.OFFLINE, chosenVoice)
            when (
                val result = container.offlineTtsEngine.synthesizeToWavFile(
                    text = processedText,
                    voiceName = chosenVoice,
                    rate = current.offlineRate,
                    pitch = current.offlinePitch,
                    outputFile = outFile
                )
            ) {
                is TtsResult.Success -> {
                    val saved = container.libraryRepository.registerExistingFile(
                        file = result.data,
                        engine = TtsEngine.OFFLINE,
                        voiceName = chosenVoice,
                        modelName = "Android TTS",
                        scriptText = rawText
                    )
                    _activeRecord.value = saved
                    container.audioPlayer.play(saved)
                    postMessage(s.msgOfflineExported)
                }
                is TtsResult.Error -> {
                    _generationError.value = result.message
                }
            }
        }
    }

    // --- Manual In-App Updater (Phase 4) ---

    fun checkForUpdates() {
        if (UpdateStateHolder.current().phase == UpdatePhase.DOWNLOADING) return
        viewModelScope.launch {
            val s = currentStrings()
            UpdateStateHolder.update {
                it.copy(
                    phase = UpdatePhase.CHECKING,
                    errorMessage = null,
                    showDialog = false
                )
            }

            when (val result = container.updateChecker.checkForUpdate()) {
                is TtsResult.Success -> {
                    when (val outcome = result.data) {
                        is UpdateCheckOutcome.UpdateAvailable -> {
                            UpdateStateHolder.update {
                                it.copy(
                                    phase = UpdatePhase.AVAILABLE,
                                    updateInfo = outcome.info,
                                    errorMessage = null,
                                    showDialog = true
                                )
                            }
                        }
                        is UpdateCheckOutcome.UpToDate -> {
                            UpdateStateHolder.update {
                                it.copy(
                                    phase = UpdatePhase.UP_TO_DATE,
                                    updateInfo = null,
                                    errorMessage = null,
                                    showDialog = false
                                )
                            }
                            postMessage("${s.updateUpToDate} (v${outcome.latestVersion})")
                        }
                    }
                }
                is TtsResult.Error -> {
                    UpdateStateHolder.update {
                        it.copy(
                            phase = UpdatePhase.ERROR,
                            errorMessage = result.message,
                            showDialog = false
                        )
                    }
                    postMessage(result.message)
                }
            }
        }
    }

    fun startUpdateDownload() {
        val info = UpdateStateHolder.current().updateInfo ?: return
        UpdateStateHolder.update { it.copy(showDialog = false, errorMessage = null) }
        UpdateDownloadService.start(app, info)
    }

    fun cancelUpdateDownload() {
        UpdateDownloadService.cancel(app)
    }

    fun dismissUpdateDialog() {
        UpdateStateHolder.update { it.copy(showDialog = false) }
    }

    fun installDownloadedApk(context: Context) {
        val state = UpdateStateHolder.current()
        val path = state.apkFilePath ?: return
        val file = File(path)
        if (!file.exists()) {
            UpdateStateHolder.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    errorMessage = "Downloaded APK file is missing. Please download again."
                )
            }
            return
        }

        if (!ApkInstaller.canInstallPackages(context)) {
            UpdateStateHolder.update {
                it.copy(
                    waitingForInstallPermission = true,
                    pendingAutoInstall = true
                )
            }
            ApkInstaller.openUnknownSourcesSettings(context)
            return
        }

        UpdateStateHolder.update {
            it.copy(
                waitingForInstallPermission = false,
                pendingAutoInstall = false
            )
        }
        ApkInstaller.launchInstallAsync(context, file)
    }

    fun onActivityResumed(context: Context) {
        val state = UpdateStateHolder.current()
        if (state.phase != UpdatePhase.READY_TO_INSTALL) return
        val path = state.apkFilePath ?: return
        val file = File(path)
        if (!file.exists()) return

        if (state.pendingAutoInstall && ApkInstaller.canInstallPackages(context)) {
            UpdateStateHolder.update {
                it.copy(
                    waitingForInstallPermission = false,
                    pendingAutoInstall = false
                )
            }
            ApkInstaller.launchInstallAsync(context, file)
        }
    }

    // --- Audio Playback, Export, Share & Library ---

    fun togglePlayRecord(record: AudioRecord) {
        container.offlineTtsEngine.stop()
        _activeRecord.value = record
        container.audioPlayer.togglePlayPause(record)
    }

    fun seekAudio(positionMs: Long) {
        container.audioPlayer.seekTo(positionMs)
    }

    fun exportRecordToDevice(record: AudioRecord, folder: ExportFolder) {
        viewModelScope.launch {
            val s = currentStrings()
            when (val res = container.mediaStoreExporter.exportToDevice(record, folder)) {
                is TtsResult.Success -> {
                    postMessage("${s.msgExportedTo}: ${res.data.relativeLocation}")
                }
                is TtsResult.Error -> {
                    postMessage(res.message)
                }
            }
        }
    }

    fun getShareUri(record: AudioRecord): Uri? {
        return runCatching { container.libraryRepository.getShareUri(record) }.getOrNull()
    }

    fun deleteRecord(record: AudioRecord) {
        viewModelScope.launch {
            if (playbackState.value.currentRecordId == record.id) {
                container.audioPlayer.stop()
            }
            if (_activeRecord.value?.id == record.id) {
                _activeRecord.value = null
            }
            container.libraryRepository.deleteRecord(record.id)
            postMessage(currentStrings().msgDeleted)
        }
    }

    fun clearAllLibrary() {
        viewModelScope.launch {
            container.audioPlayer.stop()
            _activeRecord.value = null
            container.libraryRepository.clearAll()
            postMessage(currentStrings().msgDeleted)
        }
    }

    // --- Templates (Starts Empty) ---

    fun saveCurrentAsTemplate(title: String) {
        val cleanTitle = title.trim()
        val content = _scriptText.value.trim()
        if (cleanTitle.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            container.settingsStore.saveTemplate(
                ScriptTemplate(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    content = content
                )
            )
            postMessage(currentStrings().msgTemplateSaved)
        }
    }

    fun loadTemplate(template: ScriptTemplate) {
        updateScriptText(template.content)
        postMessage(currentStrings().msgTemplateLoaded)
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch {
            container.settingsStore.deleteTemplate(id)
            postMessage(currentStrings().msgDeleted)
        }
    }

    // --- Pronunciation Dictionary (Starts Empty) ---

    fun setApplyPronunciationRules(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsStore.setApplyPronunciationRules(enabled)
        }
    }

    fun addPronunciationRule(find: String, replaceWith: String) {
        val cleanFind = find.trim()
        val cleanReplace = replaceWith.trim()
        if (cleanFind.isBlank() || cleanReplace.isBlank()) return
        viewModelScope.launch {
            container.settingsStore.savePronunciationRule(
                PronunciationRule(
                    id = UUID.randomUUID().toString(),
                    find = cleanFind,
                    replaceWith = cleanReplace
                )
            )
            postMessage(currentStrings().msgRuleAdded)
        }
    }

    fun togglePronunciationRule(id: String, enabled: Boolean) {
        viewModelScope.launch {
            container.settingsStore.togglePronunciationRule(id, enabled)
        }
    }

    fun deletePronunciationRule(id: String) {
        viewModelScope.launch {
            container.settingsStore.deletePronunciationRule(id)
            postMessage(currentStrings().msgDeleted)
        }
    }

    override fun onCleared() {
        super.onCleared()
        container.release()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
