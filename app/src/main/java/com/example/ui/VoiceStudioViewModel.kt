package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CartoonAudioPlayer
import com.example.audio.PlaybackState
import com.example.audio.WavAudioUtils
import com.example.data.GeminiVoiceService
import com.example.data.local.SavedTakeEntity
import com.example.data.local.StudioDatabase
import com.example.model.CartoonMood
import com.example.model.CartoonPresets
import com.example.model.CharacterConfig
import com.example.model.CharacterRole
import com.example.model.DialogueLine
import com.example.model.SamplePreset
import com.example.model.StudioMode
import com.example.model.VoiceOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class StudioTab(val title: String) {
  QUICK_VOICE("Quick Voice"),
  SCENE_BUILDER("Scene Script"),
  SAVED_TAKES("Saved Clips"),
}

data class VoiceStudioUiState(
  val activeTab: StudioTab = StudioTab.QUICK_VOICE,
  val studioMode: StudioMode = StudioMode.MAIN_ONLY,
  val selectedMood: CartoonMood = CartoonMood.STORYTIME_ROAST,
  val singleInputText: String = CartoonPresets.samples.first().singleText,
  val duetMainLine: String = "Bhai kasam se bata raha hoon, aaj toh scene full tight ho gaya!",
  val duetSideLine: String = "|Arey| kya hua bhai?! Tune phir se kuch kaand kar diya kya? <laugh>",
  val sceneTopicInput: String = "",
  val sceneLines: List<DialogueLine> = CartoonPresets.samples.first().dialogueLines,
  val mainConfig: CharacterConfig =
    CharacterConfig(
      role = CharacterRole.MAIN,
      displayName = "Aarav",
      voiceName = VoiceOption.PUCK.voiceName,
      speed = 1.08f,
      pitch = 1.0f,
    ),
  val sideConfig: CharacterConfig =
    CharacterConfig(
      role = CharacterRole.SIDE,
      displayName = "Chintu",
      voiceName = VoiceOption.FENRIR.voiceName,
      speed = 1.12f,
      pitch = 1.14f,
    ),
  val isGeneratingAudio: Boolean = false,
  val isEnhancingText: Boolean = false,
  val isWritingScene: Boolean = false,
  val activeTake: SavedTakeEntity? = null,
  val errorMessage: String? = null,
  val statusBanner: String? = null,
  val editingCharacterRole: CharacterRole? = null,
)

class VoiceStudioViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext: Context = application.applicationContext
  private val voiceService = GeminiVoiceService()
  private val audioPlayer = CartoonAudioPlayer()
  private val takeDao = StudioDatabase.getInstance(appContext).savedTakeDao()

  private val _uiState = MutableStateFlow(VoiceStudioUiState())
  val uiState: StateFlow<VoiceStudioUiState> = _uiState.asStateFlow()

  val playbackState: StateFlow<PlaybackState> = audioPlayer.state

  val savedTakes: StateFlow<List<SavedTakeEntity>> =
    takeDao
      .observeAll()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private fun takesDir(): File = File(appContext.filesDir, "takes").apply { mkdirs() }

  fun selectTab(tab: StudioTab) {
    _uiState.update { it.copy(activeTab = tab, errorMessage = null, statusBanner = null) }
  }

  fun selectStudioMode(mode: StudioMode) {
    _uiState.update { it.copy(studioMode = mode, errorMessage = null) }
  }

  fun selectMood(mood: CartoonMood) {
    _uiState.update { it.copy(selectedMood = mood) }
  }

  fun updateSingleInputText(text: String) {
    _uiState.update { it.copy(singleInputText = text, errorMessage = null) }
  }

  fun appendVocalTagToSingle(tag: String) {
    _uiState.update { state ->
      val current = state.singleInputText.trimEnd()
      val updated = if (current.isEmpty()) tag else "$current $tag"
      state.copy(singleInputText = updated)
    }
  }

  fun updateDuetMainLine(text: String) {
    _uiState.update { it.copy(duetMainLine = text, errorMessage = null) }
  }

  fun updateDuetSideLine(text: String) {
    _uiState.update { it.copy(duetSideLine = text, errorMessage = null) }
  }

  fun updateSceneTopic(topic: String) {
    _uiState.update { it.copy(sceneTopicInput = topic) }
  }

  fun addSceneLine(speaker: CharacterRole) {
    _uiState.update { state ->
      val next =
        state.sceneLines +
          DialogueLine(
            speaker = speaker,
            mood = state.selectedMood,
            text = "",
          )
      state.copy(sceneLines = next)
    }
  }

  fun updateSceneLineText(id: String, text: String) {
    _uiState.update { state ->
      state.copy(
        sceneLines = state.sceneLines.map { if (it.id == id) it.copy(text = text) else it },
        errorMessage = null,
      )
    }
  }

  fun toggleSceneLineSpeaker(id: String) {
    _uiState.update { state ->
      state.copy(
        sceneLines =
          state.sceneLines.map {
            if (it.id == id) {
              val nextSpeaker =
                if (it.speaker == CharacterRole.MAIN) CharacterRole.SIDE else CharacterRole.MAIN
              it.copy(speaker = nextSpeaker)
            } else {
              it
            }
          }
      )
    }
  }

  fun updateSceneLineMood(id: String, mood: CartoonMood) {
    _uiState.update { state ->
      state.copy(
        sceneLines = state.sceneLines.map { if (it.id == id) it.copy(mood = mood) else it }
      )
    }
  }

  fun removeSceneLine(id: String) {
    _uiState.update { state ->
      if (state.sceneLines.size <= 1) return@update state
      state.copy(sceneLines = state.sceneLines.filterNot { it.id == id })
    }
  }

  fun applyPreset(preset: SamplePreset) {
    _uiState.update { state ->
      if (state.activeTab == StudioTab.SCENE_BUILDER && preset.dialogueLines.isNotEmpty()) {
        state.copy(
          selectedMood = preset.mood,
          sceneLines = preset.dialogueLines,
          errorMessage = null,
        )
      } else {
        val mainLine =
          preset.dialogueLines.firstOrNull { it.speaker == CharacterRole.MAIN }?.text
            ?: preset.singleText
        val sideLine =
          preset.dialogueLines.firstOrNull { it.speaker == CharacterRole.SIDE }?.text
            ?: state.duetSideLine
        state.copy(
          studioMode = preset.mode,
          selectedMood = preset.mood,
          singleInputText = preset.singleText,
          duetMainLine = mainLine,
          duetSideLine = sideLine,
          errorMessage = null,
        )
      }
    }
  }

  fun openCharacterEditor(role: CharacterRole) {
    _uiState.update { it.copy(editingCharacterRole = role) }
  }

  fun closeCharacterEditor() {
    _uiState.update { it.copy(editingCharacterRole = null) }
  }

  fun updateCharacterConfig(updated: CharacterConfig) {
    _uiState.update { state ->
      val next =
        if (updated.role == CharacterRole.MAIN) {
          state.copy(mainConfig = updated)
        } else {
          state.copy(sideConfig = updated)
        }
      next
    }
    val active = _uiState.value.activeTake
    if (active != null && playbackState.value.playingTakeId == active.id) {
      audioPlayer.updateSpeedAndPitch(updated.speed, updated.pitch)
    }
  }

  fun dismissError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  fun dismissStatus() {
    _uiState.update { it.copy(statusBanner = null) }
  }

  fun enhanceQuickText() {
    val state = _uiState.value
    if (state.isEnhancingText || state.isGeneratingAudio) return

    viewModelScope.launch {
      _uiState.update { it.copy(isEnhancingText = true, errorMessage = null, statusBanner = null) }
      try {
        when (state.studioMode) {
          StudioMode.MAIN_ONLY -> {
            val source = state.singleInputText.trim()
            if (source.isEmpty()) throw IllegalArgumentException("Pehle kuch text likho!")
            val rewritten =
              voiceService.enhanceTextWithLehja(source, CharacterRole.MAIN, state.selectedMood)
            _uiState.update { it.copy(singleInputText = rewritten, isEnhancingText = false) }
          }
          StudioMode.SIDE_ONLY -> {
            val source = state.singleInputText.trim()
            if (source.isEmpty()) throw IllegalArgumentException("Pehle kuch text likho!")
            val rewritten =
              voiceService.enhanceTextWithLehja(source, CharacterRole.SIDE, state.selectedMood)
            _uiState.update { it.copy(singleInputText = rewritten, isEnhancingText = false) }
          }
          StudioMode.DUET_SCENE -> {
            val mSrc = state.duetMainLine.trim()
            val sSrc = state.duetSideLine.trim()
            if (mSrc.isEmpty() && sSrc.isEmpty()) {
              throw IllegalArgumentException("Main ya Side character ka text likho!")
            }
            val newMain =
              if (mSrc.isNotEmpty()) {
                voiceService.enhanceTextWithLehja(mSrc, CharacterRole.MAIN, state.selectedMood)
              } else {
                ""
              }
            val newSide =
              if (sSrc.isNotEmpty()) {
                voiceService.enhanceTextWithLehja(sSrc, CharacterRole.SIDE, state.selectedMood)
              } else {
                ""
              }
            _uiState.update {
              it.copy(
                duetMainLine = newMain,
                duetSideLine = newSide,
                isEnhancingText = false,
              )
            }
          }
        }
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isEnhancingText = false,
            errorMessage = e.message ?: "Text punch-up fail ho gaya.",
          )
        }
      }
    }
  }

  fun generateQuickVoice() {
    val state = _uiState.value
    if (state.isGeneratingAudio) return

    viewModelScope.launch {
      _uiState.update { it.copy(isGeneratingAudio = true, errorMessage = null, statusBanner = null) }
      try {
        val wavBytes: ByteArray
        val scriptPreview: String
        val title: String
        val speed: Float
        val pitch: Float

        when (state.studioMode) {
          StudioMode.MAIN_ONLY -> {
            val text = state.singleInputText.trim()
            if (text.isEmpty()) throw IllegalArgumentException("Bolne ke liye text likho!")
            wavBytes =
              voiceService.generateSingleVoice(text, state.mainConfig, state.selectedMood)
            scriptPreview = text
            title = "${state.mainConfig.displayName} · ${state.selectedMood.shortTag}"
            speed = state.mainConfig.speed
            pitch = state.mainConfig.pitch
          }
          StudioMode.SIDE_ONLY -> {
            val text = state.singleInputText.trim()
            if (text.isEmpty()) throw IllegalArgumentException("Bolne ke liye text likho!")
            wavBytes =
              voiceService.generateSingleVoice(text, state.sideConfig, state.selectedMood)
            scriptPreview = text
            title = "${state.sideConfig.displayName} · ${state.selectedMood.shortTag}"
            speed = state.sideConfig.speed
            pitch = state.sideConfig.pitch
          }
          StudioMode.DUET_SCENE -> {
            val mText = state.duetMainLine.trim()
            val sText = state.duetSideLine.trim()
            val duetLines =
              buildList {
                if (mText.isNotEmpty()) {
                  add(
                    DialogueLine(
                      speaker = CharacterRole.MAIN,
                      mood = state.selectedMood,
                      text = mText,
                    )
                  )
                }
                if (sText.isNotEmpty()) {
                  add(
                    DialogueLine(
                      speaker = CharacterRole.SIDE,
                      mood = state.selectedMood,
                      text = sText,
                    )
                  )
                }
              }
            if (duetLines.isEmpty()) {
              throw IllegalArgumentException("Dono characters ka dialogue likho!")
            }
            wavBytes =
              if (duetLines.size == 1) {
                val only = duetLines.first()
                val cfg =
                  if (only.speaker == CharacterRole.MAIN) state.mainConfig else state.sideConfig
                voiceService.generateSingleVoice(only.text, cfg, only.mood)
              } else {
                voiceService.generateDialogueVoice(duetLines, state.mainConfig, state.sideConfig)
              }
            scriptPreview =
              duetLines.joinToString("\n") { line ->
                val name =
                  if (line.speaker == CharacterRole.MAIN) state.mainConfig.displayName
                  else state.sideConfig.displayName
                "$name: ${line.text}"
              }
            title = "${state.mainConfig.displayName} & ${state.sideConfig.displayName} · Duet"
            speed = 1.06f
            pitch = 1.0f
          }
        }

        saveAndPlayTake(
          title = title,
          scriptText = scriptPreview,
          modeName = state.studioMode.name,
          moodLabel = state.selectedMood.label,
          wavBytes = wavBytes,
          speed = speed,
          pitch = pitch,
        )
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isGeneratingAudio = false,
            errorMessage = e.message ?: "Voice generate nahi ho paayi.",
          )
        }
      }
    }
  }

  fun writeFunnySceneWithAi() {
    val state = _uiState.value
    if (state.isWritingScene || state.isGeneratingAudio) return

    viewModelScope.launch {
      _uiState.update { it.copy(isWritingScene = true, errorMessage = null, statusBanner = null) }
      try {
        val lines = voiceService.generateFunnyScene(state.sceneTopicInput, state.selectedMood)
        _uiState.update {
          it.copy(
            sceneLines = lines,
            isWritingScene = false,
            statusBanner = "Funny scene script ready hai! Ab Generate Scene Voice dabao.",
          )
        }
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isWritingScene = false,
            errorMessage = e.message ?: "Scene likhne mein dikkat aayi.",
          )
        }
      }
    }
  }

  fun generateFullSceneVoice() {
    val state = _uiState.value
    if (state.isGeneratingAudio) return

    viewModelScope.launch {
      _uiState.update { it.copy(isGeneratingAudio = true, errorMessage = null, statusBanner = null) }
      try {
        val validLines = state.sceneLines.filter { it.text.isNotBlank() }
        if (validLines.isEmpty()) {
          throw IllegalArgumentException("Scene mein kam se kam ek line likho!")
        }

        val hasMain = validLines.any { it.speaker == CharacterRole.MAIN }
        val hasSide = validLines.any { it.speaker == CharacterRole.SIDE }

        val wavBytes =
          if (hasMain && hasSide) {
            voiceService.generateDialogueVoice(validLines, state.mainConfig, state.sideConfig)
          } else {
            val singleCfg = if (hasMain) state.mainConfig else state.sideConfig
            val combinedText = validLines.joinToString(" ") { it.text.trim() }
            voiceService.generateSingleVoice(combinedText, singleCfg, validLines.first().mood)
          }

        val preview =
          validLines.joinToString("\n") { line ->
            val name =
              if (line.speaker == CharacterRole.MAIN) state.mainConfig.displayName
              else state.sideConfig.displayName
            "$name: ${line.text.trim()}"
          }

        saveAndPlayTake(
          title = "${state.mainConfig.displayName} & ${state.sideConfig.displayName} · Scene (${validLines.size} lines)",
          scriptText = preview,
          modeName = StudioMode.DUET_SCENE.name,
          moodLabel = state.selectedMood.label,
          wavBytes = wavBytes,
          speed = 1.05f,
          pitch = 1.0f,
        )
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isGeneratingAudio = false,
            errorMessage = e.message ?: "Scene voice generate nahi ho paayi.",
          )
        }
      }
    }
  }

  private suspend fun saveAndPlayTake(
    title: String,
    scriptText: String,
    modeName: String,
    moodLabel: String,
    wavBytes: ByteArray,
    speed: Float,
    pitch: Float,
  ) {
    val takeId = UUID.randomUUID().toString()
    val file = File(takesDir(), "take_$takeId.wav")
    withContext(Dispatchers.IO) { file.writeBytes(wavBytes) }
    val durationMs = WavAudioUtils.calculateDurationMs(wavBytes)
    val envelope = WavAudioUtils.extractAmplitudeEnvelope(wavBytes, 36)
    val entity =
      SavedTakeEntity(
        id = takeId,
        title = title,
        scriptText = scriptText,
        modeName = modeName,
        moodLabel = moodLabel,
        filePath = file.absolutePath,
        durationMs = durationMs,
        speed = speed,
        pitch = pitch,
        waveformSerialized = envelope.joinToString(",") { "%.3f".format(it) },
        createdAtMillis = System.currentTimeMillis(),
      )
    takeDao.insert(entity)

    _uiState.update {
      it.copy(
        isGeneratingAudio = false,
        activeTake = entity,
        statusBanner = "Cartoon voice ready aur Saved Clips mein save ho gayi!",
      )
    }
    audioPlayer.playFile(
      takeId = entity.id,
      file = file,
      speed = speed,
      pitch = pitch,
      envelope = envelope,
    )
  }

  fun togglePlayTake(take: SavedTakeEntity) {
    val file = File(take.filePath)
    if (!file.exists()) {
      _uiState.update { it.copy(errorMessage = "Audio file device par nahi mili.") }
      return
    }
    _uiState.update { it.copy(activeTake = take) }
    audioPlayer.togglePlayPause(
      takeId = take.id,
      file = file,
      speed = take.speed,
      pitch = take.pitch,
      envelope = take.waveformBars(),
    )
  }

  fun deleteTake(take: SavedTakeEntity) {
    viewModelScope.launch {
      if (playbackState.value.playingTakeId == take.id) {
        audioPlayer.stop()
      }
      withContext(Dispatchers.IO) {
        val f = File(take.filePath)
        if (f.exists()) f.delete()
      }
      takeDao.deleteById(take.id)
      _uiState.update { state ->
        if (state.activeTake?.id == take.id) state.copy(activeTake = null) else state
      }
    }
  }

  fun shareTake(context: Context, take: SavedTakeEntity) {
    val file = File(take.filePath)
    if (!file.exists()) {
      _uiState.update { it.copy(errorMessage = "Audio file share karne ke liye nahi mili.") }
      return
    }
    val uri =
      FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
      )
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "audio/wav"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, take.title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(shareIntent, "Export Cartoon Voice (.wav)"))
  }

  override fun onCleared() {
    super.onCleared()
    audioPlayer.release()
  }
}
