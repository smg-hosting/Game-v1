package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DailyRewardScreen(
  state: GameUiState,
  currentEpochDay: Long,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  onClaimReward: () -> Unit,
) {
  var showHistory by remember { mutableStateOf(false) }
  val canClaimToday = state.profile.lastDailyClaimEpochDay != currentEpochDay
  val currentDayIdx = state.profile.dailyRewardDayIndex.coerceIn(0, 6)

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Daily Reward",
      icon = Icons.Filled.DateRange,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = onOpenShop,
      extraRightContent = {
        OutlinedButton(
          onClick = { showHistory = !showHistory },
          modifier = Modifier.height(36.dp).testTag("daily_history_button"),
          contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
          Text(if (showHistory) "Calendar" else "History", color = GoldStart, style = MaterialTheme.typography.labelLarge)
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
      // Left Character Portrait (matching Image 3)
      RiderSidePortrait(modifier = Modifier.width(190.dp).fillMaxHeight())

      // Right 7-Day Reward Area
      Column(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (showHistory) {
          GlassPanel(modifier = Modifier.fillMaxSize()) {
            val claims = state.rewardHistory.filter { it.source == "DAILY_REWARD" }
            if (claims.isEmpty()) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No daily rewards claimed yet.", color = TextSecondary)
              }
            } else {
              LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(claims) { item ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(NavyCard)
                      .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(item.details, style = MaterialTheme.typography.labelSmall, color = EmeraldStart)
                  }
                }
              }
            }
          }
        } else {
          // Neon Title Banner
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Brush.horizontalGradient(listOf(PurplePromoEnd, PurplePromoStart, PurplePromoEnd)))
              .border(1.2.dp, GemViolet, RoundedCornerShape(12.dp))
              .padding(vertical = 8.dp, horizontal = 14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("Daily Reward", style = MaterialTheme.typography.headlineSmall, color = GoldStart)
              Text("Login daily and claim exciting rewards!", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = Color(0xFFE9D5FF))
            }
          }

          // 7-Day Calendar Grid
          GlassPanel(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp), borderColor = GemViolet.copy(alpha = 0.6f)) {
            Row(
              modifier = Modifier.fillMaxSize().padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              GameCatalogs.dailyRewards.forEachIndexed { idx, reward ->
                val isClaimed = idx < currentDayIdx || (idx == currentDayIdx && !canClaimToday)
                val isTodayReady = idx == currentDayIdx && canClaimToday
                val isDay7 = idx == 6

                Column(
                  modifier = Modifier
                    .weight(if (isDay7) 1.28f else 1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isDay7) Brush.verticalGradient(listOf(Color(0xFF92400E), Color(0xFF451A03)))
                      else Brush.verticalGradient(listOf(NavyCardElevated, NavyCard))
                    )
                    .border(
                      width = if (isTodayReady || isDay7) 2.dp else 1.dp,
                      color = if (isTodayReady) EmeraldStart else if (isDay7) GoldStart else PanelBorder,
                      shape = RoundedCornerShape(10.dp),
                    )
                    .padding(6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("Day ${reward.day}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = if (isDay7) GoldStart else TextPrimary)
                  Icon(
                    imageVector = when (reward.rewardType) {
                      "CASH" -> Icons.Filled.MonetizationOn
                      "GEMS" -> Icons.Filled.Diamond
                      "FUEL" -> Icons.Filled.LocalGasStation
                      "REPAIR" -> Icons.Filled.Build
                      "SPEED_BOOST" -> Icons.Filled.Bolt
                      else -> Icons.Filled.TwoWheeler
                    },
                    contentDescription = reward.title,
                    tint = when (reward.rewardType) {
                      "GEMS" -> GemViolet
                      "FUEL" -> CrimsonRed
                      "SPEED_BOOST" -> CyanGlow
                      else -> GoldStart
                    },
                    modifier = Modifier.size(30.dp),
                  )
                  Text(
                    text = reward.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                  )
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(
                        when {
                          isClaimed -> Color(0xFF14532D)
                          isTodayReady -> EmeraldStart
                          else -> Color(0xFF1E293B)
                        }
                      )
                      .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = when {
                        isClaimed -> "Claimed"
                        isTodayReady -> "Ready"
                        else -> "Locked"
                      },
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                      color = Color.White,
                    )
                  }
                }
              }
            }
          }

          // Claim CTA Button
          GoldCtaButton(
            text = if (canClaimToday) "Claim Reward" else "Claimed Today — Come Back Tomorrow",
            icon = Icons.Filled.CardGiftcard,
            enabled = canClaimToday,
            onClick = onClaimReward,
            modifier = Modifier.width(260.dp),
            testTag = "daily_claim_button",
          )

          Spacer(modifier = Modifier.height(6.dp))

          // Bottom Login Streak Milestone Bar (matching Image 3)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Brush.horizontalGradient(listOf(PurplePromoEnd, Color(0xFF1E1B4B))))
              .border(1.dp, GemViolet.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = GoldStart, modifier = Modifier.size(26.dp))
                Column {
                  Text("Login Streak: ${state.profile.loginStreak} Day(s)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                  Text("Keep logging in daily to get bigger rewards!", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp), color = TextSecondary)
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(1, 3, 5, 7).forEach { milestone ->
                  val reached = state.profile.loginStreak >= milestone
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                      modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (reached) EmeraldStart else Color(0xFF1E293B))
                        .border(1.dp, if (reached) Color.White else PanelBorder, CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = if (reached) Icons.Filled.Check else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                    Text("$milestone Day${if (milestone > 1) "s" else ""}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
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
