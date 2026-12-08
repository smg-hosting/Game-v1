package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpinSlice
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LuckySpinScreen(
  state: GameUiState,
  currentEpochDay: Long,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onPerformSpin: (Boolean, (Result<SpinSlice>) -> Unit) -> Unit,
) {
  var activeTab by remember { mutableStateOf("WHEEL") } // WHEEL | HISTORY
  var isSpinning by remember { mutableStateOf(false) }
  var wonSlice by remember { mutableStateOf<SpinSlice?>(null) }
  val rotation = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()
  val textMeasurer = rememberTextMeasurer()

  val freeSpinsLeft = if (state.profile.lastFreeSpinEpochDay != currentEpochDay) 1 else 0
  var nextSpinCountdown by remember { mutableStateOf("23:59:59") }

  LaunchedEffect(Unit) {
    while (true) {
      val cal = Calendar.getInstance()
      val secNow = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
      val rem = (86400 - secNow).coerceAtLeast(0)
      nextSpinCountdown = String.format("%02d:%02d:%02d", rem / 3600, (rem % 3600) / 60, rem % 60)
      delay(1000L)
    }
  }

  fun launchSpin(useGems: Boolean) {
    if (isSpinning) return
    onPerformSpin(useGems) { result ->
      result.onSuccess { slice ->
        isSpinning = true
        val sliceAngle = 360f / GameCatalogs.spinSlices.size
        // Top pointer is at 270 degrees in Canvas arc coordinates; align target slice center to 270 deg
        val targetAngle = 270f - (slice.index * sliceAngle + sliceAngle / 2f)
        val currentMod = rotation.value % 360f
        val delta = ((targetAngle - currentMod) + 360f) % 360f + 360f * 5f
        scope.launch {
          rotation.animateTo(
            targetValue = rotation.value + delta,
            animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
          )
          isSpinning = false
          wonSlice = slice
        }
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Spin",
      icon = Icons.Filled.Casino,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Left Tabs (matching Image 9)
      Column(modifier = Modifier.width(146.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LeftCategoryPill("Lucky Spin", Icons.Filled.Casino, activeTab == "WHEEL", onClick = { activeTab = "WHEEL" }, testTag = "spin_tab_wheel")
        LeftCategoryPill("Extra Spin", Icons.Filled.Diamond, false, onClick = { launchSpin(true) }, testTag = "spin_tab_extra")
        LeftCategoryPill("Daily Spin", Icons.Filled.DateRange, false, onClick = { activeTab = "WHEEL" }, testTag = "spin_tab_daily")
        LeftCategoryPill("Spin History", Icons.Filled.History, activeTab == "HISTORY", onClick = { activeTab = "HISTORY" }, testTag = "spin_tab_history")
      }

      if (activeTab == "HISTORY") {
        GlassPanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
          val logs = state.rewardHistory.filter { it.source == "LUCKY_SPIN" }
          if (logs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text("No spins recorded yet. Spin the wheel!", color = TextSecondary)
            }
          } else {
            LazyColumn(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              items(logs) { item ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavyCard)
                    .padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(item.title, style = MaterialTheme.typography.titleMedium, color = GoldStart)
                  Text(item.details, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
              }
            }
          }
        }
      } else {
        // Left-Center Rider Portrait + Wheel + Right Spin Controls (matching Image 9)
        RiderSidePortrait(modifier = Modifier.width(142.dp).fillMaxHeight())

        // Center Animated 8-Slice Prize Wheel
        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.Center,
        ) {
          SpinWheelCanvas(
            rotationDeg = rotation.value,
            textMeasurer = textMeasurer,
            modifier = Modifier.size(270.dp),
          )
        }

        // Right Controls Panel
        GlassPanel(
          modifier = Modifier.width(236.dp).fillMaxHeight(),
          borderColor = GoldStart.copy(alpha = 0.6f),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = GoldStart, modifier = Modifier.size(28.dp))
              Text("Lucky Spin", style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp), color = GoldStart)
              Text("Spin and win exciting rewards!", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextSecondary)
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(NavyCard)
                .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
                .padding(8.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("Free Spin:  $freeSpinsLeft / 1", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              GoldCtaButton(
                text = if (isSpinning) "Spinning..." else "Spin Now",
                icon = Icons.Filled.PlayArrow,
                enabled = !isSpinning && freeSpinsLeft > 0,
                onClick = { launchSpin(useGems = false) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "spin_now_button",
              )

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Brush.horizontalGradient(listOf(PurplePromoStart, GemViolet)))
                  .border(1.dp, Color(0xFFE9D5FF), RoundedCornerShape(14.dp))
                  .let { m ->
                    if (!isSpinning) m.then(Modifier) else m
                  },
              ) {
                Button(
                  onClick = { launchSpin(useGems = true) },
                  enabled = !isSpinning,
                  colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                  modifier = Modifier.fillMaxSize().testTag("extra_spin_gems_button"),
                  contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                  Icon(Icons.Filled.Diamond, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Extra Spin (20 Gems)", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = Color.White)
                }
              }
            }

            Text(
              text = "Next Free Spin in: $nextSpinCountdown",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = GoldStart,
            )
          }
        }
      }
    }
  }

  wonSlice?.let { slice ->
    AlertDialog(
      onDismissRequest = { wonSlice = null },
      containerColor = NavyCard,
      title = { Text("Reward Won!", style = MaterialTheme.typography.headlineSmall, color = GoldStart) },
      text = {
        Text(
          text = "Congratulations! ${slice.label} has been added directly to your account.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextPrimary,
        )
      },
      confirmButton = {
        GoldCtaButton(text = "Collect", onClick = { wonSlice = null }, testTag = "spin_collect_popup")
      },
    )
  }
}

