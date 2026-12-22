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
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.muzrc.tts.ui.i18n.AppLanguage
import com.muzrc.tts.ui.i18n.LocalAppStrings
import com.muzrc.tts.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSaveOpenAiKey: (String) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCheckUpdatePlaceholder: () -> Unit
) {
    val strings = LocalAppStrings.current

    var openAiInput by remember { mutableStateOf(settings.openAiApiKey) }
    var geminiInput by remember { mutableStateOf(settings.geminiApiKey) }
    var showOpenAi by remember { mutableStateOf(false) }
    var showGemini by remember { mutableStateOf(false) }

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

                // OpenAI Key block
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

                // Gemini Key block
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

        // --- App Updates Card (Phase 4 Hook) ---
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
                    text = strings.settingsUpdatePhase4Note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = onCheckUpdatePlaceholder,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(strings.settingsCheckUpdate)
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
