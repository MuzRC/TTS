package com.muzrc.tts.updater

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UpdateInfo(
    val latestVersion: String,
    val versionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String,
    val selectedAbi: String,
    val updatedAt: String
)

enum class UpdatePhase {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    ERROR
}

data class UpdateUiState(
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val updateInfo: UpdateInfo? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val progressPercent: Int = -1,
    val apkFilePath: String? = null,
    val errorMessage: String? = null,
    val showDialog: Boolean = false,
    val waitingForInstallPermission: Boolean = false,
    val pendingAutoInstall: Boolean = false
)

object UpdateStateHolder {
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun update(transform: (UpdateUiState) -> UpdateUiState) {
        _state.update(transform)
    }

    fun current(): UpdateUiState = _state.value
}
