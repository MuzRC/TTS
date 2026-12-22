package com.muzrc.tts.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muzrc.tts.data.model.AudioRecord
import com.muzrc.tts.ui.i18n.LocalAppStrings
import com.muzrc.tts.ui.navigation.AppDestination
import com.muzrc.tts.ui.screens.LibraryScreen
import com.muzrc.tts.ui.screens.SettingsScreen
import com.muzrc.tts.ui.screens.StudioScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(viewModel: MainViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppDestination.STUDIO) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scriptText by viewModel.scriptText.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val pronunciationRules by viewModel.pronunciationRules.collectAsStateWithLifecycle()
    val libraryRecords by viewModel.libraryRecords.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val activeRecord by viewModel.activeRecord.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val generationError by viewModel.generationError.collectAsStateWithLifecycle()

    val offlineVoices by viewModel.offlineVoices.collectAsStateWithLifecycle()
    val offlineSpeaking by viewModel.offlineSpeaking.collectAsStateWithLifecycle()
    val offlineParagraphs by viewModel.offlineParagraphs.collectAsStateWithLifecycle()
    val offlineParagraphIndex by viewModel.offlineParagraphIndex.collectAsStateWithLifecycle()
    val offlineExporting by viewModel.offlineExporting.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val shareAudio: (AudioRecord) -> Unit = { record ->
        val uri = viewModel.getShareUri(record)
        if (uri != null) {
            launchShareIntent(context, uri, record.mimeType, record.fileName)
        } else {
            viewModel.postMessage(strings.msgShareError)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = strings.appSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                AppDestination.entries.forEach { destination ->
                    val label = when (destination) {
                        AppDestination.STUDIO -> strings.tabStudio
                        AppDestination.LIBRARY -> strings.tabLibrary
                        AppDestination.SETTINGS -> strings.tabSettings
                    }
                    NavigationBarItem(
                        selected = currentTab == destination,
                        onClick = { currentTab = destination },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = label
                            )
                        },
                        label = { Text(text = label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (currentTab) {
                AppDestination.STUDIO -> StudioScreen(
                    settings = settings,
                    scriptText = scriptText,
                    templates = templates,
                    pronunciationRules = pronunciationRules,
                    isGenerating = isGenerating,
                    generationError = generationError,
                    activeRecord = activeRecord,
                    playbackState = playbackState,
                    offlineVoices = offlineVoices,
                    offlineSpeaking = offlineSpeaking,
                    offlineParagraphs = offlineParagraphs,
                    offlineParagraphIndex = offlineParagraphIndex,
                    offlineExporting = offlineExporting,
                    onScriptChange = viewModel::updateScriptText,
                    onClearScript = viewModel::clearScript,
                    onSelectEngine = viewModel::setSelectedEngine,
                    onUpdateOpenAi = viewModel::updateOpenAiConfig,
                    onUpdateGemini = viewModel::updateGeminiConfig,
                    onUpdateOffline = viewModel::updateOfflineConfig,
                    onApplyMalePreset = viewModel::applyOfflineMalePreset,
                    onRefreshOfflineVoices = viewModel::refreshOfflineVoices,
                    onGenerateOpenAi = viewModel::generateOpenAiAudio,
                    onGenerateGemini = viewModel::generateGeminiAudio,
                    onPlayOffline = viewModel::playOfflineSpeech,
                    onStopOffline = viewModel::stopOfflineSpeech,
                    onExportOfflineWav = viewModel::exportOfflineWav,
                    onTogglePlayActive = viewModel::togglePlayRecord,
                    onSeekAudio = viewModel::seekAudio,
                    onShareAudio = shareAudio,
                    onExportAudio = viewModel::exportRecordToDevice,
                    onSaveTemplate = viewModel::saveCurrentAsTemplate,
                    onLoadTemplate = viewModel::loadTemplate,
                    onDeleteTemplate = viewModel::deleteTemplate,
                    onToggleApplyRules = viewModel::setApplyPronunciationRules,
                    onAddRule = viewModel::addPronunciationRule,
                    onToggleRule = viewModel::togglePronunciationRule,
                    onDeleteRule = viewModel::deletePronunciationRule,
                    onOpenSettings = { currentTab = AppDestination.SETTINGS },
                    onPostMessage = viewModel::postMessage
                )

                AppDestination.LIBRARY -> LibraryScreen(
                    records = libraryRecords,
                    activeRecord = activeRecord,
                    playbackState = playbackState,
                    onTogglePlay = viewModel::togglePlayRecord,
                    onSeek = viewModel::seekAudio,
                    onShare = shareAudio,
                    onExport = viewModel::exportRecordToDevice,
                    onDelete = viewModel::deleteRecord,
                    onClearAll = viewModel::clearAllLibrary
                )

                AppDestination.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onSaveOpenAiKey = viewModel::saveOpenAiApiKey,
                    onSaveGeminiKey = viewModel::saveGeminiApiKey,
                    onThemeModeChange = viewModel::setThemeMode,
                    onLanguageChange = viewModel::setLanguage,
                    onCheckUpdatePlaceholder = {
                        viewModel.postMessage(strings.settingsUpdatePhase4Note)
                    }
                )
            }
        }
    }
}

private fun launchShareIntent(
    context: Context,
    uri: android.net.Uri,
    mimeType: String,
    title: String
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, title).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}
