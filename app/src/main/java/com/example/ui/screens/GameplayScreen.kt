package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppRoute
import com.example.data.model.DeliveryStage
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameplayScreen(
  state: GameUiState,
  onControl: (String, Boolean) -> Unit,
  onHorn: () -> Unit,
  onToggleHeadlight: () -> Unit,
  onCycleCamera: () -> Unit,
  onInteract: () -> Unit,
  onPauseChanged: (Boolean) -> Unit,
  onUseFuelPack: () -> Unit,
  onUseRepairKit: () -> Unit,
  onNavigate: (AppRoute) -> Unit,
  onExitToLobby: () -> Unit,
) {
  var minimapZoom by remember { mutableFloatStateOf(1.0f) }
  val t = state.telemetry
  val activeJob = state.activeJob
  val isLowFuel = t.fuel <= 20
  val isDamaged = t.health <= 35

  Box(
    modifier = Modifier
      .fillMaxSize()
      .safeDrawingPadding()
      .padding(horizontal = 10.dp, vertical = 6.dp)
      .onKeyEvent { ev ->
        val down = ev.type == KeyEventType.KeyDown
        val up = ev.type == KeyEventType.KeyUp
        if (!down && !up) return@onKeyEvent false
        when (ev.key) {
          Key.W, Key.DirectionUp -> { onControl("throttle", down); true }
          Key.S, Key.DirectionDown -> { onControl("brake", down); true }
          Key.A, Key.DirectionLeft -> { onControl("left", down); true }
          Key.D, Key.DirectionRight -> { onControl("right", down); true }
          Key.Spacebar -> { onControl("handbrake", down); true }
          Key.C -> { if (down) onCycleCamera(); true }
          Key.E -> { if (down) onInteract(); true }
          Key.H -> { if (down) onHorn(); true }
          else -> false
        }
      },
  ) {
    // TOP-LEFT: Compact Profile + Active Mission Card + Time Left Timer (matching Image 2)
    Column(
      modifier = Modifier.align(Alignment.TopStart),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      GlassPanel(cornerRadius = 12) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_avatar_sayed),
            contentDescription = "Rider",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).clip(CircleShape).border(1.5.dp, GoldStart, CircleShape),
          )
          Column {
            Text(state.profile.name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Lv. ${state.profile.level}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GoldStart)
              Box(modifier = Modifier.width(64.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF0A1124))) {
                Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(((state.profile.xp % 500) / 500f).coerceIn(0.1f, 1f)).background(GoldStart))
              }
            }
          }
        }
      }

      if (activeJob != null) {
        GlassPanel(modifier = Modifier.width(206.dp), borderColor = EmeraldStart.copy(alpha = 0.7f)) {
          Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Assignment, contentDescription = null, tint = EmeraldStart, modifier = Modifier.size(16.dp))
              Text("Active Mission", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
            Text(activeJob.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = GoldStart)
            Text("From: ${activeJob.pickupName}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextSecondary, maxLines = 1)
            Text("To: ${activeJob.dropName}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextPrimary, maxLines = 1)
            Text(
              "Reward: ৳${activeJob.baseRewardCash} + XP ${activeJob.rewardXp}",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = EmeraldStart,
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          GlassPanel(borderColor = if (state.remainingSeconds <= 30) CrimsonRed else EmeraldStart) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Filled.Timer, contentDescription = null, tint = if (state.remainingSeconds <= 30) CrimsonRed else EmeraldStart, modifier = Modifier.size(18.dp))
              Column {
                Text("Time Left", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 9.sp), color = TextSecondary)
                val mm = state.remainingSeconds / 60
                val ss = state.remainingSeconds % 60
                Text(
                  text = String.format("%02d:%02d", mm, ss),
                  style = MaterialTheme.typography.titleMedium,
                  color = if (state.remainingSeconds <= 30) CrimsonRed else EmeraldStart,
                )
              }
            }
          }

          if (t.targetDist >= 0) {
            GlassPanel(borderColor = CyanGlow) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(if (state.deliveryStage == DeliveryStage.TO_PICKUP) "Pickup" else "Destination", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 9.sp), color = TextSecondary)
                Text("${t.targetDist} m", style = MaterialTheme.typography.titleMedium, color = CyanGlow)
              }
            }
          }
        }
      } else {
        GlassPanel(borderColor = CyanGlow.copy(alpha = 0.6f)) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text("Free Roam (${state.selectedArea})", style = MaterialTheme.typography.labelLarge, color = CyanGlow)
            TextButton(onClick = { onNavigate(AppRoute.Jobs) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
              Text("Accept Job", color = GoldStart)
            }
          }
        }
      }
    }

    // TOP-CENTER: Delivery Mission – Active Status Pill (matching Image 2)
    GlassPanel(
      modifier = Modifier.align(Alignment.TopCenter),
      borderColor = CyanGlow,
      cornerRadius = 18,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(16.dp))
        Text(
          text = if (activeJob != null) "Delivery Mission – Active" else "Open World – ${state.selectedArea}",
          style = MaterialTheme.typography.labelLarge,
          color = TextPrimary,
        )
      }
    }

    // TOP-RIGHT: Wallet + Pause + Minimap + Package Status (matching Image 2)
    Column(
      modifier = Modifier.align(Alignment.TopEnd),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CurrencyPill(formatNum(state.profile.cashBalance), isGem = false, onAddClick = { onPauseChanged(true) }, testTag = "hud_cash")
        CurrencyPill(formatNum(state.profile.gemBalance), isGem = true, onAddClick = { onPauseChanged(true) }, testTag = "hud_gems")
        IconButton(
          onClick = { onPauseChanged(true) },
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC111C38))
            .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
            .testTag("hud_pause_button"),
        ) {
          Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = Color.White)
        }
      }

      // Live Minimap with Zoom + / -
      Box(
        modifier = Modifier
          .size(116.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xE60B1326))
          .border(1.5.dp, PanelBorder, RoundedCornerShape(12.dp)),
      ) {
        MinimapCanvas(
          playerX = t.x,
          playerZ = t.z,
          heading = t.heading,
          targetX = t.targetX,
          targetZ = t.targetZ,
          hasTarget = activeJob != null && t.targetDist >= 0,
          isPickup = state.deliveryStage == DeliveryStage.TO_PICKUP,
          zoom = minimapZoom,
          modifier = Modifier.fillMaxSize(),
        )
        Text("N", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp))
        Column(modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(Color(0xCC1E293B))
              .clickable { minimapZoom = (minimapZoom + 0.35f).coerceAtMost(2.2f) },
            contentAlignment = Alignment.Center,
          ) { Text("+", color = Color.White, fontSize = 12.sp) }
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(Color(0xCC1E293B))
              .clickable { minimapZoom = (minimapZoom - 0.35f).coerceAtLeast(0.65f) },
            contentAlignment = Alignment.Center,
          ) { Text("-", color = Color.White, fontSize = 12.sp) }
        }
      }

      // Package Status Checklist (matching Image 2)
      if (activeJob != null) {
        GlassPanel(modifier = Modifier.width(126.dp)) {
          Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Package Status", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GoldStart)
            StatusStepRow("Picked Up", state.deliveryStage == DeliveryStage.TO_DROPOFF)
            StatusStepRow("On the Way", state.deliveryStage == DeliveryStage.TO_DROPOFF, highlightYellow = true)
            StatusStepRow("Delivered", false)
          }
        }
      }
    }

    // LEFT EDGE UTILITY BUTTONS: Horn, Headlight, Camera, Low-Fuel/Repair shortcuts (matching Image 2)
    Column(
      modifier = Modifier.align(Alignment.CenterStart).padding(top = 48.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      HudCircleIcon(Icons.Filled.Campaign, "Horn", onHorn, "hud_horn")
      HudCircleIcon(Icons.Filled.Highlight, "Headlight", onToggleHeadlight, "hud_headlight")
      HudCircleIcon(Icons.Filled.PhotoCamera, "Camera", onCycleCamera, "hud_camera")
      if (isLowFuel && state.profile.fuelPacks > 0) {
        HudCircleIcon(Icons.Filled.LocalGasStation, "Use Fuel Pack", onUseFuelPack, "hud_quick_fuel", borderColor = GoldStart)
      }
      if (isDamaged && state.profile.repairKits > 0) {
        HudCircleIcon(Icons.Filled.Build, "Use Repair Kit", onUseRepairKit, "hud_quick_repair", borderColor = CyanGlow)
      }
    }

    // BOTTOM-LEFT: Left & Right Touch Steering Buttons (matching Image 2)
    Row(
      modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      HoldTouchButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = "Turn Left",
        sizeDp = 76,
        onHoldChanged = { onControl("left", it) },
        testTag = "hud_steer_left",
      )
      HoldTouchButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "Turn Right",
        sizeDp = 76,
        onHoldChanged = { onControl("right", it) },
        testTag = "hud_steer_right",
      )
    }

    // BOTTOM-CENTER: Arc Speedometer + Fuel + Health Condition Bar (matching Image 2)
    GlassPanel(
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
      borderColor = CyanGlow.copy(alpha = 0.65f),
      cornerRadius = 18,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Fuel Bar
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            Icons.Filled.LocalGasStation,
            contentDescription = "Fuel",
            tint = if (isLowFuel) CrimsonRed else EmeraldStart,
            modifier = Modifier.size(18.dp),
          )
          Text("${t.fuel}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = if (isLowFuel) CrimsonRed else EmeraldStart)
        }

        // Arc Speedometer
        Box(modifier = Modifier.size(92.dp, 62.dp), contentAlignment = Alignment.BottomCenter) {
          SpeedometerArc(kmh = t.kmh, modifier = Modifier.fillMaxSize())
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${t.kmh}", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp), color = Color.White)
            Text("km/h", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp), color = TextSecondary)
          }
        }

        // Bike Health / Condition
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            Icons.Filled.TwoWheeler,
            contentDescription = "Bike Condition",
            tint = if (isDamaged) CrimsonRed else CyanGlow,
            modifier = Modifier.size(18.dp),
          )
          Text("${t.health}%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = if (isDamaged) CrimsonRed else TextPrimary)
        }
      }
    }

    // BOTTOM-RIGHT: Interact / Handbrake + Brake Pedal + Accelerate Pedal (matching Image 2)
    Column(
      modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (t.nearAction != "NONE") {
          EmeraldButton(
            text = when (t.nearAction) {
              "PICKUP" -> "Pick Up Package"
              "DELIVER" -> "Deliver Package"
              "REFUEL" -> "Refuel (৳40)"
              "REPAIR" -> "Repair (৳60)"
              else -> "Interact"
            },
            icon = Icons.Filled.TouchApp,
            onClick = onInteract,
            testTag = "hud_interact_button",
          )
        }
        HoldTouchButton(
          icon = Icons.Filled.PanTool,
          contentDescription = "Handbrake",
          sizeDp = 50,
          onHoldChanged = { onControl("handbrake", it) },
          testTag = "hud_handbrake",
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
        // Brake / Reverse Pedal
        HoldPedalButton(
          label = "BRAKE",
          widthDp = 64,
          heightDp = 74,
          accent = CrimsonRed,
          onHoldChanged = { onControl("brake", it) },
          testTag = "hud_brake_pedal",
        )
        // Throttle / Accelerate Pedal
        HoldPedalButton(
          label = "GAS",
          widthDp = 72,
          heightDp = 102,
          accent = EmeraldStart,
          onHoldChanged = { onControl("throttle", it) },
          testTag = "hud_gas_pedal",
        )
      }
    }

    // PAUSE DIALOG
    if (state.isPaused) {
      AlertDialog(
        onDismissRequest = { onPauseChanged(false) },
        containerColor = NavyCard,
        title = { Text("Game Paused", style = MaterialTheme.typography.headlineSmall, color = GoldStart) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Fuel: ${t.fuel}%  •  Condition: ${t.health}%", color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = onUseFuelPack, enabled = state.profile.fuelPacks > 0) {
                Text("Fuel Pack (${state.profile.fuelPacks})", color = EmeraldStart)
              }
              OutlinedButton(onClick = onUseRepairKit, enabled = state.profile.repairKits > 0) {
                Text("Repair Kit (${state.profile.repairKits})", color = CyanGlow)
              }
            }
          }
        },
        confirmButton = {
          GoldCtaButton(text = "Resume", onClick = { onPauseChanged(false) }, testTag = "pause_resume_button")
        },
        dismissButton = {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { onNavigate(AppRoute.Settings) }) { Text("Settings", color = TextPrimary) }
            TextButton(onClick = onExitToLobby) { Text("Exit to Lobby", color = CrimsonRed) }
          }
        },
      )
    }
  }
}

