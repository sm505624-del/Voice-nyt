package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackState
import com.example.audio.WavAudioUtils
import com.example.data.local.SavedTakeEntity
import com.example.model.CartoonMood
import com.example.model.CartoonPresets
import com.example.model.CharacterConfig
import com.example.model.CharacterRole
import com.example.model.DialogueLine
import com.example.model.StudioMode
import com.example.ui.components.AudioWaveformRow
import com.example.ui.components.CartoonCharacterAvatar
import com.example.ui.components.CharacterEditorSheet
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicInkMuted
import com.example.ui.theme.ComicOutline
import com.example.ui.theme.DuetGold
import com.example.ui.theme.DuetSoft
import com.example.ui.theme.MainHeroCoral
import com.example.ui.theme.MainHeroSoft
import com.example.ui.theme.SidekickCobalt
import com.example.ui.theme.SidekickSoft
import com.example.ui.theme.StudioCream
import com.example.ui.theme.StudioCrimson
import com.example.ui.theme.StudioCrimsonSoft
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceStudioScreen(viewModel: VoiceStudioViewModel) {
  val uiState by viewModel.uiState.collectAsState()
  val playbackState by viewModel.playbackState.collectAsState()
  val savedTakes by viewModel.savedTakes.collectAsState()
  val context = LocalContext.current

  uiState.editingCharacterRole?.let { role ->
    val config = if (role == CharacterRole.MAIN) uiState.mainConfig else uiState.sideConfig
    CharacterEditorSheet(
      initialConfig = config,
      onDismiss = { viewModel.closeCharacterEditor() },
      onSave = { updated ->
        viewModel.updateCharacterConfig(updated)
        viewModel.closeCharacterEditor()
      },
    )
  }

  Scaffold(
    containerColor = StudioCream,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "ToonDub Studio",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = ComicInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Hinglish Cartoon Dual-Voice Booth",
              style = MaterialTheme.typography.bodySmall,
              color = ComicInkMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioCream),
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = StudioSurface,
        tonalElevation = 0.dp,
      ) {
        StudioTab.entries.forEach { tab ->
          val selected = uiState.activeTab == tab
          val icon =
            when (tab) {
              StudioTab.QUICK_VOICE -> Icons.Rounded.Mic
              StudioTab.SCENE_BUILDER -> Icons.Rounded.Movie
              StudioTab.SAVED_TAKES -> Icons.Rounded.LibraryMusic
            }
          NavigationBarItem(
            selected = selected,
            onClick = { viewModel.selectTab(tab) },
            icon = { Icon(imageVector = icon, contentDescription = tab.title) },
            label = {
              Text(
                text =
                  if (tab == StudioTab.SAVED_TAKES && savedTakes.isNotEmpty()) {
                    "Clips (${savedTakes.size})"
                  } else {
                    tab.title
                  },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = MainHeroCoral,
                selectedTextColor = MainHeroCoral,
                indicatorColor = MainHeroSoft,
                unselectedIconColor = ComicInkMuted,
                unselectedTextColor = ComicInkMuted,
              ),
          )
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
    ) {
      if (uiState.errorMessage != null) {
        FeedbackBanner(
          message = uiState.errorMessage!!,
          isError = true,
          onDismiss = { viewModel.dismissError() },
        )
      } else if (uiState.statusBanner != null) {
        FeedbackBanner(
          message = uiState.statusBanner!!,
          isError = false,
          onDismiss = { viewModel.dismissStatus() },
        )
      }

      when (uiState.activeTab) {
        StudioTab.QUICK_VOICE ->
          QuickVoiceTabContent(
            uiState = uiState,
            playbackState = playbackState,
            viewModel = viewModel,
            onShareTake = { viewModel.shareTake(context, it) },
          )
        StudioTab.SCENE_BUILDER ->
          SceneBuilderTabContent(
            uiState = uiState,
            playbackState = playbackState,
            viewModel = viewModel,
            onShareTake = { viewModel.shareTake(context, it) },
          )
        StudioTab.SAVED_TAKES ->
          SavedTakesTabContent(
            takes = savedTakes,
            playbackState = playbackState,
            onTogglePlay = { viewModel.togglePlayTake(it) },
            onShare = { viewModel.shareTake(context, it) },
            onDelete = { viewModel.deleteTake(it) },
            onJumpToQuick = { viewModel.selectTab(StudioTab.QUICK_VOICE) },
          )
      }
    }
  }
}

