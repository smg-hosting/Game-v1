package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MissionResultSummary
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun MissionCompleteScreen(
  result: MissionResultSummary?,
  onContinueNextJob: () -> Unit,
  onReturnLobby: () -> Unit,
) {
  val r = result ?: MissionResultSummary(
    jobTitle = "Delivery Run",
    success = true,
    elapsedSeconds = 90,
    distanceKm = 1.2f,
    baseReward = 180,
    bonusReward = 40,
    totalCashEarned = 220,
    xpEarned = 60,
    eventPointsEarned = 120,
    deliveryRating = 4.6f,
    stars = 3,
    packageConditionPercent = 96,
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(NavyBackdrop, Color(0xFF0B142C))))
      .safeDrawingPadding()
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    GlassPanel(
      modifier = Modifier.fillMaxWidth(0.78f),
      borderColor = if (r.success) GoldStart else CrimsonRed,
      cornerRadius = 18,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (r.success) "DELIVERY SUCCESSFUL!" else "DELIVERY FAILED",
          style = MaterialTheme.typography.displaySmall,
          color = if (r.success) GoldStart else CrimsonRed,
        )
        Text(
          text = if (r.success) r.jobTitle else "${r.jobTitle} — ${r.failureReason ?: "Failed"}",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )

        // Star Rating
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          repeat(3) { idx ->
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = if (idx < r.stars) GoldStart else Color(0xFF334155),
              modifier = Modifier.size(38.dp),
            )
          }
        }

        // Breakdown Grid
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          ResultMetricTile("Delivery Time", "${r.elapsedSeconds / 60}m ${r.elapsedSeconds % 60}s", Modifier.weight(1f))
          ResultMetricTile("Distance", String.format(Locale.US, "%.2f km", r.distanceKm), Modifier.weight(1f))
          ResultMetricTile("Rating", String.format(Locale.US, "%.1f / 5.0", r.deliveryRating), Modifier.weight(1f))
          ResultMetricTile("Condition", "${r.packageConditionPercent}%", Modifier.weight(1f))
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A1226))
            .border(1.dp, PanelBorder, RoundedCornerShape(12.dp))
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Base Reward", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(formatTk(r.baseReward), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Speed & Condition Bonus", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("+${formatTk(r.bonusReward)}", style = MaterialTheme.typography.titleMedium, color = EmeraldStart)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total Earned", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(formatTk(r.totalCashEarned), style = MaterialTheme.typography.headlineSmall, color = GoldStart)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("XP & Event Pts", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("+${r.xpEarned} XP • +${r.eventPointsEarned} Pts", style = MaterialTheme.typography.titleMedium, color = CyanGlow)
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          OutlinedButton(
            onClick = onReturnLobby,
            modifier = Modifier.height(48.dp).testTag("result_return_lobby"),
            border = androidx.compose.foundation.BorderStroke(1.dp, PanelBorder),
          ) {
            Text("Return to Lobby", color = TextPrimary)
          }
          GoldCtaButton(
            text = "Next Job",
            icon = Icons.Filled.PlayArrow,
            onClick = onContinueNextJob,
            testTag = "result_next_job",
          )
        }
      }
    }
  }
}

@Composable
private fun ResultMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(NavyCard)
      .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
      .padding(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
  }
}
