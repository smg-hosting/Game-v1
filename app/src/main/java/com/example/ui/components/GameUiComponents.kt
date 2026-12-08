package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

fun formatTk(amount: Int): String = "৳ ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"
fun formatNum(amount: Int): String = NumberFormat.getNumberInstance(Locale.US).format(amount)

@Composable
fun GlassPanel(
  modifier: Modifier = Modifier,
  borderColor: Color = PanelBorder,
  backgroundColor: Color = NavyPanel,
  cornerRadius: Int = 14,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(cornerRadius.dp))
      .background(backgroundColor)
      .border(1.2.dp, borderColor, RoundedCornerShape(cornerRadius.dp)),
    content = content,
  )
}

@Composable
fun GoldCtaButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  testTag: String = "gold_cta_button",
) {
  val brush = if (enabled) {
    Brush.verticalGradient(listOf(GoldStart, GoldEnd))
  } else {
    Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
  }
  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .shadow(8.dp, RoundedCornerShape(24.dp))
      .clip(RoundedCornerShape(24.dp))
      .background(brush)
      .border(1.5.dp, Color(0xFFFFF3B0), RoundedCornerShape(24.dp))
      .clickable(enabled = enabled, onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 22.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      if (icon != null) {
        Icon(icon, contentDescription = null, tint = GoldTextDark, modifier = Modifier.size(22.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = if (enabled) GoldTextDark else TextSecondary,
        fontWeight = FontWeight.ExtraBold,
      )
    }
  }
}

@Composable
fun EmeraldButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  testTag: String = "emerald_button",
) {
  val brush = if (enabled) {
    Brush.verticalGradient(listOf(EmeraldStart, EmeraldEnd))
  } else {
    Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
  }
  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(brush)
      .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(14.dp))
      .clickable(enabled = enabled, onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 16.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      if (icon != null) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CurrencyPill(
  amountText: String,
  isGem: Boolean,
  onAddClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .height(36.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(Color(0xCC0B1328))
      .border(1.dp, PanelBorder, RoundedCornerShape(18.dp))
      .padding(start = 6.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(if (isGem) GemViolet else GoldStart),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isGem) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
        contentDescription = null,
        tint = if (isGem) Color.White else GoldTextDark,
        modifier = Modifier.size(16.dp),
      )
    }
    Text(
      text = amountText,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
      color = TextPrimary,
    )
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(EmeraldStart)
        .clickable(onClick = onAddClick)
        .testTag(testTag),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Filled.Add, contentDescription = "Open Shop", tint = Color.White, modifier = Modifier.size(16.dp))
    }
  }
}

@Composable
fun PageTopHeader(
  title: String,
  icon: ImageVector,
  cashBalance: Int,
  gemBalance: Int,
  onBack: () -> Unit,
  onOpenShop: () -> Unit,
  modifier: Modifier = Modifier,
  extraRightContent: @Composable RowScope.() -> Unit = {},
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(Color(0xCC111C38))
          .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
          .testTag("header_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
      }
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.horizontalGradient(listOf(Color(0xDD14203E), Color(0x6614203E)))
          )
          .border(1.dp, GoldStart.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
          .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(icon, contentDescription = null, tint = GoldStart, modifier = Modifier.size(22.dp))
        Text(text = title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      CurrencyPill(formatNum(cashBalance), isGem = false, onAddClick = onOpenShop, testTag = "header_cash_add")
      CurrencyPill(formatNum(gemBalance), isGem = true, onAddClick = onOpenShop, testTag = "header_gem_add")
      extraRightContent()
    }
  }
}

@Composable
fun LeftCategoryPill(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  badgeCount: Int = 0,
  onClick: () -> Unit,
  testTag: String,
) {
  val bg = if (selected) {
    Brush.verticalGradient(listOf(GoldStart, GoldEnd))
  } else {
    Brush.verticalGradient(listOf(Color(0xDD131E3A), Color(0xDD0B1225)))
  }
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 46.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(bg)
      .border(1.2.dp, if (selected) Color(0xFFFFF3B0) else PanelBorder, RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 10.dp, vertical = 8.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) GoldTextDark else TextPrimary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        color = if (selected) GoldTextDark else TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (badgeCount > 0) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .size(10.dp)
          .clip(CircleShape)
          .background(CrimsonRed),
      )
    }
  }
}

@Composable
fun RiderSidePortrait(modifier: Modifier = Modifier) {
  Image(
    painter = painterResource(id = R.drawable.img_rider_portrait),
    contentDescription = "Delivery Rider",
    contentScale = ContentScale.Crop,
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, PanelBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
  )
}
