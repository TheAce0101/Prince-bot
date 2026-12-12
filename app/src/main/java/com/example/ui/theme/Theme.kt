package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DiamondDarkColorScheme = darkColorScheme(
  primary = DiamondCyan,
  onPrimary = OnDiamondCyan,
  primaryContainer = DiamondCyanContainer,
  onPrimaryContainer = DiamondCyanBright,
  secondary = CrimsonRuby,
  onSecondary = Color.White,
  secondaryContainer = CrimsonContainer,
  onSecondaryContainer = OnCrimson,
  tertiary = CrownGold,
  onTertiary = ObsidianBg,
  tertiaryContainer = CrownGoldContainer,
  onTertiaryContainer = CrownGold,
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = ObsidianSurface,
  onSurface = TextPrimary,
  surfaceVariant = ObsidianCard,
  onSurfaceVariant = TextSecondary,
  surfaceContainerHigh = ObsidianElevated,
  outline = ObsidianOutline,
  outlineVariant = ObsidianOutline,
)

private val DiamondLightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFE0F2FE),
  onPrimaryContainer = Color(0xFF0C4A6E),
  secondary = LightSecondary,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFFFE4E6),
  onSecondaryContainer = Color(0xFF881337),
  tertiary = Color(0xFFD97706),
  onTertiary = Color.White,
  background = LightBg,
  onBackground = Color(0xFF0F172A),
  surface = LightSurface,
  onSurface = Color(0xFF0F172A),
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = Color(0xFF475569),
  outline = Color(0xFFCBD5E1),
)

val PrinceMdShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PrinceMdTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DiamondDarkColorScheme else DiamondLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = PrinceMdShapes,
    content = content,
  )
}
