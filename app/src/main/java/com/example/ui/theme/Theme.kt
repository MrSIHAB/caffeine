package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NothingDarkColorScheme =
  darkColorScheme(
    primary = NothingWhite,
    onPrimary = NothingBlack,
    primaryContainer = NothingSurfaceElevated,
    onPrimaryContainer = NothingWhite,
    secondary = NothingRed,
    onSecondary = Color.White,
    secondaryContainer = NothingRedSoft,
    onSecondaryContainer = NothingWhite,
    tertiary = NothingMutedDark,
    background = NothingBlack,
    onBackground = NothingWhite,
    surface = NothingCharcoal,
    onSurface = NothingWhite,
    surfaceVariant = NothingSurfaceElevated,
    onSurfaceVariant = NothingMutedDark,
    outline = NothingBorderDark,
    outlineVariant = Color(0xFF1F1F24),
  )

private val NothingLightColorScheme =
  lightColorScheme(
    primary = NothingInk,
    onPrimary = Color.White,
    primaryContainer = NothingPaperElevated,
    onPrimaryContainer = NothingInk,
    secondary = NothingRed,
    onSecondary = Color.White,
    secondaryContainer = NothingRedSoft,
    onSecondaryContainer = NothingInk,
    tertiary = NothingMutedLight,
    background = NothingPaper,
    onBackground = NothingInk,
    surface = NothingPaperCard,
    onSurface = NothingInk,
    surfaceVariant = NothingPaperElevated,
    onSurfaceVariant = NothingMutedLight,
    outline = NothingBorderLight,
    outlineVariant = Color(0xFFE6E6E2),
  )

private val NothingShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

@Composable
fun CaffeineTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) NothingDarkColorScheme else NothingLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = NothingShapes,
    content = content,
  )
}