@Composable
private fun StatusStepRow(label: String, active: Boolean, highlightYellow: Boolean = false) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(if (active) (if (highlightYellow) GoldStart else EmeraldStart) else Color(0xFF475569)),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
      color = if (active) TextPrimary else TextSecondary,
    )
  }
}

@Composable
private fun HudCircleIcon(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  desc: String,
  onClick: () -> Unit,
  testTag: String,
  borderColor: Color = PanelBorder,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(44.dp)
      .clip(CircleShape)
      .background(Color(0xCC0D152B))
      .border(1.4.dp, borderColor, CircleShape)
      .testTag(testTag),
  ) {
    Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(21.dp))
  }
}

@Composable
private fun HoldTouchButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  sizeDp: Int,
  onHoldChanged: (Boolean) -> Unit,
  testTag: String,
) {
  var pressed by remember { mutableStateOf(false) }
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .clip(CircleShape)
      .background(if (pressed) GoldStart.copy(alpha = 0.45f) else Color(0xBA0D152B))
      .border(2.dp, if (pressed) GoldStart else Color(0xFFCBD5E1), CircleShape)
      .pointerInput(Unit) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          pressed = true
          onHoldChanged(true)
          waitForUpOrCancellation()
          pressed = false
          onHoldChanged(false)
        }
      }
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size((sizeDp * 0.52f).dp))
  }
}

