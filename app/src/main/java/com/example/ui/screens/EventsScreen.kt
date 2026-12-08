package com.example.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LeaderboardEntry
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun EventsScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onJoinEvent: (String) -> Unit,
) {
  var selectedTab by remember { mutableStateOf("ONGOING") } // ONGOING | UPCOMING | LEADERBOARD

  val leaderboard = remember(state.profile.name, state.profile.eventPoints, state.selectedArea) {
    (GameCatalogs.aiRivals + LeaderboardEntry(
      rank = 0,
      riderName = state.profile.name,
      area = state.selectedArea,
      points = state.profile.eventPoints,
      isPlayer = true,
    ))
      .sortedByDescending { it.points }
      .mapIndexed { idx, item -> item.copy(rank = idx + 1) }
  }

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Events & Ranking",
      icon = Icons.Filled.EmojiEvents,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
      extraRightContent = {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E1B4B))
            .border(1.dp, GoldStart, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text("Event Pts: ${state.profile.eventPoints}", style = MaterialTheme.typography.labelSmall, color = GoldStart)
        }
      },
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.width(172.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LeftCategoryPill("Ongoing Events", Icons.Filled.LocalFireDepartment, selectedTab == "ONGOING", onClick = { selectedTab = "ONGOING" }, testTag = "event_tab_ongoing")
        LeftCategoryPill("Upcoming Events", Icons.Filled.Schedule, selectedTab == "UPCOMING", onClick = { selectedTab = "UPCOMING" }, testTag = "event_tab_upcoming")
        LeftCategoryPill("Leaderboard", Icons.Filled.Leaderboard, selectedTab == "LEADERBOARD", onClick = { selectedTab = "LEADERBOARD" }, testTag = "event_tab_leaderboard")
      }

      GlassPanel(modifier = Modifier.weight(1f).fillMaxHeight()) {
        if (selectedTab == "LEADERBOARD") {
          Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bangladesh Courier League (Offline AI Ranking)", style = MaterialTheme.typography.titleMedium, color = GoldStart)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              items(leaderboard) { row ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (row.isPlayer) Color(0xFF172554) else NavyCard)
                    .border(1.2.dp, if (row.isPlayer) GoldStart else PanelBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("#${row.rank}", style = MaterialTheme.typography.headlineSmall, color = if (row.rank <= 3) GoldStart else TextSecondary)
                    Column {
                      Text(if (row.isPlayer) "${row.riderName} (You)" else row.riderName, style = MaterialTheme.typography.titleMedium, color = if (row.isPlayer) CyanGlow else TextPrimary)
                      Text("Zone: ${row.area}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextSecondary)
                    }
                  }
                  Text("${row.points} PTS", style = MaterialTheme.typography.titleMedium, color = GoldStart)
                }
              }
            }
          }
        } else {
          val filtered = GameCatalogs.events.filter { it.status == selectedTab }
          LazyColumn(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(filtered) { evt ->
              val prog = state.profile.eventPoints.coerceAtMost(evt.targetPoints)
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(NavyCard)
                  .border(1.dp, if (evt.status == "ONGOING") GoldStart.copy(alpha = 0.65f) else PanelBorder, RoundedCornerShape(12.dp))
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(evt.title, style = MaterialTheme.typography.headlineSmall, color = GoldStart)
                  Text(evt.countdownText, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                }
                Text(evt.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text("Rules: ${evt.rules}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = TextSecondary)
                Text("Limited Item: ${evt.limitedItemName} • Reward: ৳${evt.rewardCash} + ${evt.rewardGems}💎", style = MaterialTheme.typography.labelSmall, color = EmeraldStart)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  LinearProgressIndicator(
                    progress = { prog.toFloat() / evt.targetPoints.toFloat() },
                    modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = GoldStart,
                    trackColor = Color(0xFF0A1124),
                  )
                  Text("$prog / ${evt.targetPoints} pts", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                  if (evt.status == "ONGOING") {
                    EmeraldButton(
                      text = "Compete",
                      onClick = { onJoinEvent(evt.id) },
                      testTag = "event_compete_${evt.id}",
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
