package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MissionCategory
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun ProfileScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onSaveProfile: (String, String) -> Unit,
  onManualSave: () -> Unit,
  onResetCareer: () -> Unit,
) {
  val p = state.profile
  var editedName by remember(p.name) { mutableStateOf(p.name) }
  var showResetConfirm by remember { mutableStateOf(false) }

  val ownedCount = state.vehicles.count { it.unlocked }
  val achievementsDone = GameCatalogs.missions.count {
    it.category == MissionCategory.ACHIEVEMENT && (state.missionProgress[it.id]?.progress ?: 0) >= it.target
  }

  Column(modifier = Modifier.fillMaxSize().background(NavyBackdrop).safeDrawingPadding().padding(bottom = 10.dp)) {
    PageTopHeader(
      title = "Player Profile",
      icon = Icons.Filled.Person,
      cashBalance = p.cashBalance,
      gemBalance = p.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Left Identity & Save Controls
      GlassPanel(modifier = Modifier.width(270.dp).fillMaxHeight()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_avatar_sayed),
              contentDescription = "Rider Avatar",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(84.dp).clip(CircleShape).border(2.5.dp, GoldStart, CircleShape),
            )
            Text("Level ${p.level} Courier", style = MaterialTheme.typography.titleMedium, color = GoldStart)
            OutlinedTextField(
              value = editedName,
              onValueChange = { if (it.length <= 22) editedName = it },
              label = { Text("Rider Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
            )
            EmeraldButton(
              text = "Update Name",
              onClick = { onSaveProfile(editedName, p.avatarId) },
              modifier = Modifier.fillMaxWidth(),
              testTag = "profile_update_name",
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = onManualSave,
              modifier = Modifier.weight(1f).testTag("profile_manual_save"),
            ) {
              Text("Save Now", color = CyanGlow)
            }
            OutlinedButton(
              onClick = { showResetConfirm = true },
              modifier = Modifier.weight(1f).testTag("profile_reset_button"),
            ) {
              Text("Reset", color = CrimsonRed)
            }
          }
        }
      }

      // Right Career Statistics Grid
      GlassPanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Career Statistics", style = MaterialTheme.typography.headlineSmall, color = GoldStart)
          LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item { ProfileStatCard("Total Deliveries", "${p.totalDeliveries}", Icons.Filled.LocalShipping, CyanGlow) }
            item { ProfileStatCard("Successful", "${p.successfulDeliveries}", Icons.Filled.CheckCircle, EmeraldStart) }
            item { ProfileStatCard("Failed", "${p.failedDeliveries}", Icons.Filled.Cancel, CrimsonRed) }
            item { ProfileStatCard("Total Distance", String.format(Locale.US, "%.2f km", p.totalDistanceMeters / 1000f), Icons.Filled.Map, GoldStart) }
            item { ProfileStatCard("Total Earnings", formatTk(p.totalEarningsCash.toInt()), Icons.Filled.MonetizationOn, GoldStart) }
            item { ProfileStatCard("Owned Vehicles", "$ownedCount / ${GameCatalogs.vehicles.size}", Icons.Filled.TwoWheeler, CyanGlow) }
            item { ProfileStatCard("Achievements", "$achievementsDone", Icons.Filled.EmojiEvents, GemViolet) }
            item { ProfileStatCard("Fuel Packs", "${p.fuelPacks}", Icons.Filled.LocalGasStation, EmeraldStart) }
            item { ProfileStatCard("Repair Kits", "${p.repairKits}", Icons.Filled.Build, GoldStart) }
          }
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = NavyCard,
      title = { Text("Reset Career Progress?", style = MaterialTheme.typography.headlineSmall, color = CrimsonRed) },
      text = { Text("This clears all offline vehicles, balances, missions, and statistics back to a new courier save.", color = TextPrimary) },
      confirmButton = {
        Button(
          onClick = {
            onResetCareer()
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
        ) { Text("Confirm Reset", color = Color.White) }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("Cancel", color = TextSecondary) }
      },
    )
  }
}

@Composable
private fun ProfileStatCard(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(NavyCard)
      .border(1.dp, PanelBorder, RoundedCornerShape(12.dp))
      .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    Text(value, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
    Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
  }
}
