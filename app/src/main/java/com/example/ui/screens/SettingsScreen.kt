package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GameSettingsEntity
import com.example.data.model.CameraMode
import com.example.data.model.GameLanguage
import com.example.data.model.GraphicsQuality
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onUpdateSettings: (GameSettingsEntity) -> Unit,
  onResetSettings: () -> Unit,
) {
  val s = state.settings
  var showResetConfirm by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize().background(NavyBackdrop).safeDrawingPadding().padding(bottom = 10.dp)) {
    PageTopHeader(
      title = "Settings",
      icon = Icons.Filled.Settings,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
      extraRightContent = {
        OutlinedButton(
          onClick = { showResetConfirm = true },
          modifier = Modifier.height(36.dp).testTag("settings_reset_button"),
        ) {
          Text("Reset Settings", color = CrimsonRed)
        }
      },
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Graphics & Display
      GlassPanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
        LazyColumn(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item { Text("Graphics & Camera", style = MaterialTheme.typography.headlineSmall, color = GoldStart) }

          item {
            Text("Graphics Quality", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GraphicsQuality.entries.forEach { q ->
                FilterChip(
                  selected = s.graphicsQuality == q.name,
                  onClick = { onUpdateSettings(s.copy(graphicsQuality = q.name)) },
                  label = { Text(q.label) },
                )
              }
            }
          }

          item {
            Text("Render Scale: ${String.format("%.2fx", s.renderScale)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Slider(
              value = s.renderScale,
              onValueChange = { onUpdateSettings(s.copy(renderScale = it)) },
              valueRange = 0.6f..1.4f,
            )
          }

          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("Dynamic Shadows", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Switch(
                checked = s.shadowEnabled,
                onCheckedChange = { onUpdateSettings(s.copy(shadowEnabled = it)) },
              )
            }
          }

          item {
            Text("Default Camera Mode", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              CameraMode.entries.forEach { cm ->
                FilterChip(
                  selected = s.cameraMode == cm.name,
                  onClick = { onUpdateSettings(s.copy(cameraMode = cm.name)) },
                  label = { Text(cm.label) },
                )
              }
            }
          }
        }
      }

      // Audio, Controls & Preferences
      GlassPanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
        LazyColumn(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item { Text("Audio & Controls", style = MaterialTheme.typography.headlineSmall, color = CyanGlow) }

          item {
            Text("Sound Volume: ${(s.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Slider(
              value = s.soundVolume,
              onValueChange = { onUpdateSettings(s.copy(soundVolume = it)) },
            )
          }

          item {
            Text("Music Volume: ${(s.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Slider(
              value = s.musicVolume,
              onValueChange = { onUpdateSettings(s.copy(musicVolume = it)) },
            )
          }

          item {
            Text("Control Sensitivity: ${String.format("%.1fx", s.controlSensitivity)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Slider(
              value = s.controlSensitivity,
              onValueChange = { onUpdateSettings(s.copy(controlSensitivity = it)) },
              valueRange = 0.5f..1.8f,
            )
          }

          item {
            Text("Camera Sensitivity: ${String.format("%.1fx", s.cameraSensitivity)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Slider(
              value = s.cameraSensitivity,
              onValueChange = { onUpdateSettings(s.copy(cameraSensitivity = it)) },
              valueRange = 0.5f..1.8f,
            )
          }

          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("Vibration Feedback", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Switch(
                checked = s.vibrationEnabled,
                onCheckedChange = { onUpdateSettings(s.copy(vibrationEnabled = it)) },
              )
            }
          }

          item {
            Text("Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              GameLanguage.entries.forEach { lang ->
                FilterChip(
                  selected = s.language == lang.name,
                  onClick = { onUpdateSettings(s.copy(language = lang.name)) },
                  label = { Text(lang.label) },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = NavyCard,
      title = { Text("Reset Settings?", style = MaterialTheme.typography.headlineSmall, color = TextPrimary) },
      text = { Text("Restore graphics, audio, sensitivity, and language settings to defaults?", color = TextSecondary) },
      confirmButton = {
        GoldCtaButton(
          text = "Confirm",
          onClick = {
            onResetSettings()
            showResetConfirm = false
          },
        )
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("Cancel", color = TextSecondary) }
      },
    )
  }
}
