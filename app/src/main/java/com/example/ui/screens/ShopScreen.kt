package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShopCategory
import com.example.data.model.ShopProduct
import com.example.data.repository.GameCatalogs
import com.example.ui.GameUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ShopScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onOpenDailyReward: () -> Unit,
  onBuyProduct: (String) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf(ShopCategory.FEATURED) }
  var pendingConfirmProduct by remember { mutableStateOf<ShopProduct?>(null) }
  var showHistory by remember { mutableStateOf(false) }

  val bundle = GameCatalogs.shopProducts.first { it.id == "bundle_premium" }
  val gridItems = GameCatalogs.shopProducts.filter {
    it.id != "bundle_premium" && (selectedCategory == ShopCategory.FEATURED || it.category == selectedCategory)
  }

  Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(bottom = 8.dp)) {
    PageTopHeader(
      title = "Shop",
      icon = Icons.Filled.Storefront,
      cashBalance = state.profile.cashBalance,
      gemBalance = state.profile.gemBalance,
      onBack = onBack,
      onOpenShop = {},
      extraRightContent = {
        OutlinedButton(
          onClick = { showHistory = !showHistory },
          modifier = Modifier.height(36.dp).testTag("shop_history_button"),
          contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
          Text(if (showHistory) "Products" else "History", color = GoldStart, style = MaterialTheme.typography.labelLarge)
        }
      },
    )

    Row(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Left Category Tabs (matching Image 8)
      Column(modifier = Modifier.width(148.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        ShopCategory.entries.forEach { cat ->
          LeftCategoryPill(
            label = cat.label,
            icon = when (cat) {
              ShopCategory.FEATURED -> Icons.Filled.LocalFireDepartment
              ShopCategory.BIKES -> Icons.Filled.TwoWheeler
              ShopCategory.RIDER -> Icons.Filled.SportsMotorsports
              ShopCategory.BOX -> Icons.Filled.Inventory2
              ShopCategory.ITEMS -> Icons.Filled.Bolt
              ShopCategory.CURRENCY -> Icons.Filled.MonetizationOn
            },
            selected = !showHistory && selectedCategory == cat,
            onClick = {
              showHistory = false
              selectedCategory = cat
            },
            testTag = "shop_tab_${cat.name}",
          )
        }
      }

      // Left-Center Rider + Daily Free Reward Banner (matching Image 8)
      Column(
        modifier = Modifier.width(196.dp).fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        RiderSidePortrait(modifier = Modifier.fillMaxWidth().weight(1f))
        Spacer(modifier = Modifier.height(8.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(PurplePromoStart, PurplePromoEnd)))
            .border(1.2.dp, GemViolet, RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDailyReward)
            .testTag("shop_daily_free_reward")
            .padding(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Daily Free Reward", style = MaterialTheme.typography.labelLarge, color = Color.White)
              Text("Open Daily Calendar", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp), color = Color(0xFFE9D5FF))
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(GoldStart)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
              Text("Claim Now", style = MaterialTheme.typography.labelSmall, color = GoldTextDark)
            }
          }
        }
      }

      // Right Main Store Area: Premium Bundle + Popular Items Grid (or Purchase History)
      Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showHistory) {
          GlassPanel(modifier = Modifier.fillMaxSize()) {
            val purchases = state.rewardHistory.filter { it.source == "SHOP_PURCHASE" }
            if (purchases.isEmpty()) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No purchases yet.", color = TextSecondary)
              }
            } else {
              LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(purchases) { entry ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(NavyCard)
                      .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(entry.details, style = MaterialTheme.typography.labelSmall, color = GoldStart)
                  }
                }
              }
            }
          }
        } else {
          // Premium Bundle 60% OFF Promo Banner
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(Brush.horizontalGradient(listOf(PurplePromoEnd, PurplePromoStart)))
              .border(1.5.dp, GemViolet, RoundedCornerShape(14.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = GoldStart)
                  Text(bundle.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(CrimsonRed)
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  ) {
                    Text(bundle.discountTag ?: "OFFER", style = MaterialTheme.typography.labelSmall, color = Color.White)
                  }
                }
                Text(bundle.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE9D5FF))
              }

              Column(horizontalAlignment = Alignment.End) {
                if (bundle.originalPriceCash != null) {
                  Text(
                    text = formatTk(bundle.originalPriceCash),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textDecoration = TextDecoration.LineThrough,
                  )
                }
                EmeraldButton(
                  text = formatTk(bundle.priceCash),
                  onClick = { pendingConfirmProduct = bundle },
                  testTag = "shop_buy_bundle",
                )
              }
            }
          }

          // Popular Items 4-column grid
          GlassPanel(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = GoldStart, modifier = Modifier.size(18.dp))
                Text("Popular Items", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              }
              Spacer(modifier = Modifier.height(6.dp))
              LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(gridItems) { prod ->
                  Column(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(NavyCard)
                      .border(1.dp, GoldStart.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                      .clickable { pendingConfirmProduct = prod }
                      .testTag("shop_item_${prod.id}")
                      .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = when (prod.itemType) {
                        "VEHICLE" -> Icons.Filled.TwoWheeler
                        "OUTFIT" -> Icons.Filled.Checkroom
                        "BOX" -> Icons.Filled.Inventory2
                        "FUEL_PACK" -> Icons.Filled.LocalGasStation
                        "REPAIR_KIT" -> Icons.Filled.Build
                        "SPEED_BOOST", "EARNINGS_BOOST" -> Icons.Filled.Bolt
                        "PAINT" -> Icons.Filled.Palette
                        else -> Icons.Filled.MonetizationOn
                      },
                      contentDescription = prod.title,
                      tint = GoldStart,
                      modifier = Modifier.size(28.dp),
                    )
                    Text(prod.title, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = TextPrimary, maxLines = 1)
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A1124))
                        .padding(vertical = 3.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = if (prod.priceCash > 0) formatTk(prod.priceCash) else "${prod.priceGems} 💎",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = GoldStart,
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

  pendingConfirmProduct?.let { prod ->
    AlertDialog(
      onDismissRequest = { pendingConfirmProduct = null },
      containerColor = NavyCard,
      title = { Text("Confirm Purchase", style = MaterialTheme.typography.headlineSmall, color = TextPrimary) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(prod.title, style = MaterialTheme.typography.titleMedium, color = GoldStart)
          Text(prod.subtitle, color = TextSecondary)
          Text(
            text = "Cost: " + if (prod.priceCash > 0) formatTk(prod.priceCash) else "${prod.priceGems} Gems",
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
          )
        }
      },
      confirmButton = {
        EmeraldButton(
          text = "Buy Now",
          onClick = {
            onBuyProduct(prod.id)
            pendingConfirmProduct = null
          },
          testTag = "confirm_shop_purchase",
        )
      },
      dismissButton = {
        TextButton(onClick = { pendingConfirmProduct = null }) {
          Text("Cancel", color = TextSecondary)
        }
      },
    )
  }
}