@Composable
private fun FeedbackBanner(
  message: String,
  isError: Boolean,
  onDismiss: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    shape = RoundedCornerShape(12.dp),
    color = if (isError) StudioCrimsonSoft else Color(0xFFDCFCE7),
    border = BorderStroke(1.dp, if (isError) StudioCrimson else StudioEmerald),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = ComicInk,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Dismiss",
          tint = ComicInk,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun CartoonStageRow(
  mainConfig: CharacterConfig,
  sideConfig: CharacterConfig,
  studioMode: StudioMode,
  isPlaying: Boolean,
  playingModeName: String?,
  liveAmplitude: Float,
  onSelectMode: (StudioMode) -> Unit,
  onEditCharacter: (CharacterRole) -> Unit,
) {
  val mainSpeaking =
    isPlaying &&
      (playingModeName == StudioMode.MAIN_ONLY.name ||
        playingModeName == StudioMode.DUET_SCENE.name)
  val sideSpeaking =
    isPlaying &&
      (playingModeName == StudioMode.SIDE_ONLY.name ||
        playingModeName == StudioMode.DUET_SCENE.name)

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    StageCharacterCard(
      config = mainConfig,
      isSelected = studioMode == StudioMode.MAIN_ONLY || studioMode == StudioMode.DUET_SCENE,
      isSpeaking = mainSpeaking,
      amplitude = if (mainSpeaking) liveAmplitude else 0f,
      accent = MainHeroCoral,
      softBg = MainHeroSoft,
      onCardClick = { onSelectMode(StudioMode.MAIN_ONLY) },
      onEditClick = { onEditCharacter(CharacterRole.MAIN) },
      modifier = Modifier.weight(1f),
    )

    StageCharacterCard(
      config = sideConfig,
      isSelected = studioMode == StudioMode.SIDE_ONLY || studioMode == StudioMode.DUET_SCENE,
      isSpeaking = sideSpeaking,
      amplitude = if (sideSpeaking) liveAmplitude else 0f,
      accent = SidekickCobalt,
      softBg = SidekickSoft,
      onCardClick = { onSelectMode(StudioMode.SIDE_ONLY) },
      onEditClick = { onEditCharacter(CharacterRole.SIDE) },
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun StageCharacterCard(
  config: CharacterConfig,
  isSelected: Boolean,
  isSpeaking: Boolean,
  amplitude: Float,
  accent: Color,
  softBg: Color,
  onCardClick: () -> Unit,
  onEditClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onCardClick,
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = if (isSelected) softBg else StudioSurface,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else ComicOutline),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = config.role.label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = accent,
          maxLines = 1,
        )
        Surface(
          onClick = onEditClick,
          shape = CircleShape,
          color = StudioSurface,
          border = BorderStroke(1.dp, ComicOutline),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = "Customize ${config.displayName}",
            tint = ComicInk,
            modifier = Modifier.padding(5.dp).size(15.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      CartoonCharacterAvatar(
        role = config.role,
        isSpeaking = isSpeaking,
        isSelected = isSelected,
        amplitude = amplitude,
        size = 76.dp,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = config.displayName,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = ComicInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${config.voiceName} · ${"%.2f".format(config.pitch)}x",
        style = MaterialTheme.typography.bodySmall,
        color = ComicInkMuted,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun QuickVoiceTabContent(
  uiState: VoiceStudioUiState,
  playbackState: PlaybackState,
  viewModel: VoiceStudioViewModel,
  onShareTake: (SavedTakeEntity) -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    CartoonStageRow(
      mainConfig = uiState.mainConfig,
      sideConfig = uiState.sideConfig,
      studioMode = uiState.studioMode,
      isPlaying = playbackState.isPlaying,
      playingModeName = uiState.activeTake?.modeName,
      liveAmplitude = playbackState.liveAmplitude,
      onSelectMode = { viewModel.selectStudioMode(it) },
      onEditCharacter = { viewModel.openCharacterEditor(it) },
    )

    // Mode segmented selector: Main Hero / Sidekick / Both (Duet)
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = StudioSurfaceMuted,
      border = BorderStroke(1.dp, ComicOutline),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        StudioMode.entries.forEach { mode ->
          val active = uiState.studioMode == mode
          val activeColor =
            when (mode) {
              StudioMode.MAIN_ONLY -> MainHeroCoral
              StudioMode.SIDE_ONLY -> SidekickCobalt
              StudioMode.DUET_SCENE -> DuetGold
            }
          Surface(
            onClick = { viewModel.selectStudioMode(mode) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(9.dp),
            color = if (active) StudioSurface else Color.Transparent,
            border = if (active) BorderStroke(1.5.dp, activeColor) else null,
          ) {
            Box(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) ComicInk else ComicInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Mood / Lehja selector
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = "Cartoon Lehja (Tone & Delivery)",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = ComicInk,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CartoonMood.entries.forEach { mood ->
          val selected = uiState.selectedMood == mood
          Surface(
            onClick = { viewModel.selectMood(mood) },
            shape = RoundedCornerShape(10.dp),
            color = if (selected) ComicInk else StudioSurface,
            border = BorderStroke(1.dp, if (selected) ComicInk else ComicOutline),
          ) {
            Text(
              text = mood.label,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = if (selected) Color.White else ComicInk,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Dialogue Text Box(es)
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = StudioSurface,
      border = BorderStroke(1.5.dp, ComicOutline),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (uiState.studioMode == StudioMode.DUET_SCENE) {
          Text(
            text = "2-Character Banter Lines",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = ComicInk,
          )
          OutlinedTextField(
            value = uiState.duetMainLine,
            onValueChange = { viewModel.updateDuetMainLine(it) },
            label = { Text("${uiState.mainConfig.displayName} (Main Hero)") },
            minLines = 2,
            maxLines = 4,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MainHeroCoral,
                unfocusedBorderColor = ComicOutline,
              ),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = uiState.duetSideLine,
            onValueChange = { viewModel.updateDuetSideLine(it) },
            label = { Text("${uiState.sideConfig.displayName} (Sidekick)") },
            minLines = 2,
            maxLines = 4,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SidekickCobalt,
                unfocusedBorderColor = ComicOutline,
              ),
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          val activeChar =
            if (uiState.studioMode == StudioMode.MAIN_ONLY) uiState.mainConfig else uiState.sideConfig
          val accent =
            if (uiState.studioMode == StudioMode.MAIN_ONLY) MainHeroCoral else SidekickCobalt
          Text(
            text = "${activeChar.displayName} ka Dialogue Likho (Hindi / Hinglish / English)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = ComicInk,
          )
          OutlinedTextField(
            value = uiState.singleInputText,
            onValueChange = { viewModel.updateSingleInputText(it) },
            placeholder = {
              Text("Jaise: Arey bhai sun! Aaj toh teacher ne sabke saamne beizzati kar di!")
            },
            minLines = 3,
            maxLines = 6,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = ComicOutline,
              ),
            modifier = Modifier.fillMaxWidth(),
          )

          // Vocal tags
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Expressions:",
              style = MaterialTheme.typography.labelSmall,
              color = ComicInkMuted,
            )
            CartoonPresets.vocalTags.forEach { tag ->
              Surface(
                onClick = { viewModel.appendVocalTagToSingle(tag) },
                shape = RoundedCornerShape(8.dp),
                color = StudioSurfaceMuted,
                border = BorderStroke(1.dp, ComicOutline),
              ) {
                Text(
                  text = tag,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = ComicInk,
                  maxLines = 1,
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { viewModel.enhanceQuickText() },
            enabled = !uiState.isEnhancingText && !uiState.isGeneratingAudio,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, ComicInk),
            modifier = Modifier.weight(0.95f).height(48.dp),
          ) {
            if (uiState.isEnhancingText) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = ComicInk,
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Lehja Tadka",
              color = ComicInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          val btnColor =
            when (uiState.studioMode) {
              StudioMode.MAIN_ONLY -> MainHeroCoral
              StudioMode.SIDE_ONLY -> SidekickCobalt
              StudioMode.DUET_SCENE -> ComicInk
            }

          Button(
            onClick = { viewModel.generateQuickVoice() },
            enabled = !uiState.isGeneratingAudio && !uiState.isEnhancingText,
            colors = ButtonDefaults.buttonColors(containerColor = btnColor, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1.25f).height(48.dp),
          ) {
            if (uiState.isGeneratingAudio) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Generating...", maxLines = 1)
            } else {
              Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Bolke Sunao", fontWeight = FontWeight.Bold, maxLines = 1)
            }
          }
        }
      }
    }

    // Active Take Player
    uiState.activeTake?.let { take ->
      ActiveTakePlayerCard(
        take = take,
        playbackState = playbackState,
        onTogglePlay = { viewModel.togglePlayTake(take) },
        onShare = { onShareTake(take) },
      )
    }

    // Quick Hinglish Sample Presets
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Try Hinglish Comedy Presets",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = ComicInk,
      )
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CartoonPresets.samples.forEach { preset ->
          Surface(
            onClick = { viewModel.applyPreset(preset) },
            shape = RoundedCornerShape(10.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, ComicOutline),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
              Text(
                text = preset.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ComicInk,
                maxLines = 1,
              )
              Text(
                text = "${preset.mode.label} · ${preset.mood.shortTag}",
                style = MaterialTheme.typography.labelSmall,
                color = ComicInkMuted,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun SceneBuilderTabContent(
  uiState: VoiceStudioUiState,
  playbackState: PlaybackState,
  viewModel: VoiceStudioViewModel,
  onShareTake: (SavedTakeEntity) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.5.dp, ComicOutline),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Auto-Write 2-Character Cartoon Skit",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = ComicInk,
          )
          OutlinedTextField(
            value = uiState.sceneTopicInput,
            onValueChange = { viewModel.updateSceneTopic(it) },
            placeholder = { Text("Topic: Jaise hostel maggi, viva exam, ya cricket match") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Button(
            onClick = { viewModel.writeFunnySceneWithAi() },
            enabled = !uiState.isWritingScene && !uiState.isGeneratingAudio,
            colors = ButtonDefaults.buttonColors(containerColor = ComicInk, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(44.dp),
          ) {
            if (uiState.isWritingScene) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Writing Comedy Scene...")
            } else {
              Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Write Funny Dialogue Script", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    items(uiState.sceneLines, key = { it.id }) { line ->
      SceneDialogueLineCard(
        line = line,
        mainName = uiState.mainConfig.displayName,
        sideName = uiState.sideConfig.displayName,
        canDelete = uiState.sceneLines.size > 1,
        onToggleSpeaker = { viewModel.toggleSceneLineSpeaker(line.id) },
        onUpdateText = { viewModel.updateSceneLineText(line.id, it) },
        onCycleMood = {
          val all = CartoonMood.entries
          val nextIdx = (all.indexOf(line.mood) + 1) % all.size
          viewModel.updateSceneLineMood(line.id, all[nextIdx])
        },
        onDelete = { viewModel.removeSceneLine(line.id) },
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { viewModel.addSceneLine(CharacterRole.MAIN) },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.5.dp, MainHeroCoral),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = MainHeroCoral, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(uiState.mainConfig.displayName, color = MainHeroCoral, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = { viewModel.addSceneLine(CharacterRole.SIDE) },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.5.dp, SidekickCobalt),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, tint = SidekickCobalt, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(uiState.sideConfig.displayName, color = SidekickCobalt, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }

    item {
      Button(
        onClick = { viewModel.generateFullSceneVoice() },
        enabled = !uiState.isGeneratingAudio && !uiState.isWritingScene,
        colors = ButtonDefaults.buttonColors(containerColor = MainHeroCoral, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        if (uiState.isGeneratingAudio) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Generating Dual-Character Audio...")
        } else {
          Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Generate Full Scene Voice", fontWeight = FontWeight.Bold)
        }
      }
    }

    uiState.activeTake?.let { take ->
      item {
        ActiveTakePlayerCard(
          take = take,
          playbackState = playbackState,
          onTogglePlay = { viewModel.togglePlayTake(take) },
          onShare = { onShareTake(take) },
        )
      }
    }
  }
}

@Composable
private fun SceneDialogueLineCard(
  line: DialogueLine,
  mainName: String,
  sideName: String,
  canDelete: Boolean,
  onToggleSpeaker: () -> Unit,
  onUpdateText: (String) -> Unit,
  onCycleMood: () -> Unit,
  onDelete: () -> Unit,
) {
  val isMain = line.speaker == CharacterRole.MAIN
  val accent = if (isMain) MainHeroCoral else SidekickCobalt
  val softBg = if (isMain) MainHeroSoft else SidekickSoft
  val speakerName = if (isMain) mainName else sideName

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = StudioSurface,
    border = BorderStroke(1.5.dp, accent),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = onToggleSpeaker,
            shape = RoundedCornerShape(8.dp),
            color = softBg,
            border = BorderStroke(1.dp, accent),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = speakerName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
              )
              Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = "Switch Speaker",
                tint = accent,
                modifier = Modifier.size(15.dp),
              )
            }
          }

          Surface(
            onClick = onCycleMood,
            shape = RoundedCornerShape(8.dp),
            color = StudioSurfaceMuted,
          ) {
            Text(
              text = line.mood.shortTag,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Medium,
              color = ComicInk,
            )
          }
        }

        if (canDelete) {
          IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Remove line",
              tint = ComicInkMuted,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      OutlinedTextField(
        value = line.text,
        onValueChange = onUpdateText,
        placeholder = { Text("$speakerName ka dialogue likho...") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun ActiveTakePlayerCard(
  take: SavedTakeEntity,
  playbackState: PlaybackState,
  onTogglePlay: () -> Unit,
  onShare: () -> Unit,
) {
  val isCurrent = playbackState.playingTakeId == take.id
  val isPlaying = isCurrent && playbackState.isPlaying
  val dur = if (isCurrent && playbackState.durationMs > 0) playbackState.durationMs else take.durationMs
  val pos = if (isCurrent) playbackState.positionMs else 0L
  val progress = if (dur > 0) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
  val accent =
    when (take.modeName) {
      StudioMode.SIDE_ONLY.name -> SidekickCobalt
      StudioMode.DUET_SCENE.name -> DuetGold
      else -> MainHeroCoral
    }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = StudioSurface,
    border = BorderStroke(2.dp, ComicInk),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = take.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = ComicInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${take.moodLabel} · ${WavAudioUtils.formatDuration(pos)} / ${WavAudioUtils.formatDuration(dur)}",
            style = MaterialTheme.typography.bodySmall,
            color = ComicInkMuted,
            maxLines = 1,
          )
        }
        IconButton(onClick = onShare) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = "Export WAV",
            tint = ComicInk,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(accent)
              .clickable(onClick = onTogglePlay),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }

        AudioWaveformRow(
          bars = take.waveformBars(),
          progress = progress,
          accentColor = accent,
          modifier = Modifier.weight(1f),
          onClick = onTogglePlay,
        )
      }
    }
  }
}

@Composable
private fun SavedTakesTabContent(
  takes: List<SavedTakeEntity>,
  playbackState: PlaybackState,
  onTogglePlay: (SavedTakeEntity) -> Unit,
  onShare: (SavedTakeEntity) -> Unit,
  onDelete: (SavedTakeEntity) -> Unit,
  onJumpToQuick: () -> Unit,
) {
  if (takes.isEmpty()) {
    Box(
      modifier = Modifier.fillMaxSize().padding(28.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.LibraryMusic,
          contentDescription = null,
          tint = ComicInkMuted,
          modifier = Modifier.size(48.dp),
        )
        Text(
          text = "Abhi koi Cartoon Voice save nahi hai",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = ComicInk,
        )
        Text(
          text = "Quick Voice ya Scene Script mein text likh kar Bolke Sunao dabao — har generated WAV clip yahan save hogi.",
          style = MaterialTheme.typography.bodyMedium,
          color = ComicInkMuted,
        )
        Button(
          onClick = onJumpToQuick,
          colors = ButtonDefaults.buttonColors(containerColor = MainHeroCoral, contentColor = Color.White),
        ) {
          Text("Create First Voice")
        }
      }
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(takes, key = { it.id }) { take ->
      val isCurrent = playbackState.playingTakeId == take.id
      val isPlaying = isCurrent && playbackState.isPlaying
      val dur = if (isCurrent && playbackState.durationMs > 0) playbackState.durationMs else take.durationMs
      val pos = if (isCurrent) playbackState.positionMs else 0L
      val progress = if (dur > 0) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
      val accent =
        when (take.modeName) {
          StudioMode.SIDE_ONLY.name -> SidekickCobalt
          StudioMode.DUET_SCENE.name -> DuetGold
          else -> MainHeroCoral
        }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) accent else ComicOutline),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = take.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ComicInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${take.moodLabel} · ${WavAudioUtils.formatDuration(dur)}",
                style = MaterialTheme.typography.bodySmall,
                color = ComicInkMuted,
                maxLines = 1,
              )
            }
            Row {
              IconButton(onClick = { onShare(take) }) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = "Export WAV",
                  tint = ComicInk,
                )
              }
              IconButton(onClick = { onDelete(take) }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete",
                  tint = ComicInkMuted,
                )
              }
            }
          }

          Text(
            text = take.scriptText,
            style = MaterialTheme.typography.bodySmall,
            color = ComicInk,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )

          HorizontalDivider(color = ComicOutline)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(accent)
                  .clickable { onTogglePlay(take) },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
            AudioWaveformRow(
              bars = take.waveformBars(),
              progress = progress,
              accentColor = accent,
              modifier = Modifier.weight(1f),
              onClick = { onTogglePlay(take) },
            )
          }
        }
      }
    }
  }
}
