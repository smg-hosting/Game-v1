package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppRoute
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun LobbyScreen(
  state: GameUiState,
  currentEpochDay: Long,
  onNavigate: (AppRoute) -> Unit,
  onToggleOfflineMode: (Boolean) -> Unit,
  onOpenNotifications: (Boolean) -> Unit,
  onOpenMapExplorer: () -> Unit,
) {
  val profile = state.profile
  val dailyClaimable = profile.lastDailyClaimEpochDay != currentEpochDay
  val spinReady = profile.lastFreeSpinEpochDay != currentEpochDay
  val selectedVehicle = GameCatalogs.vehicles.find { it.id == profile.selectedVehicleId }

  Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
    // TOP BAR: Profile Pill (Left) + Wallet & Notifications/Settings (Right)
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Top-Left Player Profile Pill (matches Image 1)
      GlassPanel(
        modifier = Modifier
          .clickable { onNavigate(AppRoute.Profile) }
          .testTag("lobby_profile_pill"),
        cornerRadius = 14,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_avatar_sayed),
            contentDescription = "Player Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .border(2.dp, GoldStart, CircleShape),
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(profile.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = TextSecondary, modifier = Modifier.size(14.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0xFF1D4ED8))
                  .padding(horizontal = 6.dp, vertical = 1.dp),
              ) {
                Text("Lv. ${profile.level}", style = MaterialTheme.typography.labelSmall, color = Color.White)
              }
              Box(
                modifier = Modifier
                  .width(108.dp)
                  .height(10.dp)
                  .clip(RoundedCornerShape(5.dp))
                  .background(Color(0xFF0F172A))
                  .border(1.dp, PanelBorder, RoundedCornerShape(5.dp)),
              ) {
                val frac = (profile.xp % 500) / 500f
                Box(
                  modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(frac.coerceIn(0.08f, 1f))
                    .background(Brush.horizontalGradient(listOf(CyanGlow, BlueActionStart))),
                )
              }
              Text("${profile.xp % 500}/500", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
            }
          }
        }
      }

      // Top-Right Wallet + Bell + Settings
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CurrencyPill(formatNum(profile.cashBalance), isGem = false, onAddClick = { onNavigate(AppRoute.Shop) }, testTag = "lobby_cash_pill")
        CurrencyPill(formatNum(profile.gemBalance), isGem = true, onAddClick = { onNavigate(AppRoute.Shop) }, testTag = "lobby_gem_pill")

        Box {
          IconButton(
            onClick = { onOpenNotifications(true) },
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xCC111C38))
              .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
              .testTag("lobby_notifications_button"),
          ) {
            Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = TextPrimary)
          }
          if (dailyClaimable || spinReady) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .size(10.dp)
                .clip(CircleShape)
                .background(CrimsonRed),
            )
          }
        }

        IconButton(
          onClick = { onNavigate(AppRoute.Settings) },
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC111C38))
            .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
            .testTag("lobby_settings_button"),
        ) {
          Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = TextPrimary)
        }
      }
    }

    // LEFT VERTICAL QUICK-ACTION STACK (Daily Reward, Missions, Events, Spin)
    Column(
      modifier = Modifier.align(Alignment.CenterStart).padding(top = 8.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LobbyLeftTile("Daily Reward", Icons.Filled.CardGiftcard, GoldStart, dailyClaimable, "lobby_daily_reward") {
        onNavigate(AppRoute.DailyReward)
      }
      LobbyLeftTile("Missions", Icons.Filled.Assignment, CyanGlow, false, "lobby_missions") {
        onNavigate(AppRoute.Missions)
      }
      LobbyLeftTile("Events", Icons.Filled.EmojiEvents, Color(0xFFF43F5E), true, "lobby_events") {
        onNavigate(AppRoute.Events)
      }
      LobbyLeftTile("Spin", Icons.Filled.Casino, GemViolet, spinReady, "lobby_spin") {
        onNavigate(AppRoute.LuckySpin)
      }
    }

    // RIGHT DELIVERY HUB BADGE + MAP SHORTCUT
    GlassPanel(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(top = 56.dp)
        .clickable(onClick = onOpenMapExplorer)
        .testTag("lobby_dhaka_hub_card"),
      borderColor = GoldStart.copy(alpha = 0.6f),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.TwoWheeler, contentDescription = null, tint = GoldStart, modifier = Modifier.size(22.dp))
        Column {
          Text("Delivery Hub • ${state.selectedArea}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
          Text(
            text = "${selectedVehicle?.name ?: "Honda CB"} • Tap for Map",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
            color = CyanGlow,
          )
        }
      }
    }

    // CENTER-BOTTOM PLAY CTA + OFFLINE / ONLINE MODE PILLS + BOTTOM 5 TABS
    Column(
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Big Golden Play Button (matches Image 1)
      Box(
        modifier = Modifier
          .width(235.dp)
          .height(54.dp)
          .shadow(12.dp, RoundedCornerShape(28.dp))
          .clip(RoundedCornerShape(28.dp))
          .background(Brush.verticalGradient(listOf(GoldStart, GoldEnd)))
          .border(2.dp, Color(0xFFFFF5B8), RoundedCornerShape(28.dp))
          .clickable { onNavigate(AppRoute.PreGame) }
          .testTag("lobby_play_button"),
        contentAlignment = Alignment.Center,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = GoldTextDark, modifier = Modifier.size(30.dp))
          Text("Play", style = MaterialTheme.typography.displaySmall, color = GoldTextDark)
        }
      }

      // Offline Mode / Online Mode Toggle Pills
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        ModePill(
          label = "Offline Mode",
          icon = Icons.Filled.SportsEsports,
          active = state.isOfflineMode,
          activeBorder = EmeraldStart,
          onClick = { onToggleOfflineMode(true) },
          testTag = "lobby_offline_toggle",
        )
        ModePill(
          label = "Online Map",
          icon = Icons.Filled.Wifi,
          active = !state.isOfflineMode,
          activeBorder = CyanGlow,
          onClick = {
            onToggleOfflineMode(false)
            onOpenMapExplorer()
          },
          testTag = "lobby_online_toggle",
        )
      }

      // Bottom 5 Navigation Tabs: Garage, Jobs, Shop, Customize, Ranking
      Row(
        modifier = Modifier.fillMaxWidth(0.86f),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LobbyBottomTab("Garage", Icons.Filled.TwoWheeler, modifier = Modifier.weight(1f), testTag = "lobby_tab_garage") {
          onNavigate(AppRoute.Garage)
        }
        LobbyBottomTab("Jobs", Icons.Filled.ReceiptLong, modifier = Modifier.weight(1f), testTag = "lobby_tab_jobs") {
          onNavigate(AppRoute.Jobs)
        }
        LobbyBottomTab("Shop", Icons.Filled.ShoppingCart, modifier = Modifier.weight(1f), tint = GoldStart, testTag = "lobby_tab_shop") {
          onNavigate(AppRoute.Shop)
        }
        LobbyBottomTab("Customize", Icons.Filled.Checkroom, modifier = Modifier.weight(1f), testTag = "lobby_tab_customize") {
          onNavigate(AppRoute.Customize)
        }
        LobbyBottomTab("Ranking", Icons.Filled.EmojiEvents, modifier = Modifier.weight(1f), tint = GoldStart, testTag = "lobby_tab_ranking") {
          onNavigate(AppRoute.Events)
        }
      }
    }

    if (state.isNotificationsOpen) {
      AlertDialog(
        onDismissRequest = { onOpenNotifications(false) },
        containerColor = NavyCard,
        title = { Text("Courier Dispatch Inbox", style = MaterialTheme.typography.headlineSmall, color = TextPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (dailyClaimable) {
              Text("• Daily Reward is ready to claim in the Daily Reward calendar!", color = GoldStart)
            }
            if (spinReady) {
              Text("• Your Free Daily Lucky Spin (1/1) is available!", color = CyanGlow)
            }
            Text("• ${GameCatalogs.jobs.size} delivery contracts are open across Dhaka City, Bazaar, Highway & Village.", color = TextPrimary)
          }
        },
        confirmButton = {
          TextButton(onClick = { onOpenNotifications(false) }) { Text("Close", color = GoldStart) }
        },
      )
    }
  }
}

@Composable
private fun LobbyLeftTile(
  label: String,
  icon: ImageVector,
  iconTint: Color,
  showBadge: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .width(86.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xD80D152B))
      .border(1.dp, PanelBorder, RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(vertical = 6.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
      Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = TextPrimary, maxLines = 1)
    }
    if (showBadge) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(4.dp)
          .size(8.dp)
          .clip(CircleShape)
          .background(CrimsonRed),
      )
    }
  }
}

@Composable
private fun ModePill(
  label: String,
  icon: ImageVector,
  active: Boolean,
  activeBorder: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .height(34.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(if (active) Color(0xEE102438) else Color(0xCC0D152B))
      .border(1.5.dp, if (active) activeBorder else PanelBorder, RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(icon, contentDescription = null, tint = if (active) activeBorder else TextSecondary, modifier = Modifier.size(16.dp))
    Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = if (active) TextPrimary else TextSecondary)
  }
}

@Composable
private fun LobbyBottomTab(
  label: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  tint: Color = TextPrimary,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(Brush.verticalGradient(listOf(Color(0xE6152242), Color(0xE60B1224))))
      .border(1.dp, PanelBorder, RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), color = TextPrimary, maxLines = 1)
  }
}
