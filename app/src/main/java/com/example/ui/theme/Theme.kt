package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppVisualStyle

val LocalAppVisualStyle = compositionLocalOf { AppVisualStyle.MATERIAL_3 }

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

private val Material3DarkColorScheme =
  darkColorScheme(
    primary = M3DarkPrimary,
    onPrimary = Color.White,
    primaryContainer = M3DarkPrimaryContainer,
    onPrimaryContainer = M3DarkOnPrimaryContainer,
    secondary = M3DarkOnSurface,
    onSecondary = M3DarkBackground,
    secondaryContainer = M3DarkSecondaryContainer,
    onSecondaryContainer = M3DarkOnSecondaryContainer,
    tertiary = M3DarkOnSurfaceVariant,
    background = M3DarkBackground,
    onBackground = M3DarkOnSurface,
    surface = M3DarkSurface,
    onSurface = M3DarkOnSurface,
    surfaceContainerLowest = M3DarkBackground,
    surfaceContainerLow = M3DarkSurfaceContainerLow,
    surfaceContainer = M3DarkSurfaceContainer,
    surfaceContainerHigh = M3DarkSurfaceContainerHigh,
    surfaceContainerHighest = M3DarkSurfaceContainerHighest,
    surfaceVariant = M3DarkSurfaceContainerHigh,
    onSurfaceVariant = M3DarkOnSurfaceVariant,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
  )

private val Material3LightColorScheme =
  lightColorScheme(
    primary = M3LightPrimary,
    onPrimary = Color.White,
    primaryContainer = M3LightPrimaryContainer,
    onPrimaryContainer = M3LightOnPrimaryContainer,
    secondary = M3LightOnSurface,
    onSecondary = Color.White,
    secondaryContainer = M3LightSecondaryContainer,
    onSecondaryContainer = M3LightOnSecondaryContainer,
    tertiary = M3LightOnSurfaceVariant,
    background = M3LightBackground,
    onBackground = M3LightOnSurface,
    surface = M3LightSurface,
    onSurface = M3LightOnSurface,
    surfaceContainerLowest = M3LightSurface,
    surfaceContainerLow = M3LightSurfaceContainerLow,
    surfaceContainer = M3LightSurfaceContainer,
    surfaceContainerHigh = M3LightSurfaceContainerHigh,
    surfaceContainerHighest = M3LightSurfaceContainerHighest,
    surfaceVariant = M3LightSurfaceContainerHigh,
    onSurfaceVariant = M3LightOnSurfaceVariant,
    outline = M3LightOutline,
    outlineVariant = M3LightOutlineVariant,
  )

private val NothingShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

private val Material3Shapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp),
  )

@Composable
fun CaffeineTheme(
  visualStyle: AppVisualStyle = AppVisualStyle.MATERIAL_3,
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when (visualStyle) {
      AppVisualStyle.MATERIAL_3 ->
        if (darkTheme) Material3DarkColorScheme else Material3LightColorScheme
      AppVisualStyle.NOTHING ->
        if (darkTheme) NothingDarkColorScheme else NothingLightColorScheme
    }
  val typography =
    if (visualStyle == AppVisualStyle.MATERIAL_3) Material3Typography else NothingTypography
  val shapes =
    if (visualStyle == AppVisualStyle.MATERIAL_3) Material3Shapes else NothingShapes

  CompositionLocalProvider(LocalAppVisualStyle provides visualStyle) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = shapes,
      content = content,
    )
  }
}
