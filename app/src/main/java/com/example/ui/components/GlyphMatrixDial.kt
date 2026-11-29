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

private enum class DialCellType {
  OUTER_RING,
  STEAM,
  CUP_OUTLINE,
  COFFEE_INTERIOR,
  BACKGROUND,
}

private data class DialCell(
  val row: Int,
  val gx: Float,
  val gy: Float,
  val angle: Float,
  val normalizedAngle: Float,
  val type: DialCellType,
)

private const val GRID_COUNT = 19
private const val TOTAL_COFFEE_ROWS = 8f

private fun isCupOutlineCell(row: Int, col: Int): Boolean {
  if (row in 5..11 && (col == 5 || col == 13)) return true
  if (row == 12 && (col == 6 || col == 12)) return true
  if (row == 13 && col in 7..11) return true
  if ((row == 6 || row == 10) && col in 14..15) return true
  if (row in 7..9 && col == 15) return true
  if (row == 15 && col in 4..14) return true
  return false
}

private fun isCoffeeInteriorCell(row: Int, col: Int): Boolean {
  if (row in 5..11 && col in 6..12) return true
  if (row == 12 && col in 7..11) return true
  return false
}

private val DIAL_CELLS: List<DialCell> = buildList(GRID_COUNT * GRID_COUNT) {
  val half = (GRID_COUNT - 1) / 2f
  val twoPi = (2.0 * PI).toFloat()
  val halfPi = (PI / 2.0).toFloat()

  for (row in 0 until GRID_COUNT) {
    for (col in 0 until GRID_COUNT) {
      val gx = col - half
      val gy = row - half
      val dist = hypot(gx, gy)
      if (dist > 9.15f) continue

      var angle = atan2(gy, gx) + halfPi
      if (angle < 0f) angle += twoPi
      val normalizedAngle = angle / twoPi

      val type =
        when {
          dist >= 7.75f -> DialCellType.OUTER_RING
          (row == 2 && col == 9) || (row == 3 && (col == 7 || col == 11)) -> DialCellType.STEAM
          isCupOutlineCell(row, col) -> DialCellType.CUP_OUTLINE
          isCoffeeInteriorCell(row, col) -> DialCellType.COFFEE_INTERIOR
          else -> DialCellType.BACKGROUND
        }

      add(
        DialCell(
          row = row,
          gx = gx,
          gy = gy,
          angle = angle,
          normalizedAngle = normalizedAngle,
          type = type,
        )
      )
    }
  }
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

  // Only run infinite animations when active so Standby consumes zero idle GPU/CPU frames
  val orbitPhase: Float
  val steamPhase: Float
  if (isActive) {
    val infiniteTransition = rememberInfiniteTransition(label = "glyph_pulse")
    orbitPhase =
      if (isInfiniteMode) {
        infiniteTransition.animateFloat(
          initialValue = 0f,
          targetValue = (2f * PI).toFloat(),
          animationSpec =
            infiniteRepeatable(
              animation = tween(durationMillis = 3600, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
          label = "orbit_phase",
        ).value
      } else {
        0f
      }

    steamPhase =
      infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "steam_phase",
      ).value
  } else {
    orbitPhase = 0f
    steamPhase = 0f
  }

  val onSurface = MaterialTheme.colorScheme.onSurface
  val outlineColor = MaterialTheme.colorScheme.outline
  val surfaceColor = MaterialTheme.colorScheme.surface
  val activeLedColor = onSurface
  val dimLedColor = outlineColor.copy(alpha = 0.42f)
  val idleBgDotColor = dimLedColor.copy(alpha = 0.16f)
  val idleSubtleDotColor = dimLedColor.copy(alpha = 0.22f)
  val idleCupOutlineColor = onSurface.copy(alpha = 0.52f)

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
      val centerX = size.width / 2f
      val centerY = size.height / 2f

      drawCircle(color = surfaceColor, radius = radius, center = Offset(centerX, centerY))

      val cellStep = (size.minDimension * 0.86f) / (GRID_COUNT - 1)
      val dotBaseRadius = cellStep * 0.30f

      for (i in DIAL_CELLS.indices) {
        val cell = DIAL_CELLS[i]
        val px = centerX + cell.gx * cellStep
        val py = centerY + cell.gy * cellStep

        val ledColor: Color
        val ledScale: Float

        when (cell.type) {
          DialCellType.OUTER_RING -> {
            if (!isActive) {
              ledColor = dimLedColor
              ledScale = 0.85f
            } else if (isInfiniteMode) {
              val wave = (cos(cell.angle - orbitPhase) + 1f) * 0.5f
              ledColor = activeLedColor.copy(alpha = 0.25f + 0.72f * wave)
              ledScale = 0.82f + 0.28f * wave
            } else {
              val lit = cell.normalizedAngle <= activeFraction
              ledColor = if (lit) activeLedColor else dimLedColor
              ledScale = if (lit) 1.06f else 0.78f
            }
          }

          DialCellType.STEAM -> {
            if (isActive) {
              val pulse = if (cell.row % 2 == 0) steamPhase else (1f - steamPhase)
              ledColor = NothingRed.copy(alpha = 0.45f + 0.55f * pulse)
              ledScale = 0.85f + 0.25f * pulse
            } else {
              ledColor = idleSubtleDotColor
              ledScale = 0.65f
            }
          }

          DialCellType.CUP_OUTLINE -> {
            ledColor = if (isActive) activeLedColor else idleCupOutlineColor
            ledScale = if (isActive) 1.05f else 0.92f
          }

          DialCellType.COFFEE_INTERIOR -> {
            if (isActive) {
              val rowFromBottom = 12 - cell.row
              val rowStart = rowFromBottom / TOTAL_COFFEE_ROWS
              val rowEnd = (rowFromBottom + 1) / TOTAL_COFFEE_ROWS
              val fillStrength =
                if (isInfiniteMode) {
                  if (cell.row == 5) 0.75f + 0.25f * steamPhase else 1f
                } else {
                  ((activeFraction - rowStart) / (rowEnd - rowStart)).coerceIn(0f, 1f)
                }

              if (fillStrength > 0.04f) {
                ledColor = NothingRed.copy(alpha = 0.35f + 0.65f * fillStrength)
                ledScale = 0.82f + 0.28f * fillStrength
              } else {
                ledColor = idleSubtleDotColor
                ledScale = 0.65f
              }
            } else {
              ledColor = idleSubtleDotColor
              ledScale = 0.65f
            }
          }

          DialCellType.BACKGROUND -> {
            ledColor = idleBgDotColor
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
