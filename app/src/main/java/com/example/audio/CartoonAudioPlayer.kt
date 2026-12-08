package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackState(
  val playingTakeId: String? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val liveAmplitude: Float = 0f,
)

class CartoonAudioPlayer {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null
  private var currentEnvelope: List<Float> = emptyList()

  private val _state = MutableStateFlow(PlaybackState())
  val state: StateFlow<PlaybackState> = _state.asStateFlow()

  fun playFile(
    takeId: String,
    file: File,
    speed: Float = 1.0f,
    pitch: Float = 1.0f,
    envelope: List<Float> = emptyList(),
  ) {
    if (!file.exists()) return
    stop()
    currentEnvelope = envelope

    try {
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
        setDataSource(file.absolutePath)
        prepare()
        applySpeedAndPitch(this, speed, pitch)
        setOnCompletionListener {
          progressJob?.cancel()
          _state.value =
            PlaybackState(
              playingTakeId = takeId,
              isPlaying = false,
              positionMs = 0L,
              durationMs = duration.toLong().coerceAtLeast(0L),
              liveAmplitude = 0f,
            )
        }
        start()
      }
      mediaPlayer = player
      _state.value =
        PlaybackState(
          playingTakeId = takeId,
          isPlaying = true,
          positionMs = 0L,
          durationMs = player.duration.toLong().coerceAtLeast(0L),
          liveAmplitude = 0.35f,
        )
      startProgressPolling(takeId)
    } catch (_: Exception) {
      stop()
    }
  }

  fun togglePlayPause(
    takeId: String,
    file: File,
    speed: Float,
    pitch: Float,
    envelope: List<Float>,
  ) {
    val player = mediaPlayer
    if (player != null && _state.value.playingTakeId == takeId) {
      if (player.isPlaying) {
        player.pause()
        progressJob?.cancel()
        _state.value = _state.value.copy(isPlaying = false, liveAmplitude = 0f)
      } else {
        applySpeedAndPitch(player, speed, pitch)
        player.start()
        _state.value = _state.value.copy(isPlaying = true)
        startProgressPolling(takeId)
      }
    } else {
      playFile(takeId, file, speed, pitch, envelope)
    }
  }

  fun updateSpeedAndPitch(speed: Float, pitch: Float) {
    val player = mediaPlayer ?: return
    if (_state.value.isPlaying) {
      applySpeedAndPitch(player, speed, pitch)
    }
  }

  private fun applySpeedAndPitch(player: MediaPlayer, speed: Float, pitch: Float) {
    try {
      val params =
        PlaybackParams().apply {
          this.speed = speed.coerceIn(0.6f, 1.8f)
          this.pitch = pitch.coerceIn(0.6f, 1.8f)
        }
      player.playbackParams = params
    } catch (_: Exception) {
      // Some emulators/devices restrict extreme PlaybackParams ranges
    }
  }

  private fun startProgressPolling(takeId: String) {
    progressJob?.cancel()
    progressJob =
      scope.launch {
        while (true) {
          val player = mediaPlayer ?: break
          val playing =
            try {
              player.isPlaying
            } catch (_: Exception) {
              false
            }
          if (!playing) break

          val pos = player.currentPosition.toLong().coerceAtLeast(0L)
          val dur = player.duration.toLong().coerceAtLeast(1L)
          val progress = pos.toFloat() / dur.toFloat()
          val amp =
            if (currentEnvelope.isNotEmpty()) {
              WavAudioUtils.sampleEnvelopeAtProgress(currentEnvelope, progress)
            } else {
              0.5f
            }

          _state.value =
            PlaybackState(
              playingTakeId = takeId,
              isPlaying = true,
              positionMs = pos,
              durationMs = dur,
              liveAmplitude = amp,
            )
          delay(45L)
        }
      }
  }

  fun stop() {
    progressJob?.cancel()
    progressJob = null
    try {
      mediaPlayer?.stop()
    } catch (_: Exception) {}
    try {
      mediaPlayer?.release()
    } catch (_: Exception) {}
    mediaPlayer = null
    _state.value = PlaybackState()
  }

  fun release() {
    stop()
  }
}