@Composable
private fun SpinWheelCanvas(
  rotationDeg: Float,
  textMeasurer: TextMeasurer,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val radius = size.minDimension / 2f - 10f
    val center = Offset(size.width / 2f, size.height / 2f)
    val slices = GameCatalogs.spinSlices
    val sweep = 360f / slices.size

    // Outer Golden Rim
    drawCircle(
      brush = Brush.radialGradient(listOf(GoldStart, GoldEnd)),
      radius = radius + 8f,
      center = center,
    )

    rotate(degrees = rotationDeg, pivot = center) {
      slices.forEachIndexed { idx, slice ->
        val startAngle = idx * sweep
        drawArc(
          color = Color(slice.colorHex),
          startAngle = startAngle,
          sweepAngle = sweep,
          useCenter = true,
          topLeft = Offset(center.x - radius, center.y - radius),
          size = Size(radius * 2f, radius * 2f),
        )
        drawArc(
          color = Color(0xFFFDE68A),
          startAngle = startAngle,
          sweepAngle = sweep,
          useCenter = true,
          topLeft = Offset(center.x - radius, center.y - radius),
          size = Size(radius * 2f, radius * 2f),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f),
        )

        val midAngle = startAngle + sweep / 2f
        val rad = Math.toRadians(midAngle.toDouble())
        val tx = center.x + (radius * 0.62f) * kotlin.math.cos(rad).toFloat()
        val ty = center.y + (radius * 0.62f) * kotlin.math.sin(rad).toFloat()
        val layout = textMeasurer.measure(
          text = slice.label,
          style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
        drawText(
          textLayoutResult = layout,
          topLeft = Offset(tx - layout.size.width / 2f, ty - layout.size.height / 2f),
        )
      }
    }

    // Center Hub
    drawCircle(color = GoldEnd, radius = 26f, center = center)
    drawCircle(color = GoldStart, radius = 20f, center = center)

    // Top Red Pointer Triangle
    val pointer = Path().apply {
      moveTo(center.x, center.y - radius + 16f)
      lineTo(center.x - 14f, center.y - radius - 12f)
      lineTo(center.x + 14f, center.y - radius - 12f)
      close()
    }
    drawPath(pointer, color = CrimsonRed)
  }
}
