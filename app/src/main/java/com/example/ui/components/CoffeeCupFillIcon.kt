package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingRed

private enum class CupCellType {
  STEAM,
  OUTLINE,
  COFFEE,
}

private data class CupCell(
  val row: Int,
  val col: Int,
  val type: CupCellType,
)

private const val CUP_COLS = 17
private const val CUP_ROWS = 15
private const val TOTAL_CUP_COFFEE_ROWS = 9f
private val CUP_DARK_OUTLINE = Color(0xFFF5F5F7)
private val CUP_DARK_MUTED_OUTLINE = Color(0xFF7C7C85)
private val CUP_DARK_DIM_DOT = Color(0xFF242429)
private val CUP_DARK_TIMER_BACKING = Color(0xC40B0B0D)
private val CUP_DARK_INACTIVE_TEXT = Color(0xFFB8B8C0)

private val CUP_LIGHT_OUTLINE = Color(0xFF0E0E10)
private val CUP_LIGHT_MUTED_OUTLINE = Color(0xFF787882)
private val CUP_LIGHT_DIM_DOT = Color(0xFFE3E3E8)
private val CUP_LIGHT_TIMER_BACKING = Color(0xEBFFFFFF)
private val CUP_LIGHT_INACTIVE_TEXT = Color(0xFF5A5A64)

private val CUP_CELLS: List<CupCell> = buildList(128) {
  for (row in 0 until CUP_ROWS) {
    for (col in 0 until CUP_COLS) {
      val type =
        when {
          (row == 0 && col == 6) || (row == 1 && (col == 4 || col == 8)) -> CupCellType.STEAM
          (row in 3..9 && (col == 1 || col == 12)) ||
            (row == 10 && (col == 2 || col == 11)) ||
            (row == 11 && (col == 3 || col == 10)) ||
            (row == 12 && col in 4..9) ||
            ((row == 4 || row == 8) && col in 13..14) ||
            (row in 5..7 && col == 15) ||
            (row == 14 && col in 1..12) -> CupCellType.OUTLINE
          (row in 3..9 && col in 2..11) ||
            (row == 10 && col in 3..10) ||
            (row == 11 && col in 4..9) -> CupCellType.COFFEE
          else -> null
        }
      if (type != null) {
        add(CupCell(row = row, col = col, type = type))
      }
    }
  }
}

@Composable
fun CoffeeCupFillIcon(
  isActive: Boolean,
  isInfiniteMode: Boolean,
  progressFraction: Float,
  timerText: String,
  modifier: Modifier = Modifier,
  isDark: Boolean = isSystemInDarkTheme(),
) {
  val outlineActive = if (isDark) CUP_DARK_OUTLINE else CUP_LIGHT_OUTLINE
  val outlineMuted = if (isDark) CUP_DARK_MUTED_OUTLINE else CUP_LIGHT_MUTED_OUTLINE
  val dimDot = if (isDark) CUP_DARK_DIM_DOT else CUP_LIGHT_DIM_DOT
  val timerBacking = if (isDark) CUP_DARK_TIMER_BACKING else CUP_LIGHT_TIMER_BACKING
  val inactiveText = if (isDark) CUP_DARK_INACTIVE_TEXT else CUP_LIGHT_INACTIVE_TEXT

  val animatedFraction by
    animateFloatAsState(
      targetValue = if (isActive) progressFraction else 0f,
      animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
      label = "widget_cup_fill",
    )

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val marginX = size.width * 0.04f
      val marginY = size.height * 0.04f
      val stepX = (size.width - marginX * 2f) / (CUP_COLS - 1)
      val stepY = (size.height - marginY * 2f) / (CUP_ROWS - 1)
      val step = minOf(stepX, stepY)
      val originX = (size.width - step * (CUP_COLS - 1)) / 2f
      val originY = (size.height - step * (CUP_ROWS - 1)) / 2f
      val baseRadius = step * 0.31f

      for (i in CUP_CELLS.indices) {
        val cell = CUP_CELLS[i]
        val cx = originX + cell.col * step
        val cy = originY + cell.row * step

        when (cell.type) {
          CupCellType.STEAM -> {
            drawCircle(
              color = if (isActive) NothingRed else dimDot,
              radius = baseRadius * if (isActive) 0.90f else 0.55f,
              center = Offset(cx, cy),
            )
          }

          CupCellType.OUTLINE -> {
            drawCircle(
              color = if (isActive) outlineActive else outlineMuted,
              radius = baseRadius * 0.96f,
              center = Offset(cx, cy),
            )
          }

          CupCellType.COFFEE -> {
            if (isActive) {
              val rowFromBottom = 11 - cell.row
              val rowStart = rowFromBottom / TOTAL_CUP_COFFEE_ROWS
              val rowEnd = (rowFromBottom + 1) / TOTAL_CUP_COFFEE_ROWS
              val fill =
                if (isInfiniteMode) 1f
                else ((animatedFraction - rowStart) / (rowEnd - rowStart)).coerceIn(0f, 1f)

              if (fill > 0.04f) {
                drawCircle(
                  color = NothingRed.copy(alpha = 0.35f + 0.65f * fill),
                  radius = baseRadius * (0.76f + 0.22f * fill),
                  center = Offset(cx, cy),
                )
              } else {
                drawCircle(
                  color = dimDot,
                  radius = baseRadius * 0.52f,
                  center = Offset(cx, cy),
                )
              }
            } else {
              drawCircle(
                color = dimDot,
                radius = baseRadius * 0.52f,
                center = Offset(cx, cy),
              )
            }
          }
        }
      }
    }

    // Timer centered inside the coffee cup bowl (shifted slightly left to match cup cols 1..12 vs handle)
    Box(
      modifier =
        Modifier
          .offset(x = (-10).dp, y = 2.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(timerBacking)
          .padding(horizontal = 8.dp, vertical = 3.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = timerText,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize =
          when {
            timerText == "∞" -> 22.sp
            timerText.length >= 6 -> 12.sp
            else -> 15.sp
          },
        color = if (isActive) outlineActive else inactiveText,
      )
    }
  }
}
