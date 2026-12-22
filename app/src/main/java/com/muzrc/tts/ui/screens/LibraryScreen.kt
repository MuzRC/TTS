package com.muzrc.tts.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muzrc.tts.data.audio.ExportFolder
import com.muzrc.tts.data.audio.PlaybackState
import com.muzrc.tts.data.model.AudioRecord
import com.muzrc.tts.data.model.TtsEngine
import com.muzrc.tts.ui.components.AudioPlayerCard
import com.muzrc.tts.ui.components.engineDisplayName
import com.muzrc.tts.ui.components.formatDurationMs
import com.muzrc.tts.ui.components.formatFileSize
import com.muzrc.tts.ui.i18n.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    records: List<AudioRecord>,
    activeRecord: AudioRecord?,
    playbackState: PlaybackState,
    onTogglePlay: (AudioRecord) -> Unit,
    onSeek: (Long) -> Unit,
    onShare: (AudioRecord) -> Unit,
    onExport: (AudioRecord, ExportFolder) -> Unit,
    onDelete: (AudioRecord) -> Unit,
    onClearAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showClearAllDialog by remember { mutableStateOf(false) }
    var recordPendingDelete by remember { mutableStateOf<AudioRecord?>(null) }

    if (records.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = strings.libraryEmptyTitle,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.libraryEmptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val currentPlayingRecord = records.firstOrNull { it.id == playbackState.currentRecordId }
        ?: activeRecord?.takeIf { candidate -> records.any { it.id == candidate.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.libraryTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${records.size} ${strings.libraryCountSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = { showClearAllDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = strings.libraryClearAll,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (currentPlayingRecord != null) {
            item(key = "active_player") {
                AudioPlayerCard(
                    record = currentPlayingRecord,
                    playbackState = playbackState,
                    onTogglePlay = { onTogglePlay(currentPlayingRecord) },
                    onSeek = onSeek,
                    onShare = { onShare(currentPlayingRecord) },
                    onExport = { folder -> onExport(currentPlayingRecord, folder) }
                )
            }
        }

        items(records, key = { it.id }) { record ->
            val isPlaying = playbackState.currentRecordId == record.id && playbackState.isPlaying
            LibraryRecordCard(
                record = record,
                isPlaying = isPlaying,
                onTogglePlay = { onTogglePlay(record) },
                onShare = { onShare(record) },
                onExport = { folder -> onExport(record, folder) },
                onRequestDelete = { recordPendingDelete = record }
            )
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text(strings.libraryClearConfirmTitle) },
            text = { Text(strings.libraryClearConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        onClearAll()
                    }
                ) {
                    Text(strings.confirm, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val pending = recordPendingDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { recordPendingDelete = null },
            title = { Text(strings.libraryDeleteConfirmTitle) },
            text = { Text("${strings.libraryDeleteConfirmBody}\n\n${pending.fileName}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        recordPendingDelete = null
                        onDelete(pending)
                    }
                ) {
                    Text(strings.actionDelete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordPendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun LibraryRecordCard(
    record: AudioRecord,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onShare: () -> Unit,
    onExport: (ExportFolder) -> Unit,
    onRequestDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showExportMenu by remember { mutableStateOf(false) }

    val badgeContainer = when (record.engine) {
        TtsEngine.OPENAI -> MaterialTheme.colorScheme.primaryContainer
        TtsEngine.GEMINI -> MaterialTheme.colorScheme.secondaryContainer
        TtsEngine.OFFLINE -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeContent = when (record.engine) {
        TtsEngine.OPENAI -> MaterialTheme.colorScheme.onPrimaryContainer
        TtsEngine.GEMINI -> MaterialTheme.colorScheme.onSecondaryContainer
        TtsEngine.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) strings.actionPause else strings.actionPlay
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeContainer
                        ) {
                            Text(
                                text = engineDisplayName(record.engine),
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeContent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = record.voiceName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (record.scriptPreview.isNotBlank()) {
                        Text(
                            text = record.scriptPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${formatTimestamp(record.createdAt)} • ${record.extension.uppercase(Locale.ROOT)} • ${formatDurationMs(record.durationMs)} • ${formatFileSize(record.sizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    IconButton(onClick = { showExportMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = strings.actionSaveToDevice
                        )
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.saveToMusic) },
                            onClick = {
                                showExportMenu = false
                                onExport(ExportFolder.MUSIC)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.saveToDownloads) },
                            onClick = {
                                showExportMenu = false
                                onExport(ExportFolder.DOWNLOADS)
                            }
                        )
                    }
                }

                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = strings.actionShare
                    )
                }

                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = strings.actionDelete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return fmt.format(Date(epochMs))
}
