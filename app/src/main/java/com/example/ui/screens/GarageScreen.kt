package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomizeCategory
import com.example.data.model.VehicleRarity
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.min

@Composable
fun GarageScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onOpenCustomize: (CustomizeCategory) -> Unit,
  onInspectVehicle: (String) -> Unit,
  onSelectOrBuyVehicle: (String) -> Unit,
) {
  val vehicles = GameCatalogs.vehicles
  val currentSpec = vehicles.find { it.id == state.inspectedVehicleId } ?: vehicles.first()
  val owned = state.vehicles.find { it.vehicleId == currentSpec.id }
  val isUnlocked = owned?.unlocked == true || (owned?.trialExpiresAt ?: 0L) > System.currentTimeMillis()
  val isEquipped = state.profile.selectedVehicleId == currentSpec.id

  val currentIdx = vehicles.indexOfFirst { it.id == currentSpec.id }.coerceAtLeast(0)

  Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Garage",
      icon = Icons.Filled.Build,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
      modifier = Modifier.align(Alignment.TopCenter),
    )

    // Left Navigation Tabs (Bikes, Rider, Box, Upgrade, Skin — matching Image 6)
    Column(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(start = 12.dp, bottom = 52.dp)
        .width(142.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LeftCategoryPill("Bikes", Icons.Filled.TwoWheeler, selected = true, onClick = {}, testTag = "garage_tab_bikes")
      LeftCategoryPill("Rider", Icons.Filled.Person, selected = false, onClick = { onOpenCustomize(CustomizeCategory.OUTFIT) }, testTag = "garage_tab_rider")
      LeftCategoryPill("Box", Icons.Filled.Inventory2, selected = false, onClick = { onOpenCustomize(CustomizeCategory.BOX) }, testTag = "garage_tab_box")
      LeftCategoryPill("Upgrade", Icons.Filled.KeyboardDoubleArrowUp, selected = false, onClick = { onOpenCustomize(CustomizeCategory.BIKE) }, testTag = "garage_tab_upgrade")
      LeftCategoryPill("Skin", Icons.Filled.Checkroom, selected = false, onClick = { onOpenCustomize(CustomizeCategory.PAINT) }, testTag = "garage_tab_skin")
    }

    // Center Vehicle Banner + Left/Right Cycle Arrows over 3D Turntable
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 56.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      GlassPanel(cornerRadius = 10, borderColor = CyanGlow.copy(alpha = 0.6f)) {
        Column(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(currentSpec.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                  when (currentSpec.rarity) {
                    VehicleRarity.LEGENDARY -> GoldEnd
                    VehicleRarity.EPIC -> GemViolet
                    VehicleRarity.RARE -> BlueActionStart
                    VehicleRarity.COMMON -> Color(0xFF475569)
                  }
                )
                .padding(horizontal = 8.dp, vertical = 1.dp),
            ) {
              Text(currentSpec.rarity.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White)
            }
            Text(currentSpec.category.label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextSecondary)
          }
        }
      }
    }

    // Turntable Left / Right Arrows
    IconButton(
      onClick = {
        val prev = vehicles[(currentIdx - 1 + vehicles.size) % vehicles.size]
        onInspectVehicle(prev.id)
      },
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(start = 172.dp, bottom = 46.dp)
        .size(48.dp)
        .clip(CircleShape)
        .background(Color(0xAA0D152B))
        .testTag("garage_prev_vehicle"),
    ) {
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Vehicle", tint = GoldStart, modifier = Modifier.size(34.dp))
    }
    IconButton(
      onClick = {
        val next = vehicles[(currentIdx + 1) % vehicles.size]
        onInspectVehicle(next.id)
      },
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 250.dp, bottom = 46.dp)
        .size(48.dp)
        .clip(CircleShape)
        .background(Color(0xAA0D152B))
        .testTag("garage_next_vehicle"),
    ) {
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Vehicle", tint = GoldStart, modifier = Modifier.size(34.dp))
    }

    // Right Panel: Bike Stats + Upgrade & Select/Buy CTA (matching Image 6)
    GlassPanel(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 12.dp, bottom = 42.dp)
        .width(226.dp),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("Bike Stats", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        val spd = min(100, currentSpec.baseSpeed + ((owned?.speedLevel ?: 1) - 1) * 2)
        val acc = min(100, currentSpec.baseAccel + ((owned?.accelLevel ?: 1) - 1) * 2)
        val hnd = min(100, currentSpec.baseHandling + ((owned?.handlingLevel ?: 1) - 1) * 2)
        val brk = min(100, currentSpec.baseBrake + ((owned?.brakeLevel ?: 1) - 1) * 2)
        val fuel = owned?.fuelPercent ?: currentSpec.baseFuelCapacity

        StatProgressRow("Speed", Icons.Filled.Speed, spd)
        StatProgressRow("Acceleration", Icons.Filled.FlashOn, acc)
        StatProgressRow("Handling", Icons.Filled.Explore, hnd)
        StatProgressRow("Brake", Icons.Filled.DiscFull, brk)
        StatProgressRow("Fuel", Icons.Filled.LocalGasStation, fuel)

        Text(
          text = "Condition: ${owned?.conditionPercent ?: 100}% • Lv.${currentSpec.requiredLevel}+",
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
          color = TextSecondary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          EmeraldButton(
            text = "Upgrade",
            icon = Icons.Filled.Build,
            onClick = { onOpenCustomize(CustomizeCategory.BIKE) },
            modifier = Modifier.weight(1f),
            testTag = "garage_upgrade_button",
          )
          if (isEquipped) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1E3A5F))
                .border(1.dp, CyanGlow, RoundedCornerShape(14.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Text("Equipped", style = MaterialTheme.typography.labelLarge, color = CyanGlow)
            }
          } else {
            GoldCtaButton(
              text = if (isUnlocked) "Select" else formatTk(currentSpec.priceCash),
              onClick = { onSelectOrBuyVehicle(currentSpec.id) },
              modifier = Modifier.weight(1f),
              testTag = "garage_select_buy_button",
            )
          }
        }
      }
    }

    // Bottom Vehicle Strip (matching Image 6)
    LazyRow(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(vehicles) { spec ->
        val own = state.vehicles.find { it.vehicleId == spec.id }
        val unlocked = own?.unlocked == true || (own?.trialExpiresAt ?: 0L) > System.currentTimeMillis()
        val equipped = state.profile.selectedVehicleId == spec.id
        val inspected = currentSpec.id == spec.id

        Box(
          modifier = Modifier
            .width(126.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (inspected) Color(0xEE1F2B4D) else NavyPanel)
            .border(
              width = if (inspected) 2.dp else 1.dp,
              color = if (inspected) GoldStart else PanelBorder,
              shape = RoundedCornerShape(10.dp),
            )
            .clickable { onInspectVehicle(spec.id) }
            .testTag("garage_card_${spec.id}")
            .padding(8.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Icon(
              imageVector = if (spec.category.name.contains("TRUCK") || spec.category.name.contains("VAN")) Icons.Filled.LocalShipping else Icons.Filled.TwoWheeler,
              contentDescription = spec.name,
              tint = Color(android.graphics.Color.parseColor(spec.defaultPaintHex)),
              modifier = Modifier.size(24.dp),
            )
            Text(spec.name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = TextPrimary, maxLines = 1)
          }
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .size(20.dp)
              .clip(CircleShape)
              .background(if (equipped) EmeraldStart else if (unlocked) Color(0xFF1E3A5F) else Color(0xAA0B1020)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (equipped) Icons.Filled.Check else if (unlocked) Icons.Filled.CheckCircleOutline else Icons.Filled.Lock,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun StatProgressRow(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, value: Int) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextPrimary, modifier = Modifier.width(68.dp))
    Box(
      modifier = Modifier
        .weight(1f)
        .height(8.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(Color(0xFF0A1124)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .fillMaxWidth((value / 100f).coerceIn(0.05f, 1f))
          .background(Brush.horizontalGradient(listOf(EmeraldEnd, EmeraldStart))),
      )
    }
    Text("$value", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = TextPrimary, modifier = Modifier.width(24.dp))
  }
}
