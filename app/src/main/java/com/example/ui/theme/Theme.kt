package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GameDarkScheme = darkColorScheme(
  primary = GoldStart,
  onPrimary = GoldTextDark,
  secondary = EmeraldStart,
  onSecondary = TextPrimary,
  tertiary = CyanGlow,
  background = NavyBackdrop,
  onBackground = TextPrimary,
  surface = NavyPanel,
  onSurface = TextPrimary,
  surfaceVariant = NavyCard,
  onSurfaceVariant = TextSecondary,
  outline = PanelBorder,
  error = CrimsonRed,
)

@Composable
fun DeliverySimTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = GameDarkScheme,
    typography = AppTypography,
    content = content,
  )
}
