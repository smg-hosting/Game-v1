package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.data.model.CustomOption
import com.example.data.model.CustomizeCategory
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun CustomizeScreen(
  state: GameUiState,
  initialCategory: CustomizeCategory,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onSelectVehicle: (String) -> Unit,
  onPreviewCustom: (CustomOption) -> Unit,
  onPurchaseOrApplyCustom: (String) -> Unit,
  onResetCustom: () -> Unit,
  onUpgradeStat: (String, String) -> Unit,
) {
  var activeCategory by remember { mutableStateOf(initialCategory) }
  val options = GameCatalogs.customOptions.filter { it.category == activeCategory }

  val equippedId = state.previewCustomOverride[activeCategory] ?: when (activeCategory) {
    CustomizeCategory.PAINT -> state.profile.equippedPaintId
    CustomizeCategory.BIKE -> state.profile.equippedWheelId
    CustomizeCategory.OUTFIT -> state.profile.equippedOutfitId
    CustomizeCategory.HELMET -> state.profile.equippedHelmetId
    CustomizeCategory.BOX -> state.profile.equippedBoxId
    CustomizeCategory.ACCESSORIES -> state.profile.equippedAccessoryId
  }
  val selectedOption = options.find { it.id == equippedId } ?: options.firstOrNull()
  val activeVehicle = state.vehicles.find { it.vehicleId == state.inspectedVehicleId }
    ?: state.vehicles.find { it.vehicleId == state.profile.selectedVehicleId }

  Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Customize",
      icon = Icons.Filled.Build,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
      modifier = Modifier.align(Alignment.TopCenter),
    )

    // Left 6 Categories (matching Image 4)
    Column(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(start = 12.dp, bottom = 52.dp)
        .width(158.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      CustomizeCategory.entries.forEach { cat ->
        LeftCategoryPill(
          label = cat.label,
          icon = when (cat) {
            CustomizeCategory.BIKE -> Icons.Filled.TwoWheeler
            CustomizeCategory.OUTFIT -> Icons.Filled.Checkroom
            CustomizeCategory.BOX -> Icons.Filled.Inventory2
            CustomizeCategory.HELMET -> Icons.Filled.SportsMotorsports
            CustomizeCategory.PAINT -> Icons.Filled.FormatPaint
            CustomizeCategory.ACCESSORIES -> Icons.Filled.Settings
          },
          selected = activeCategory == cat,
          onClick = { activeCategory = cat },
          testTag = "custom_tab_${cat.name}",
        )
      }
    }

    // Hint for 360 rotation over the center 3D turntable
    Text(
      text = "Drag 3D preview to rotate 360°",
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      color = TextSecondary,
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
    )

    // Right Column: Top Skin/Option Grid + Middle Bike Upgrade Panel (matching Image 4)
    Column(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 12.dp, top = 46.dp, bottom = 60.dp)
        .width(268.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Top Card: Options Grid
      GlassPanel(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = GoldStart, modifier = Modifier.size(16.dp))
            Text(activeCategory.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          }
          LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(options) { opt ->
              val isSelected = selectedOption?.id == opt.id
              val isUnlocked = state.unlockedCustoms.contains(opt.id)
              val swatch = Color(android.graphics.Color.parseColor(opt.colorHex))

              Box(
                modifier = Modifier
                  .height(58.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(NavyCard)
                  .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) GoldStart else PanelBorder,
                    shape = RoundedCornerShape(8.dp),
                  )
                  .clickable { onPreviewCustom(opt) }
                  .testTag("custom_opt_${opt.id}")
                  .padding(5.dp),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(5.dp))
                    .background(swatch),
                )
                Text(
                  text = opt.name.split(" ").first(),
                  style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                  color = TextPrimary,
                  maxLines = 1,
                  modifier = Modifier.align(Alignment.BottomStart),
                )
                if (isSelected) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .size(16.dp)
                      .clip(CircleShape)
                      .background(EmeraldStart),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                  }
                } else if (!isUnlocked) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .clip(RoundedCornerShape(4.dp))
                      .background(Color(0xCC000000))
                      .padding(horizontal = 3.dp, vertical = 1.dp),
                  ) {
                    Text(
                      text = if (opt.priceGems > 0) "${opt.priceGems}💎" else "৳${opt.priceCoins}",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                      color = GoldStart,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Middle Card: Bike Upgrade (Speed, Acceleration, Handling, Brake)
      GlassPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = GoldStart, modifier = Modifier.size(16.dp))
            Text("Bike Upgrade", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          }
          val vId = activeVehicle?.vehicleId ?: state.profile.selectedVehicleId
          UpgradeStatBar("Speed", activeVehicle?.speedLevel ?: 1, vId, "SPEED", onUpgradeStat)
          UpgradeStatBar("Acceleration", activeVehicle?.accelLevel ?: 1, vId, "ACCEL", onUpgradeStat)
          UpgradeStatBar("Handling", activeVehicle?.handlingLevel ?: 1, vId, "HANDLING", onUpgradeStat)
          UpgradeStatBar("Brake", activeVehicle?.brakeLevel ?: 1, vId, "BRAKE", onUpgradeStat)
        }
      }
    }

    // Bottom Strip: Vehicle Carousel + Reset + Apply Gold CTA (matching Image 4)
    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LazyRow(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(GameCatalogs.vehicles) { spec ->
          val own = state.vehicles.find { it.vehicleId == spec.id }
          val unlocked = own?.unlocked == true || (own?.trialExpiresAt ?: 0L) > System.currentTimeMillis()
          val active = (activeVehicle?.vehicleId ?: state.profile.selectedVehicleId) == spec.id
          Box(
            modifier = Modifier
              .width(96.dp)
              .height(50.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (active) Color(0xEE1F2B4D) else NavyPanel)
              .border(if (active) 1.6.dp else 1.dp, if (active) GoldStart else PanelBorder, RoundedCornerShape(8.dp))
              .clickable(enabled = unlocked) { onSelectVehicle(spec.id) }
              .padding(6.dp),
          ) {
            Text(spec.name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = if (unlocked) TextPrimary else TextSecondary, maxLines = 1, modifier = Modifier.align(Alignment.BottomStart))
            if (!unlocked) {
              Icon(Icons.Filled.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp).align(Alignment.TopEnd))
            }
          }
        }
      }

      OutlinedButton(
        onClick = onResetCustom,
        modifier = Modifier.height(48.dp).testTag("custom_reset_button"),
        border = androidx.compose.foundation.BorderStroke(1.dp, PanelBorder),
      ) {
        Text("Reset", color = TextPrimary)
      }

      if (selectedOption != null) {
        val isUnlocked = state.unlockedCustoms.contains(selectedOption.id)
        val ctaLabel = if (isUnlocked) "Apply" else if (selectedOption.priceGems > 0) "Buy ${selectedOption.priceGems}💎" else "Buy ৳${selectedOption.priceCoins}"
        GoldCtaButton(
          text = ctaLabel,
          icon = Icons.Filled.Check,
          onClick = { onPurchaseOrApplyCustom(selectedOption.id) },
          modifier = Modifier.width(152.dp),
          testTag = "custom_apply_button",
        )
      }
    }
  }
}

@Composable
private fun UpgradeStatBar(
  label: String,
  level: Int,
  vehicleId: String,
  statKey: String,
  onUpgrade: (String, String) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextPrimary, modifier = Modifier.width(72.dp))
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
          .fillMaxWidth((level / 10f).coerceIn(0.1f, 1f))
          .background(Brush.horizontalGradient(listOf(EmeraldEnd, EmeraldStart))),
      )
    }
    Text("Lv. $level", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = TextPrimary, modifier = Modifier.width(38.dp))
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(if (level < 10) EmeraldStart else Color(0xFF475569))
        .clickable(enabled = level < 10) { onUpgrade(vehicleId, statKey) }
        .testTag("upgrade_${statKey.lowercase()}"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Filled.Add, contentDescription = "Upgrade $label", tint = Color.White, modifier = Modifier.size(15.dp))
    }
  }
}
