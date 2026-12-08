package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MissionCategory
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun MissionsScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onGoToJobs: () -> Unit,
  onClaimMission: (String) -> Unit,
) {
  var selectedTab by remember { mutableStateOf(MissionCategory.DAILY) }
  var resetText by remember { mutableStateOf("23:59:59") }

  LaunchedEffect(Unit) {
    while (true) {
      val cal = Calendar.getInstance()
      val secNow = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
      val rem = (86400 - secNow).coerceAtLeast(0)
      resetText = String.format("%02d:%02d:%02d", rem / 3600, (rem % 3600) / 60, rem % 60)
      delay(1000L)
    }
  }

  val missions = GameCatalogs.missions.filter { it.category == selectedTab }
  val dailyMissions = GameCatalogs.missions.filter { it.category == MissionCategory.DAILY }
  val completedDaily = dailyMissions.count { def ->
    (state.missionProgress[def.id]?.progress ?: 0) >= def.target
  }

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Mission",
      icon = Icons.Filled.TrackChanges,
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
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Left Character Portrait (matching Image 5)
      RiderSidePortrait(modifier = Modifier.width(188.dp).fillMaxHeight())

      // Right Mission Tabs + Tasks List + Daily Bonus Bar
      Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 4 Top Category Tabs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MissionCategory.entries.forEach { cat ->
            val selected = selectedTab == cat
            Box(
              modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (selected) Brush.verticalGradient(listOf(GoldStart, GoldEnd))
                  else Brush.verticalGradient(listOf(NavyCardElevated, NavyCard))
                )
                .border(1.dp, if (selected) Color(0xFFFFF3B0) else PanelBorder, RoundedCornerShape(10.dp))
                .clickable { selectedTab = cat }
                .testTag("mission_tab_${cat.name}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = cat.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = if (selected) GoldTextDark else TextPrimary,
                maxLines = 1,
              )
            }
          }
        }

        // Main Missions Glass Card
        GlassPanel(modifier = Modifier.weight(1f).fillMaxWidth()) {
          Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(selectedTab.label, style = MaterialTheme.typography.titleMedium, color = GoldStart)
                Text("Complete tasks through real deliveries and driving!", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextSecondary)
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(Color(0xFF0A1124))
                  .border(1.dp, PanelBorder, RoundedCornerShape(8.dp))
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text("Resets in: $resetText", style = MaterialTheme.typography.labelSmall, color = GoldStart)
              }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
              items(missions) { def ->
                val progEntity = state.missionProgress[def.id]
                val cur = (progEntity?.progress ?: 0).coerceAtMost(def.target)
                val claimed = progEntity?.claimed == true
                val ready = cur >= def.target && !claimed

                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavyCard)
                    .border(1.dp, if (ready) GoldStart else PanelBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = when (def.metricKey) {
                      "DELIVERIES", "FOOD_DELIVERIES" -> Icons.Filled.Inventory2
                      "DISTANCE_KM" -> Icons.Filled.Map
                      "LOGIN" -> Icons.Filled.DateRange
                      else -> Icons.Filled.Star
                    },
                    contentDescription = null,
                    tint = GoldStart,
                    modifier = Modifier.size(28.dp),
                  )

                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(def.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            .fillMaxWidth((cur.toFloat() / def.target.toFloat()).coerceIn(0f, 1f))
                            .background(Brush.horizontalGradient(listOf(EmeraldEnd, EmeraldStart))),
                        )
                      }
                      Text("$cur / ${def.target}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                  }

                  Text("৳${def.rewardCash} • ${def.rewardGems}💎", style = MaterialTheme.typography.labelSmall, color = GoldStart)

                  when {
                    claimed -> {
                      Box(
                        modifier = Modifier
                          .width(92.dp)
                          .height(38.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .background(EmeraldEnd),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text("✓ Claimed", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = Color.White)
                      }
                    }
                    ready -> {
                      GoldCtaButton(
                        text = "Claim",
                        onClick = { onClaimMission(def.id) },
                        modifier = Modifier.width(92.dp),
                        testTag = "claim_mission_${def.id}",
                      )
                    }
                    else -> {
                      Box(
                        modifier = Modifier
                          .width(92.dp)
                          .height(38.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .background(Brush.verticalGradient(listOf(BlueActionStart, BlueActionEnd)))
                          .clickable(onClick = onGoToJobs)
                          .testTag("go_mission_${def.id}"),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text("Go", style = MaterialTheme.typography.labelLarge, color = Color.White)
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Bottom Daily Mission Progress Summary Bar (matching Image 5)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(PurplePromoEnd, Color(0xFF1E1B4B))))
            .border(1.dp, GemViolet, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("Daily Mission Progress ($completedDaily / ${dailyMissions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text("Complete all daily missions to unlock maximum career XP!", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp), color = TextSecondary)
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(GoldStart)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text("Bonus Chest: ৳1,000 + 50💎", style = MaterialTheme.typography.labelSmall, color = GoldTextDark)
            }
          }
        }
      }
    }
  }
}
