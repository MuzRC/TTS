package com.muzrc.tts.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.tts.data.audio.ExportFolder
import com.muzrc.tts.data.audio.PlaybackState
import com.muzrc.tts.data.model.AppSettings
import com.muzrc.tts.data.model.AudioRecord
import com.muzrc.tts.data.model.DeviceTtsVoice
import com.muzrc.tts.data.model.PronunciationRule
import com.muzrc.tts.data.model.ScriptTemplate
import com.muzrc.tts.data.model.TtsCatalog
import com.muzrc.tts.data.model.TtsEngine
import com.muzrc.tts.data.model.VoiceGender
import com.muzrc.tts.data.model.VoiceOption
import com.muzrc.tts.ui.components.AudioPlayerCard
import com.muzrc.tts.ui.components.PronunciationBottomSheet
import com.muzrc.tts.ui.components.TemplatesBottomSheet
import com.muzrc.tts.ui.i18n.LocalAppStrings
import java.util.Locale

private enum class GenderFilter {
    ALL,
    MALE,
    FEMALE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    settings: AppSettings,
    scriptText: String,
    templates: List<ScriptTemplate>,
    pronunciationRules: List<PronunciationRule>,
    isGenerating: Boolean,
    generationError: String?,
    activeRecord: AudioRecord?,
    playbackState: PlaybackState,
    offlineVoices: List<DeviceTtsVoice>,
    offlineSpeaking: Boolean,
    offlineParagraphs: List<String>,
    offlineParagraphIndex: Int,
    offlineExporting: Boolean,
    onScriptChange: (String) -> Unit,
    onClearScript: () -> Unit,
    onSelectEngine: (TtsEngine) -> Unit,
    onUpdateOpenAi: (String, String, Float, String) -> Unit,
    onUpdateGemini: (String, String, String) -> Unit,
    onUpdateOffline: (String, Float, Float) -> Unit,
    onApplyMalePreset: () -> Unit,
    onRefreshOfflineVoices: () -> Unit,
    onGenerateOpenAi: () -> Unit,
    onGenerateGemini: () -> Unit,
    onPlayOffline: () -> Unit,
    onStopOffline: () -> Unit,
    onExportOfflineWav: () -> Unit,
    onTogglePlayActive: (AudioRecord) -> Unit,
    onSeekAudio: (Long) -> Unit,
    onShareAudio: (AudioRecord) -> Unit,
    onExportAudio: (AudioRecord, ExportFolder) -> Unit,
    onSaveTemplate: (String) -> Unit,
    onLoadTemplate: (ScriptTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onToggleApplyRules: (Boolean) -> Unit,
    onAddRule: (String, String) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onDeleteRule: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onPostMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showDictionarySheet by remember { mutableStateOf(false) }

    val enabledRuleCount = pronunciationRules.count { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Script Editor Card ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.studioScriptLabel,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${scriptText.length} ${strings.studioCharacters}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = scriptText,
                    onValueChange = onScriptChange,
                    placeholder = { Text(strings.studioScriptPlaceholder) },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick action chip row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val clipText = clipboard.getText()?.text.orEmpty()
                            if (clipText.isNotBlank()) {
                                onScriptChange(clipText)
                                onPostMessage(strings.msgPasted)
                            } else {
                                onPostMessage(strings.msgClipboardEmpty)
                            }
                        },
                        label = { Text(strings.studioPaste) },
                        leadingIcon = {
                            Icon(Icons.Rounded.ContentPaste, null, Modifier.size(16.dp))
                        }
                    )

                    AssistChip(
                        onClick = {
                            if (scriptText.isNotBlank()) {
                                clipboard.setText(AnnotatedString(scriptText))
                                onPostMessage(strings.msgCopied)
                            }
                        },
                        label = { Text(strings.studioCopy) },
                        leadingIcon = {
                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                        }
                    )

