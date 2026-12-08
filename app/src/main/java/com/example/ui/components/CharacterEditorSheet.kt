package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CharacterConfig
import com.example.model.CharacterRole
import com.example.model.VoiceOption
import com.example.ui.theme.ComicInk
import com.example.ui.theme.ComicInkMuted
import com.example.ui.theme.ComicOutline
import com.example.ui.theme.MainHeroCoral
import com.example.ui.theme.MainHeroSoft
import com.example.ui.theme.SidekickCobalt
import com.example.ui.theme.SidekickSoft
import com.example.ui.theme.StudioSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterEditorSheet(
  initialConfig: CharacterConfig,
  onDismiss: () -> Unit,
  onSave: (CharacterConfig) -> Unit,
) {
  var name by remember(initialConfig) { mutableStateOf(initialConfig.displayName) }
  var selectedVoice by remember(initialConfig) { mutableStateOf(initialConfig.voiceName) }
  var speed by remember(initialConfig) { mutableFloatStateOf(initialConfig.speed) }
  var pitch by remember(initialConfig) { mutableFloatStateOf(initialConfig.pitch) }

  val accent = if (initialConfig.role == CharacterRole.MAIN) MainHeroCoral else SidekickCobalt
  val softBg = if (initialConfig.role == CharacterRole.MAIN) MainHeroSoft else SidekickSoft

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = StudioSurface,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CartoonCharacterAvatar(
          role = initialConfig.role,
          isSpeaking = false,
          isSelected = true,
          amplitude = 0f,
          size = 56.dp,
        )
        Column {
          Text(
            text = "${initialConfig.role.label} Voice Setup",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ComicInk,
          )
          Text(
            text = "Customize name, voice actor & cartoon pitch",
            style = MaterialTheme.typography.bodySmall,
            color = ComicInkMuted,
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Character Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Text(
        text = "Voice Base Persona",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = ComicInk,
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VoiceOption.entries.forEach { option ->
          val isChosen = selectedVoice == option.voiceName
          Surface(
            onClick = { selectedVoice = option.voiceName },
            shape = RoundedCornerShape(10.dp),
            color = if (isChosen) softBg else StudioSurface,
            border = BorderStroke(if (isChosen) 1.5.dp else 1.dp, if (isChosen) accent else ComicOutline),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = option.displayName,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = ComicInk,
                )
                Text(
                  text = option.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = ComicInkMuted,
                )
              }
              if (isChosen) {
                Text(
                  text = "Active",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = accent,
                )
              }
            }
          }
        }
      }

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Cartoon Speed",
            style = MaterialTheme.typography.labelLarge,
            color = ComicInk,
          )
          Text(
            text = "%.2fx".format(speed),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
          )
        }
        Slider(
          value = speed,
          onValueChange = { speed = it },
          valueRange = 0.80f..1.35f,
          colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
      }

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Cartoon Pitch",
            style = MaterialTheme.typography.labelLarge,
            color = ComicInk,
          )
          Text(
            text = "%.2fx".format(pitch),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
          )
        }
        Slider(
          value = pitch,
          onValueChange = { pitch = it },
          valueRange = 0.80f..1.35f,
          colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            if (initialConfig.role == CharacterRole.MAIN) {
              name = "Aarav"
              selectedVoice = VoiceOption.PUCK.voiceName
              speed = 1.08f
              pitch = 1.0f
            } else {
              name = "Chintu"
              selectedVoice = VoiceOption.FENRIR.voiceName
              speed = 1.12f
              pitch = 1.14f
            }
          },
          modifier = Modifier.weight(1f),
        ) {
          Text("Reset Default")
        }
        Button(
          onClick = {
            onSave(
              initialConfig.copy(
                displayName = name.trim().ifBlank { initialConfig.role.defaultSpeakerName },
                voiceName = selectedVoice,
                speed = speed,
                pitch = pitch,
              )
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
          modifier = Modifier.weight(1f),
        ) {
          Text("Save Voice")
        }
      }
    }
  }
}
