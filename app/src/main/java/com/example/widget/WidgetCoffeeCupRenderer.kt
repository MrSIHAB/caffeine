package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface

object WidgetCoffeeCupRenderer {

  private val WHITE = Color.parseColor("#F5F5F7")
  private val MUTED_OUTLINE = Color.parseColor("#7C7C85")
  private val NOTHING_RED = Color.parseColor("#D71921")
  private val DIM_DOT = Color.parseColor("#242429")
  private val PILL_BACKING = Color.parseColor("#C40B0B0D")

  /**
   * Renders an ultra-minimal Nothing dot-matrix coffee cup bitmap (220x200 px):
   * - Monochrome white/gray dot-matrix cup outline, handle, and saucer
   * - Nothing Red (#D71921) dot-matrix coffee inside that drains as [progressFraction] decreases
   * - Crisp timer text centered inside the coffee cup bowl
   */
  fun renderCoffeeCupBitmap(
    isActive: Boolean,
    isInfiniteMode: Boolean,
    progressFraction: Float,
    timerText: String,
  ): Bitmap {
    val width = 220
    val height = 200
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    val cols = 17
    val rows = 15
    val marginX = width * 0.08f
    val marginY = height * 0.06f
    val stepX = (width - marginX * 2f) / (cols - 1)
    val stepY = (height - marginY * 2f) / (rows - 1)
    val step = minOf(stepX, stepY)
    val originX = (width - step * (cols - 1)) / 2f
    val originY = (height - step * (rows - 1)) / 2f
    val baseRadius = step * 0.31f

    // 9 interior coffee rows: row 11 (bottom) up to row 3 (top)
    val totalCoffeeRows = 9f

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
            dotPaint.color = if (isActive) NOTHING_RED else DIM_DOT
            canvas.drawCircle(cx, cy, baseRadius * if (isActive) 0.90f else 0.55f, dotPaint)
          }

          isOutline -> {
            dotPaint.color = if (isActive) WHITE else MUTED_OUTLINE
            canvas.drawCircle(cx, cy, baseRadius * 0.96f, dotPaint)
          }

          isCoffeeInterior -> {
            if (isActive) {
              val rowFromBottom = 11 - row // 0 at bottom (row 11), 8 at top (row 3)
              val threshold = rowFromBottom / totalCoffeeRows
              val isFilled = isInfiniteMode || progressFraction > threshold + 0.02f
              dotPaint.color = if (isFilled) NOTHING_RED else DIM_DOT
              canvas.drawCircle(cx, cy, baseRadius * if (isFilled) 0.96f else 0.52f, dotPaint)
            } else {
              dotPaint.color = DIM_DOT
              canvas.drawCircle(cx, cy, baseRadius * 0.52f, dotPaint)
            }
          }
        }
      }
    }

    // Draw timer centered inside the coffee cup bowl (cols 1..12, rows 4..10)
    val bowlCenterX = originX + 6.5f * step
    val bowlCenterY = originY + 7.2f * step

    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isActive) WHITE else Color.parseColor("#B8B8C0")
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        textSize =
          when {
            timerText == "∞" -> step * 3.1f
            timerText.length >= 6 -> step * 1.65f
            else -> step * 2.15f
          }
      }

    val textWidth = textPaint.measureText(timerText)
    val fontMetrics = textPaint.fontMetrics
    val textHeight = fontMetrics.descent - fontMetrics.ascent
    val padX = step * 0.65f
    val padY = step * 0.25f

    val pillRect =
      RectF(
        bowlCenterX - textWidth / 2f - padX,
        bowlCenterY - textHeight / 2f - padY,
        bowlCenterX + textWidth / 2f + padX,
        bowlCenterY + textHeight / 2f + padY,
      )
    val backingPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PILL_BACKING
        style = Paint.Style.FILL
      }
    canvas.drawRoundRect(pillRect, step * 0.7f, step * 0.7f, backingPaint)

    val baselineY = bowlCenterY - (fontMetrics.ascent + fontMetrics.descent) / 2f
    canvas.drawText(timerText, bowlCenterX, baselineY, textPaint)

    return bitmap
  }
}
