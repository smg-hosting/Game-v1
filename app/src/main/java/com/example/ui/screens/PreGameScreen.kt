package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRoute
import com.example.data.model.WeatherType
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun PreGameScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onNavigate: (AppRoute) -> Unit,
  onSelectArea: (String) -> Unit,
  onSelectWeather: (WeatherType) -> Unit,
  onOpenMapExplorer: () -> Unit,
  onStartDelivery: () -> Unit,
) {
  val selectedVehicle = GameCatalogs.vehicles.find { it.id == state.profile.selectedVehicleId } ?: GameCatalogs.vehicles.first()
  val activeJob = state.activeJob

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 10.dp)) {
    PageTopHeader(
      title = "Mission Prep",
      icon = Icons.Filled.SportsMotorsports,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = { onNavigate(AppRoute.Shop) },
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Left: Rider & Selected Motorcycle Preview Card
      GlassPanel(modifier = Modifier.weight(0.95f).fillMaxHeight()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(12.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RiderSidePortrait(modifier = Modifier.width(86.dp).height(112.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("RIDER READY", style = MaterialTheme.typography.labelSmall, color = EmeraldStart)
              Text(state.profile.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
              Text("Selected Vehicle:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              Text(selectedVehicle.name, style = MaterialTheme.typography.titleMedium, color = GoldStart)
              Text(selectedVehicle.category.label, style = MaterialTheme.typography.bodyMedium, color = CyanGlow)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { onNavigate(AppRoute.Garage) },
              modifier = Modifier.weight(1f).testTag("pregame_change_bike"),
              border = androidx.compose.foundation.BorderStroke(1.dp, PanelBorder),
            ) {
              Icon(Icons.Filled.TwoWheeler, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Change Bike", color = TextPrimary)
            }
            OutlinedButton(
              onClick = { onNavigate(AppRoute.Jobs) },
              modifier = Modifier.weight(1f).testTag("pregame_pick_job"),
              border = androidx.compose.foundation.BorderStroke(1.dp, GoldStart),
            ) {
              Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = GoldStart, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Select Job", color = GoldStart)
            }
          }
        }
      }

      // Center: Delivery Area & Weather Selector
      GlassPanel(modifier = Modifier.weight(1.35f).fillMaxHeight()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(12.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Delivery Area", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              TextButton(onClick = onOpenMapExplorer, modifier = Modifier.testTag("pregame_open_map")) {
                Icon(Icons.Filled.Map, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Explore Map", color = CyanGlow)
              }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(GameCatalogs.worldAreas) { area ->
                val selected = state.selectedArea == area
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) Color(0xFF1E3A5F) else NavyCard)
                    .border(1.4.dp, if (selected) GoldStart else PanelBorder, RoundedCornerShape(10.dp))
                    .clickable { onSelectArea(area) }
                    .testTag("area_chip_$area")
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                  Text(area, style = MaterialTheme.typography.labelLarge, color = if (selected) GoldStart else TextPrimary)
                }
              }
            }

            Text("Weather Preview", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(WeatherType.entries) { w ->
                val selected = state.selectedWeather == w
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) Color(0xFF1A2F5A) else NavyCard)
                    .border(1.4.dp, if (selected) CyanGlow else PanelBorder, RoundedCornerShape(10.dp))
                    .clickable { onSelectWeather(w) }
                    .testTag("weather_chip_${w.name}")
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                  Text(w.label, style = MaterialTheme.typography.labelLarge, color = if (selected) CyanGlow else TextPrimary)
                }
              }
            }
          }

          // Current Mission Brief
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFF0A1328))
              .border(1.dp, if (activeJob != null) EmeraldStart else PanelBorder, RoundedCornerShape(10.dp))
              .padding(10.dp),
          ) {
            if (activeJob != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("ACTIVE CONTRACT: ${activeJob.title}", style = MaterialTheme.typography.labelLarge, color = EmeraldStart)
                  Text("From ${activeJob.pickupName} → ${activeJob.dropName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(formatTk(activeJob.baseRewardCash), style = MaterialTheme.typography.titleMedium, color = GoldStart, fontWeight = FontWeight.Bold)
                  Text("${activeJob.estimatedDistanceKm} km • ${activeJob.difficulty.label}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("FREE ROAM / OPEN EXPLORATION", style = MaterialTheme.typography.labelLarge, color = CyanGlow)
                  Text("Ride freely across Bangladesh or pick a job contract for cash & XP.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                TextButton(onClick = { onNavigate(AppRoute.Jobs) }) {
                  Text("Pick Job", color = GoldStart)
                }
              }
            }
          }
        }
      }

      // Right: Start Delivery Action Panel
      GlassPanel(modifier = Modifier.width(210.dp).fillMaxHeight(), borderColor = GoldStart.copy(alpha = 0.65f)) {
        Column(
          modifier = Modifier.fillMaxSize().padding(14.dp),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldStart, modifier = Modifier.size(34.dp))
            Text(state.selectedArea, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(state.selectedWeather.label, style = MaterialTheme.typography.bodyMedium, color = CyanGlow)
            HorizontalDivider(color = PanelBorder, modifier = Modifier.padding(vertical = 4.dp))
            Text(
              text = "Single-Player Offline Ready",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = EmeraldStart,
            )
          }

          GoldCtaButton(
            text = if (activeJob != null) "Start Delivery" else "Start Ride",
            icon = Icons.Filled.PlayArrow,
            onClick = onStartDelivery,
            modifier = Modifier.fillMaxWidth(),
            testTag = "pregame_start_delivery_button",
          )
        }
      }
    }
  }
}
