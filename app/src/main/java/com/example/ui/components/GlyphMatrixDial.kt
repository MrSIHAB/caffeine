package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NothingRed
import com.example.ui.util.NothingHaptics
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot

private fun isCupOutlineCell(row: Int, col: Int): Boolean {
  // Cup side walls (rows 5..11)
  if (row in 5..11 && (col == 5 || col == 13)) return true
  // Cup tapered lower wall (row 12)
  if (row == 12 && (col == 6 || col == 12)) return true
  // Cup flat base (row 13)
  if (row == 13 && col in 7..11) return true
  // Cup handle on right
  if ((row == 6 || row == 10) && col in 14..15) return true
  if (row in 7..9 && col == 15) return true
  // Saucer underneath
  if (row == 15 && col in 4..14) return true
  return false
}

private fun isCoffeeInteriorCell(row: Int, col: Int): Boolean {
  if (row in 5..11 && col in 6..12) return true
  if (row == 12 && col in 7..11) return true
  return false
}

@Composable
fun GlyphMatrixDial(
  isActive: Boolean,
  isInfiniteMode: Boolean,
  progressFraction: Float,
  onToggle: () -> Unit,
  onSwipeLeftIncrease: () -> Unit = {},
  onSwipeRightDecrease: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  var dragAccumulator by remember { mutableFloatStateOf(0f) }
  val currentIncrease by rememberUpdatedState(onSwipeLeftIncrease)
  val currentDecrease by rememberUpdatedState(onSwipeRightDecrease)
  val currentActive by rememberUpdatedState(isActive)

  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.95f else 1f,
      animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
      label = "glyph_press_scale",
    )

  val activeFraction by
    animateFloatAsState(
      targetValue = if (isActive) progressFraction else 0f,
      animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
      label = "glyph_progress",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "glyph_pulse")
  val orbitPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 3600, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "orbit_phase",
    )

  val steamPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "steam_phase",
    )

  val onSurface = MaterialTheme.colorScheme.onSurface
  val outlineColor = MaterialTheme.colorScheme.outline
  val surfaceColor = MaterialTheme.colorScheme.surface
  val activeLedColor = onSurface
  val dimLedColor = outlineColor.copy(alpha = 0.42f)

  val statusCd =
    if (isActive) {
      "Caffeine active. Tap Glyph Matrix to stop, swipe left to increase time, swipe right to decrease."
    } else {
      "Caffeine standby. Tap Glyph Matrix to start, swipe left to increase time, swipe right to decrease."
    }

  Box(
    modifier =
      modifier
        .sizeIn(minWidth = 180.dp, maxWidth = 276.dp)
        .aspectRatio(1f)
        .scale(pressScale)
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .border(
          width = 1.dp,
          color = if (isActive) NothingRed.copy(alpha = 0.65f) else outlineColor,
          shape = CircleShape,
        )
        .pointerInput(Unit) {
          val stepThresholdPx = 65f
          detectHorizontalDragGestures(
            onDragStart = {
              dragAccumulator = 0f
            },
            onHorizontalDrag = { _, dragAmount ->
              dragAccumulator += dragAmount
              if (dragAccumulator <= -stepThresholdPx) {
                dragAccumulator += stepThresholdPx
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                currentIncrease()
              } else if (dragAccumulator >= stepThresholdPx) {
                dragAccumulator -= stepThresholdPx
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                currentDecrease()
              }
            },
            onDragEnd = { dragAccumulator = 0f },
            onDragCancel = { dragAccumulator = 0f },
          )
        }
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          role = Role.Button,
          onClick = {
            NothingHaptics.performHeatingToggle(view, turningOn = !currentActive)
            onToggle()
          },
        )
        .semantics { contentDescription = statusCd }
        .testTag("glyph_matrix_toggle")
        .padding(10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)

      // Matte Phone (3) Glyph Matrix backing disc
      drawCircle(color = surfaceColor, radius = radius, center = center)

      val gridCount = 19
      val half = (gridCount - 1) / 2f
      val cellStep = (size.minDimension * 0.86f) / (gridCount - 1)
      val dotBaseRadius = cellStep * 0.30f

      // 8 interior coffee rows: row 12 (bottom, idx 0) up to row 5 (top, idx 7)
      val totalCoffeeRows = 8f

      for (row in 0 until gridCount) {
        for (col in 0 until gridCount) {
          val gx = col - half
          val gy = row - half
          val dist = hypot(gx, gy)

          // Keep dots strictly inside circular Glyph Matrix hardware bezel
          if (dist > 9.15f) continue

          val px = center.x + gx * cellStep
          val py = center.y + gy * cellStep

          var angle = atan2(gy, gx) + (PI / 2.0).toFloat()
          if (angle < 0f) angle += (2.0 * PI).toFloat()
          val normalizedAngle = angle / (2.0 * PI).toFloat()

          val isOuterRing = dist in 7.75f..9.15f
          val isCupOutline = isCupOutlineCell(row, col)
          val isCoffeeInterior = isCoffeeInteriorCell(row, col)

          // Subtle steam dots above the cup (rows 2..3)
          val isSteamDot =
            (row == 2 && col == 9) ||
              (row == 3 && (col == 7 || col == 11))

          val ledColor: Color
          val ledScale: Float

          when {
            isOuterRing -> {
              if (!isActive) {
                ledColor = dimLedColor
                ledScale = 0.85f
              } else if (isInfiniteMode) {
                val wave = (cos(angle - orbitPhase) + 1f) * 0.5f
                ledColor = activeLedColor.copy(alpha = 0.25f + 0.72f * wave)
                ledScale = 0.82f + 0.28f * wave
              } else {
                val lit = normalizedAngle <= activeFraction
                ledColor = if (lit) activeLedColor else dimLedColor
                ledScale = if (lit) 1.06f else 0.78f
              }
            }

            isSteamDot -> {
              if (isActive) {
                val pulse = if (row % 2 == 0) steamPhase else (1f - steamPhase)
                ledColor = NothingRed.copy(alpha = 0.45f + 0.55f * pulse)
                ledScale = 0.85f + 0.25f * pulse
              } else {
                ledColor = dimLedColor.copy(alpha = 0.22f)
                ledScale = 0.65f
              }
            }

            isCupOutline -> {
              ledColor =
                if (isActive) activeLedColor else onSurface.copy(alpha = 0.52f)
              ledScale = if (isActive) 1.05f else 0.92f
            }

            isCoffeeInterior -> {
              if (isActive) {
                val rowFromBottom = 12 - row // 0 at bottom (row 12), 7 at top (row 5)
                val rowStart = rowFromBottom / totalCoffeeRows
                val rowEnd = (rowFromBottom + 1) / totalCoffeeRows
                val fillStrength =
                  if (isInfiniteMode) {
                    if (row == 5) 0.75f + 0.25f * steamPhase else 1f
                  } else {
                    ((activeFraction - rowStart) / (rowEnd - rowStart)).coerceIn(0f, 1f)
                  }

                if (fillStrength > 0.04f) {
                  ledColor = NothingRed.copy(alpha = 0.35f + 0.65f * fillStrength)
                  ledScale = 0.82f + 0.28f * fillStrength
                } else {
                  ledColor = dimLedColor.copy(alpha = 0.22f)
                  ledScale = 0.65f
                }
              } else {
                ledColor = dimLedColor.copy(alpha = 0.22f)
                ledScale = 0.65f
              }
            }

            else -> {
              ledColor = dimLedColor.copy(alpha = 0.16f)
              ledScale = 0.60f
            }
          }

          drawCircle(
            color = ledColor,
            radius = dotBaseRadius * ledScale,
            center = Offset(px, py),
          )
        }
      }
    }
  }
}