                    AssistChip(
                        onClick = onClearScript,
                        label = { Text(strings.studioClear) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Clear, null, Modifier.size(16.dp))
                        }
                    )

                    AssistChip(
                        onClick = { showTemplatesSheet = true },
                        label = {
                            val suffix = if (templates.isNotEmpty()) " (${templates.size})" else ""
                            Text("${strings.studioTemplates}$suffix")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.BookmarkBorder, null, Modifier.size(16.dp))
                        }
                    )

                    AssistChip(
                        onClick = { showDictionarySheet = true },
                        label = {
                            val suffix = if (enabledRuleCount > 0 && settings.applyPronunciationRules) {
                                " ($enabledRuleCount)"
                            } else {
                                ""
                            }
                            Text("${strings.studioDictionary}$suffix")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.RecordVoiceOver, null, Modifier.size(16.dp))
                        }
                    )
                }
            }
        }

        // --- 3-Engine Segmented Selector ---
        val engines = TtsEngine.entries
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            engines.forEachIndexed { index, engine ->
                val label = when (engine) {
                    TtsEngine.OPENAI -> strings.engineOpenAi
                    TtsEngine.GEMINI -> strings.engineGemini
                    TtsEngine.OFFLINE -> strings.engineOffline
                }
                SegmentedButton(
                    selected = settings.selectedEngine == engine,
                    onClick = { onSelectEngine(engine) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = engines.size)
                ) {
                    Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // --- Dynamic Engine Control Card ---
        when (settings.selectedEngine) {
            TtsEngine.OPENAI -> OpenAiPanel(
                settings = settings,
                isGenerating = isGenerating,
                generationError = generationError,
                onUpdateOpenAi = onUpdateOpenAi,
                onGenerate = onGenerateOpenAi,
                onOpenSettings = onOpenSettings
            )
            TtsEngine.GEMINI -> GeminiPanel(
                settings = settings,
                isGenerating = isGenerating,
                generationError = generationError,
                onUpdateGemini = onUpdateGemini,
                onGenerate = onGenerateGemini,
                onOpenSettings = onOpenSettings
            )
            TtsEngine.OFFLINE -> OfflinePanel(
                settings = settings,
                voices = offlineVoices,
                isSpeaking = offlineSpeaking,
                paragraphs = offlineParagraphs,
                currentParagraphIndex = offlineParagraphIndex,
                isExporting = offlineExporting,
                generationError = generationError,
                onUpdateOffline = onUpdateOffline,
                onApplyMalePreset = onApplyMalePreset,
                onRefreshVoices = onRefreshOfflineVoices,
                onPlay = onPlayOffline,
                onStop = onStopOffline,
                onExportWav = onExportOfflineWav
            )
        }

        // --- Active Audio Player Card ---
        if (activeRecord != null) {
            AudioPlayerCard(
                record = activeRecord,
                playbackState = playbackState,
                onTogglePlay = { onTogglePlayActive(activeRecord) },
                onSeek = onSeekAudio,
                onShare = { onShareAudio(activeRecord) },
                onExport = { folder -> onExportAudio(activeRecord, folder) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showTemplatesSheet) {
        TemplatesBottomSheet(
            templates = templates,
            currentScriptNotBlank = scriptText.isNotBlank(),
            onDismiss = { showTemplatesSheet = false },
            onSaveCurrent = onSaveTemplate,
            onLoadTemplate = onLoadTemplate,
            onDeleteTemplate = onDeleteTemplate
        )
    }

    if (showDictionarySheet) {
        PronunciationBottomSheet(
            rules = pronunciationRules,
            applyRules = settings.applyPronunciationRules,
            onDismiss = { showDictionarySheet = false },
            onToggleApplyAll = onToggleApplyRules,
            onAddRule = onAddRule,
            onToggleRule = onToggleRule,
            onDeleteRule = onDeleteRule
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpenAiPanel(
    settings: AppSettings,
    isGenerating: Boolean,
    generationError: String?,
    onUpdateOpenAi: (String, String, Float, String) -> Unit,
    onGenerate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    var modelExpanded by remember { mutableStateOf(false) }
    var voiceExpanded by remember { mutableStateOf(false) }
    var genderFilter by rememberSaveable { mutableStateOf(GenderFilter.ALL) }

    val selectedModel = TtsCatalog.openAiModels.firstOrNull { it.id == settings.openAiModel }
        ?: TtsCatalog.openAiModels.first()
    val filteredVoices = filterVoicesByGender(TtsCatalog.openAiVoices, genderFilter)
    val selectedVoice = TtsCatalog.openAiVoices.firstOrNull { it.id == settings.openAiVoice }
        ?: TtsCatalog.openAiVoices.first()
    val selectedGenderTag = if (selectedVoice.gender == VoiceGender.MALE) strings.genderMale else strings.genderFemale

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.engineOpenAiTitle,
                style = MaterialTheme.typography.titleMedium
            )

            if (settings.openAiApiKey.isBlank()) {
                MissingKeyBanner(
                    message = strings.missingOpenAiKeyTitle,
                    actionLabel = strings.missingKeyAction,
                    onOpenSettings = onOpenSettings
                )
            }

            // Model dropdown
            ExposedDropdownMenuBox(
                expanded = modelExpanded,
                onExpandedChange = { modelExpanded = !modelExpanded }
            ) {
                OutlinedTextField(
                    value = selectedModel.label(settings.language),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.modelLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = modelExpanded,
                    onDismissRequest = { modelExpanded = false }
                ) {
                    TtsCatalog.openAiModels.forEach { model ->
                        DropdownMenuItem(
                            text = { Text(model.label(settings.language)) },
                            onClick = {
                                modelExpanded = false
                                onUpdateOpenAi(
                                    model.id,
                                    settings.openAiVoice,
                                    settings.openAiSpeed,
                                    settings.openAiInstructions
                                )
                            }
                        )
                    }
                }
            }

            // Gender filter chips (auto-switches active voice if current voice gender differs)
            GenderFilterRow(
                selected = genderFilter,
                onSelect = { newFilter ->
                    genderFilter = newFilter
                    val candidates = filterVoicesByGender(TtsCatalog.openAiVoices, newFilter)
                    if (candidates.isNotEmpty() && candidates.none { it.id == settings.openAiVoice }) {
                        onUpdateOpenAi(
                            settings.openAiModel,
                            candidates.first().id,
                            settings.openAiSpeed,
                            settings.openAiInstructions
                        )
                    }
                }
            )

            // Voice dropdown
            ExposedDropdownMenuBox(
                expanded = voiceExpanded,
                onExpandedChange = { voiceExpanded = !voiceExpanded }
            ) {
                OutlinedTextField(
                    value = "${selectedVoice.name} [$selectedGenderTag] — ${selectedVoice.description(settings.language)}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.voiceLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = voiceExpanded,
                    onDismissRequest = { voiceExpanded = false }
                ) {
                    filteredVoices.forEach { voice ->
                        val gTag = if (voice.gender == VoiceGender.MALE) strings.genderMale else strings.genderFemale
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${voice.name} ($gTag)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = voice.description(settings.language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                voiceExpanded = false
                                onUpdateOpenAi(
                                    settings.openAiModel,
                                    voice.id,
                                    settings.openAiSpeed,
                                    settings.openAiInstructions
                                )
                            }
                        )
                    }
                }
            }

            // Speed slider
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.speedLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.openAiSpeed),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.openAiSpeed.coerceIn(0.50f, 1.50f),
                        onValueChange = {
                            onUpdateOpenAi(
                                settings.openAiModel,
                                settings.openAiVoice,
                                it,
                                settings.openAiInstructions
                            )
                        },
                        valueRange = 0.50f..1.50f,
                        steps = 49
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0.50x ${strings.slowLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("1.00x ${strings.normalLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("1.50x ${strings.fastLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Instructions (gpt-4o-mini-tts only)
            if (selectedModel.supportsInstructions) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.instructionsLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(
                            onClick = {
                                onUpdateOpenAi(
                                    settings.openAiModel,
                                    settings.openAiVoice,
                                    settings.openAiSpeed,
                                    TtsCatalog.defaultOpenAiInstructions(settings.language, settings.openAiVoice)
                                )
                            }
                        ) {
                            Text(strings.resetDefault)
                        }
                    }
                    OutlinedTextField(
                        value = settings.openAiInstructions,
                        onValueChange = {
                            onUpdateOpenAi(
                                settings.openAiModel,
                                settings.openAiVoice,
                                settings.openAiSpeed,
                                it
                            )
                        },
                        placeholder = { Text(strings.instructionsPlaceholder) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            if (!generationError.isNullOrBlank()) {
                ErrorBanner(message = generationError)
            }

            Button(
                onClick = onGenerate,
                enabled = !isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(strings.generatingMp3)
                } else {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(strings.generateOpenAiBtn)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeminiPanel(
    settings: AppSettings,
    isGenerating: Boolean,
    generationError: String?,
    onUpdateGemini: (String, String, String) -> Unit,
    onGenerate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    var modelExpanded by remember { mutableStateOf(false) }
    var voiceExpanded by remember { mutableStateOf(false) }
    var genderFilter by rememberSaveable { mutableStateOf(GenderFilter.ALL) }

    val selectedModel = TtsCatalog.geminiModelById(settings.geminiModel)
    val filteredVoices = filterVoicesByGender(TtsCatalog.geminiVoices, genderFilter)
    val selectedVoice = TtsCatalog.geminiVoices.firstOrNull { it.id == settings.geminiVoice }
        ?: TtsCatalog.geminiVoices.first()
    val selectedGenderTag = if (selectedVoice.gender == VoiceGender.MALE) strings.genderMale else strings.genderFemale

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.engineGeminiTitle,
                style = MaterialTheme.typography.titleMedium
            )

            if (settings.geminiApiKey.isBlank()) {
                MissingKeyBanner(
                    message = strings.missingGeminiKeyTitle,
                    actionLabel = strings.missingKeyAction,
                    onOpenSettings = onOpenSettings
                )
            }

            // Gemini TTS Model dropdown (4 models, separate 10 RPD quota each)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ExposedDropdownMenuBox(
                    expanded = modelExpanded,
                    onExpandedChange = { modelExpanded = !modelExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedModel.label(settings.language),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.geminiModelLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = modelExpanded,
                        onDismissRequest = { modelExpanded = false }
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
                                    modelExpanded = false
                                    onUpdateGemini(model.id, settings.geminiVoice, settings.geminiStyle)
                                }
                            )
                        }
                    }
                }
                Text(
                    text = strings.geminiModelQuotaHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Gender filter chips (auto-switches active voice if current voice gender differs)
            GenderFilterRow(
                selected = genderFilter,
                onSelect = { newFilter ->
                    genderFilter = newFilter
                    val candidates = filterVoicesByGender(TtsCatalog.geminiVoices, newFilter)
                    if (candidates.isNotEmpty() && candidates.none { it.id == settings.geminiVoice }) {
                        onUpdateGemini(settings.geminiModel, candidates.first().id, settings.geminiStyle)
                    }
                }
            )

            ExposedDropdownMenuBox(
                expanded = voiceExpanded,
                onExpandedChange = { voiceExpanded = !voiceExpanded }
            ) {
                OutlinedTextField(
                    value = "${selectedVoice.name} [$selectedGenderTag] — ${selectedVoice.description(settings.language)}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.voiceLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = voiceExpanded,
                    onDismissRequest = { voiceExpanded = false }
                ) {
                    filteredVoices.forEach { voice ->
                        val gTag = if (voice.gender == VoiceGender.MALE) strings.genderMale else strings.genderFemale
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("${voice.name} ($gTag)", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        voice.description(settings.language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                voiceExpanded = false
                                onUpdateGemini(settings.geminiModel, voice.id, settings.geminiStyle)
                            }
                        )
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.geminiStyleLabel, style = MaterialTheme.typography.labelLarge)
                    TextButton(
                        onClick = {
                            onUpdateGemini(
                                settings.geminiModel,
                                settings.geminiVoice,
                                TtsCatalog.defaultGeminiStyle(
                                    language = settings.language,
                                    voiceName = settings.geminiVoice,
                                    modelId = settings.geminiModel
                                )
                            )
                        }
                    ) {
                        Text(strings.resetDefault)
                    }
                }
                OutlinedTextField(
                    value = settings.geminiStyle,
                    onValueChange = { onUpdateGemini(settings.geminiModel, settings.geminiVoice, it) },
                    placeholder = { Text(strings.geminiStylePlaceholder) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (!generationError.isNullOrBlank()) {
                ErrorBanner(message = generationError)
            }

            Button(
                onClick = onGenerate,
                enabled = !isGenerating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(strings.generatingWav)
                } else {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(strings.generateGeminiBtn)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfflinePanel(
    settings: AppSettings,
    voices: List<DeviceTtsVoice>,
    isSpeaking: Boolean,
    paragraphs: List<String>,
    currentParagraphIndex: Int,
    isExporting: Boolean,
    generationError: String?,
    onUpdateOffline: (String, Float, Float) -> Unit,
    onApplyMalePreset: () -> Unit,
    onRefreshVoices: () -> Unit,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onExportWav: () -> Unit
) {
    val strings = LocalAppStrings.current
    var voiceExpanded by remember { mutableStateOf(false) }

    val selectedVoice = voices.firstOrNull { it.name == settings.offlineVoiceName }
        ?: voices.firstOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.engineOfflineTitle,
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = onApplyMalePreset,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Tune, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings.presetMaleBtn, style = MaterialTheme.typography.labelMedium)
                }
            }

            // Voice selector + refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = voiceExpanded,
                    onExpandedChange = { if (voices.isNotEmpty()) voiceExpanded = !voiceExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedVoice?.displayLabel ?: strings.deviceVoicesEmpty,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text(strings.voiceLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = voiceExpanded,
                        onDismissRequest = { voiceExpanded = false }
                    ) {
                        voices.take(40).forEach { voice ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = voice.displayLabel,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    voiceExpanded = false
                                    onUpdateOffline(voice.name, settings.offlineRate, settings.offlinePitch)
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onRefreshVoices,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = strings.refreshVoices)
                }
            }

            // Rate & Pitch Sliders
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.speedLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.offlineRate),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.offlineRate.coerceIn(0.50f, 1.50f),
                        onValueChange = { onUpdateOffline(settings.offlineVoiceName, it, settings.offlinePitch) },
                        valueRange = 0.50f..1.50f,
                        steps = 19
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.pitchLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = String.format(Locale.US, "%.2f", settings.offlinePitch),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.offlinePitch.coerceIn(0.50f, 1.50f),
                        onValueChange = { onUpdateOffline(settings.offlineVoiceName, settings.offlineRate, it) },
                        valueRange = 0.50f..1.50f,
                        steps = 19
                    )
                }
            }

            if (!generationError.isNullOrBlank()) {
                ErrorBanner(message = generationError)
            }

            // Play & Stop Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlay,
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.size(6.dp))
                    Text(strings.playOfflineBtn)
                }

                OutlinedButton(
                    onClick = onStop,
                    enabled = isSpeaking,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Stop, null)
                    Spacer(Modifier.size(6.dp))
                    Text(strings.stopOfflineBtn)
                }
            }

            // Export Offline WAV Button
            FilledTonalButton(
                onClick = onExportWav,
                enabled = !isExporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(strings.exportingWav)
                } else {
                    Icon(Icons.Rounded.AudioFile, null)
                    Spacer(Modifier.size(8.dp))
                    Text(strings.exportOfflineWavBtn)
                }
            }

            // Live highlighted paragraph display
            if (isSpeaking && paragraphs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.offlineLiveParagraphs,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    paragraphs.forEachIndexed { idx, line ->
                        val active = idx == currentParagraphIndex
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = if (active) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            }
                        ) {
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = strings.offlineIdleHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GenderFilterRow(
    selected: GenderFilter,
    onSelect: (GenderFilter) -> Unit
) {
    val strings = LocalAppStrings.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == GenderFilter.ALL,
            onClick = { onSelect(GenderFilter.ALL) },
            label = { Text(strings.genderAll) }
        )
        FilterChip(
            selected = selected == GenderFilter.MALE,
            onClick = { onSelect(GenderFilter.MALE) },
            label = { Text(strings.genderMale) }
        )
        FilterChip(
            selected = selected == GenderFilter.FEMALE,
            onClick = { onSelect(GenderFilter.FEMALE) },
            label = { Text(strings.genderFemale) }
        )
    }
}

private fun filterVoicesByGender(
    all: List<VoiceOption>,
    filter: GenderFilter
): List<VoiceOption> = when (filter) {
    GenderFilter.ALL -> all
    GenderFilter.MALE -> all.filter { it.gender == VoiceGender.MALE }
    GenderFilter.FEMALE -> all.filter { it.gender == VoiceGender.FEMALE }
}

@Composable
private fun MissingKeyBanner(
    message: String,
    actionLabel: String,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenSettings) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}
