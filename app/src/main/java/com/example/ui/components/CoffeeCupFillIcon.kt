package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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

@Composable
fun CoffeeCupFillIcon(
  isActive: Boolean,
  isInfiniteMode: Boolean,
  progressFraction: Float,
  timerText: String,
  modifier: Modifier = Modifier,
) {
  val animatedFraction by
    animateFloatAsState(
      targetValue = if (isActive) progressFraction else 0f,
      animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
      label = "widget_cup_fill",
    )

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cols = 17
      val rows = 15
      val marginX = size.width * 0.04f
      val marginY = size.height * 0.04f
      val stepX = (size.width - marginX * 2f) / (cols - 1)
      val stepY = (size.height - marginY * 2f) / (rows - 1)
      val step = minOf(stepX, stepY)
      val originX = (size.width - step * (cols - 1)) / 2f
      val originY = (size.height - step * (rows - 1)) / 2f
      val baseRadius = step * 0.31f
      val totalCoffeeRows = 9f

      val white = Color(0xFFF5F5F7)
      val mutedOutline = Color(0xFF7C7C85)
      val dimDot = Color(0xFF242429)

      for (row in 0 until rows) {
        for (col in 0 until cols) {
          val cx = originX + col * step
          val cy = originY + row * step

          val isSteam = (row == 0 && col == 6) || (row == 1 && (col == 4 || col == 8))
          val isOutline =
            (row in 3..9 && (col == 1 || col == 12)) ||
              (row == 10 && (col == 2 || col == 11)) ||
              (row == 11 && (col == 3 || col == 10)) ||
              (row == 12 && col in 4..9) ||
              ((row == 4 || row == 8) && col in 13..14) ||
              (row in 5..7 && col == 15) ||
              (row == 14 && col in 1..12)
          val isCoffeeInterior =
            (row in 3..9 && col in 2..11) ||
              (row == 10 && col in 3..10) ||
              (row == 11 && col in 4..9)

          when {
            isSteam -> {
              drawCircle(
                color = if (isActive) NothingRed else dimDot,
                radius = baseRadius * if (isActive) 0.90f else 0.55f,
                center = Offset(cx, cy),
              )
            }

            isOutline -> {
              drawCircle(
                color = if (isActive) white else mutedOutline,
                radius = baseRadius * 0.96f,
                center = Offset(cx, cy),
              )
            }

            isCoffeeInterior -> {
              if (isActive) {
                val rowFromBottom = 11 - row
                val rowStart = rowFromBottom / totalCoffeeRows
                val rowEnd = (rowFromBottom + 1) / totalCoffeeRows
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
    }

    // Timer centered inside the coffee cup bowl (shifted slightly left to match cup cols 1..12 vs handle)
    Box(
      modifier =
        Modifier
          .offset(x = (-10).dp, y = 2.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(Color(0xC40B0B0D))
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
        color = if (isActive) Color(0xFFF5F5F7) else Color(0xFFB8B8C0),
      )
    }
  }
}