@Composable
private fun HoldPedalButton(
  label: String,
  widthDp: Int,
  heightDp: Int,
  accent: Color,
  onHoldChanged: (Boolean) -> Unit,
  testTag: String,
) {
  var pressed by remember { mutableStateOf(false) }
  Box(
    modifier = Modifier
      .width(widthDp.dp)
      .height(heightDp.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(if (pressed) accent.copy(alpha = 0.72f) else Color(0xCC1E293B))
      .border(2.dp, if (pressed) accent else Color(0xFF94A3B8), RoundedCornerShape(14.dp))
      .pointerInput(Unit) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          pressed = true
          onHoldChanged(true)
          waitForUpOrCancellation()
          pressed = false
          onHoldChanged(false)
        }
      }
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
      repeat(4) {
        Box(modifier = Modifier.width((widthDp - 24).dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xAAFFFFFF)))
      }
      Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White)
    }
  }
}

@Composable
private fun SpeedometerArc(kmh: Int, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val stroke = Stroke(width = 10f, cap = StrokeCap.Round)
    val arcSize = Size(size.width - 14f, size.width - 14f)
    val topLeft = Offset(7f, 6f)
    drawArc(Color(0xFF1E293B), startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
    val ratio = (kmh / 140f).coerceIn(0f, 1f)
    drawArc(
      brush = Brush.horizontalGradient(listOf(CyanGlow, EmeraldStart, GoldStart, CrimsonRed)),
      startAngle = 180f,
      sweepAngle = 180f * ratio,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = stroke,
    )
  }
}

