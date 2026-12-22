package com.muzrc.tts.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.muzrc.tts.BuildConfig
import com.muzrc.tts.data.model.AppSettings
import com.muzrc.tts.data.model.TtsCatalog
import com.muzrc.tts.ui.components.formatFileSize
import com.muzrc.tts.ui.i18n.AppLanguage
import com.muzrc.tts.ui.i18n.LocalAppStrings
import com.muzrc.tts.ui.theme.ThemeMode
import com.muzrc.tts.updater.UpdatePhase
import com.muzrc.tts.updater.UpdateUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    updateState: UpdateUiState,
    onSaveOpenAiKey: (String) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onGeminiModelChange: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCheckUpdate: () -> Unit,
    onStartUpdateDownload: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallUpdate: () -> Unit
) {
    val strings = LocalAppStrings.current

    var openAiInput by remember { mutableStateOf(settings.openAiApiKey) }
    var geminiInput by remember { mutableStateOf(settings.geminiApiKey) }
    var showOpenAi by remember { mutableStateOf(false) }
    var showGemini by remember { mutableStateOf(false) }
    var geminiModelExpanded by remember { mutableStateOf(false) }

    val selectedGeminiModel = TtsCatalog.geminiModelById(settings.geminiModel)

    LaunchedEffect(settings.openAiApiKey) {
        openAiInput = settings.openAiApiKey
    }
    LaunchedEffect(settings.geminiApiKey) {
        geminiInput = settings.geminiApiKey
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 100% BYOK API Keys Card ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.settingsApiKeysSection,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Text(
                    text = strings.settingsByokHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ApiKeyEditorBlock(
                    label = strings.settingsOpenAiKey,
                    value = openAiInput,
                    isSaved = settings.openAiApiKey.isNotBlank(),
                    visible = showOpenAi,
                    onValueChange = { openAiInput = it },
                    onToggleVisible = { showOpenAi = !showOpenAi },
                    onSave = { onSaveOpenAiKey(openAiInput) },
                    onClear = {
                        openAiInput = ""
                        onSaveOpenAiKey("")
                    }
                )

                HorizontalDivider()

                ApiKeyEditorBlock(
                    label = strings.settingsGeminiKey,
                    value = geminiInput,
                    isSaved = settings.geminiApiKey.isNotBlank(),
                    visible = showGemini,
                    onValueChange = { geminiInput = it },
                    onToggleVisible = { showGemini = !showGemini },
                    onSave = { onSaveGeminiKey(geminiInput) },
                    onClear = {
                        geminiInput = ""
                        onSaveGeminiKey("")
                    }
                )

                HorizontalDivider()

                // Default Gemini TTS Model Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.settingsDefaultGeminiModel,
                        style = MaterialTheme.typography.labelLarge
                    )

                    ExposedDropdownMenuBox(
                        expanded = geminiModelExpanded,
                        onExpandedChange = { geminiModelExpanded = !geminiModelExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedGeminiModel.label(settings.language),
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = geminiModelExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = geminiModelExpanded,
                            onDismissRequest = { geminiModelExpanded = false }
                        ) {
                            TtsCatalog.geminiModels.forEach { model ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = model.label(settings.language),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            Text(
                                                text = model.id,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        geminiModelExpanded = false
                                        onGeminiModelChange(model.id)
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.geminiModelQuotaHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Appearance & Language Card ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.settingsAppearanceSection,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = strings.settingsThemeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text(strings.themeSystem) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                        label = { Text(strings.themeLight) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                        label = { Text(strings.themeDark) }
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = strings.settingsLanguageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.displayName) }
                        )
                    }
                }
            }
        }

        // --- Manual In-App Updater Card (Phase 4 Active) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.settingsUpdateSection,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Text(
                    text = "${strings.settingsCurrentVersion}: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • ${BuildConfig.GITHUB_REPO}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = strings.updateHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (updateState.phase) {
                    UpdatePhase.IDLE, UpdatePhase.UP_TO_DATE -> {
                        if (updateState.phase == UpdatePhase.UP_TO_DATE) {
                            Text(
                                text = strings.updateUpToDate,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = onCheckUpdate,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.settingsCheckUpdate)
                        }
                    }

                    UpdatePhase.CHECKING -> {
                        FilledTonalButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(strings.updateChecking)
                        }
                    }

                    UpdatePhase.AVAILABLE -> {
                        val info = updateState.updateInfo
                        if (info != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${strings.updateAvailableTitle}: v${info.latestVersion} (${info.selectedAbi})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = info.releaseNotes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = onStartUpdateDownload,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(strings.updateDownloadInstallBtn)
                            }
                        }
                    }

                    UpdatePhase.DOWNLOADING -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.updateDownloading,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                val progressLabel = if (updateState.progressPercent >= 0) {
                                    "${updateState.progressPercent}%"
                                } else {
                                    formatFileSize(updateState.downloadedBytes)
                                }
                                Text(
                                    text = progressLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (updateState.progressPercent >= 0) {
                                LinearProgressIndicator(
                                    progress = { updateState.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }

                            val sizeSummary = if (updateState.totalBytes > 0L) {
                                "${formatFileSize(updateState.downloadedBytes)} / ${formatFileSize(updateState.totalBytes)}"
                            } else {
                                formatFileSize(updateState.downloadedBytes)
                            }
                            Text(
                                text = "$sizeSummary • ${strings.updateScreenOffNote}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = onCancelUpdateDownload,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Close, null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.updateCancelDownload)
                            }
                        }
                    }

                    UpdatePhase.READY_TO_INSTALL -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.updateReadyTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (updateState.waitingForInstallPermission) {
                                    Text(
                                        text = strings.updatePermissionHint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onInstallUpdate,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.InstallMobile, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                if (updateState.waitingForInstallPermission) {
                                    strings.updateGrantPermissionBtn
                                } else {
                                    strings.updateInstallNowBtn
                                }
                            )
                        }
                    }

                    UpdatePhase.ERROR -> {
                        if (!updateState.errorMessage.isNullOrBlank()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = updateState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onCheckUpdate,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.updateRetryBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiKeyEditorBlock(
    label: String,
    value: String,
    isSaved: Boolean,
    visible: Boolean,
    onValueChange: (String) -> Unit,
    onToggleVisible: () -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isSaved) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = if (isSaved) strings.keyStatusSet else strings.keyStatusEmpty,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSaved) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSave,
                enabled = value.isNotBlank(),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Check, null, Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.keySaveBtn)
            }
            OutlinedButton(
                onClick = onClear,
                enabled = isSaved || value.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.keyClearBtn)
            }
        }
    }
}
