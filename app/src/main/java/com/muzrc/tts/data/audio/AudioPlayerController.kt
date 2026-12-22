package com.muzrc.tts.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import com.muzrc.tts.data.model.AudioRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackState(
    val currentRecordId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

class AudioPlayerController(context: Context) {

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
        }
    }

    fun togglePlayPause(record: AudioRecord) {
        val current = _state.value
        if (current.currentRecordId == record.id && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
        } else {
            play(record)
        }
    }

    fun play(record: AudioRecord) {
        val file = File(record.filePath)
        if (!file.exists()) {
            _state.value = PlaybackState(errorMessage = "Audio file not found.")
            return
        }

        stopInternal(resetState = false)

        if (!requestAudioFocus()) {
            _state.value = PlaybackState(errorMessage = "Could not acquire audio focus.")
            return
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setDataSource(file.absolutePath)
                setOnCompletionListener { mp ->
                    stopProgressUpdates()
                    abandonAudioFocus()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = mp.duration.toLong().coerceAtLeast(0L)
                    )
                }
                setOnErrorListener { _, what, extra ->
                    stopInternal(resetState = false)
                    _state.value = PlaybackState(
                        currentRecordId = record.id,
                        errorMessage = "Playback error ($what/$extra)."
                    )
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _state.value = PlaybackState(
                currentRecordId = record.id,
                isPlaying = true,
                positionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(record.durationMs),
                errorMessage = null
            )
            startProgressUpdates()
        } catch (e: Exception) {
            stopInternal(resetState = false)
            _state.value = PlaybackState(
                currentRecordId = record.id,
                errorMessage = e.localizedMessage ?: "Failed to play audio."
            )
        }
    }

    fun pause() {
        val player = mediaPlayer ?: return
        if (runCatching { player.isPlaying }.getOrDefault(false)) {
            runCatching { player.pause() }
        }
        stopProgressUpdates()
        _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = runCatching { player.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
        )
    }

    fun resume() {
        val player = mediaPlayer ?: return
        if (!requestAudioFocus()) return
        runCatching {
            player.start()
            _state.value = _state.value.copy(isPlaying = true, errorMessage = null)
            startProgressUpdates()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        runCatching {
            player.seekTo(clamped.toInt())
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    fun stop() {
        stopInternal(resetState = true)
    }

    private fun stopInternal(resetState: Boolean) {
        stopProgressUpdates()
        abandonAudioFocus()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        if (resetState) {
            _state.value = PlaybackState()
        }
    }

    private fun startProgressUpdates() {
        stopProgressUpdates()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    _state.value = _state.value.copy(
                        positionMs = runCatching { player.currentPosition.toLong() }.getOrDefault(0L),
                        durationMs = runCatching { player.duration.toLong() }.getOrDefault(_state.value.durationMs)
                    )
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun requestAudioFocus(): Boolean {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(audioAttributes)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = req
        return audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    fun release() {
        stopInternal(resetState = true)
        scope.cancel()
    }
}