@Composable
private fun MinimapCanvas(
  playerX: Float,
  playerZ: Float,
  heading: Float,
  targetX: Float,
  targetZ: Float,
  hasTarget: Boolean,
  isPickup: Boolean,
  zoom: Float,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val scale = 0.22f * zoom

    // Draw simplified Dhaka/Bangladesh road axes relative to player
    val roadPositions = listOf(-220f, 0f, 220f)
    roadPositions.forEach { rx ->
      val sx = cx + (rx - playerX) * scale
      drawLine(Color(0xFF334155), Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 5f * zoom)
    }
    listOf(-360f, -260f, 0f, 220f, 300f).forEach { rz ->
      val sy = cy + (rz - playerZ) * scale
      drawLine(Color(0xFF334155), Offset(0f, sy), Offset(size.width, sy), strokeWidth = 5f * zoom)
    }

    if (hasTarget) {
      val tx = (cx + (targetX - playerX) * scale).coerceIn(10f, size.width - 10f)
      val ty = (cy + (targetZ - playerZ) * scale).coerceIn(10f, size.height - 10f)
      drawLine(EmeraldStart, Offset(cx, cy), Offset(tx, ty), strokeWidth = 4f)
      drawCircle(if (isPickup) EmeraldStart else CrimsonRed, radius = 7f, center = Offset(tx, ty))
    }

    // Player Heading Triangle
    val deg = -Math.toDegrees(heading.toDouble()).toFloat() + 180f
    rotate(deg, pivot = Offset(cx, cy)) {
      val p = Path().apply {
        moveTo(cx, cy - 9f)
        lineTo(cx - 6f, cy + 7f)
        lineTo(cx + 6f, cy + 7f)
        close()
      }
      drawPath(p, color = CyanGlow)
    }
  }
}
