package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface

object WidgetCoffeeCupRenderer {

  private const val WIDTH = 220
  private const val HEIGHT = 200
  private const val COLS = 17
  private const val ROWS = 15
  private const val TOTAL_COFFEE_ROWS = 9f

  private val NOTHING_RED = Color.parseColor("#D71921")

  private val DARK_OUTLINE_ACTIVE = Color.parseColor("#F5F5F7")
  private val DARK_OUTLINE_MUTED = Color.parseColor("#7C7C85")
  private val DARK_INACTIVE_TEXT = Color.parseColor("#B8B8C0")
  private val DARK_DIM_DOT = Color.parseColor("#242429")
  private val DARK_PILL_BACKING = Color.parseColor("#C40B0B0D")

  private val LIGHT_OUTLINE_ACTIVE = Color.parseColor("#0E0E10")
  private val LIGHT_OUTLINE_MUTED = Color.parseColor("#787882")
  private val LIGHT_INACTIVE_TEXT = Color.parseColor("#5A5A64")
  private val LIGHT_DIM_DOT = Color.parseColor("#E3E3E8")
  private val LIGHT_PILL_BACKING = Color.parseColor("#EBFFFFFF")

  private enum class WidgetCellType {
    STEAM,
    OUTLINE,
    COFFEE,
  }

  private data class WidgetCupCell(
    val row: Int,
    val cx: Float,
    val cy: Float,
    val type: WidgetCellType,
  )

  private val step: Float
  private val originX: Float
  private val originY: Float
  private val baseRadius: Float
  private val bowlCenterX: Float
  private val bowlCenterY: Float
  private val cells: List<WidgetCupCell>

  init {
    val marginX = WIDTH * 0.08f
    val marginY = HEIGHT * 0.06f
    val stepX = (WIDTH - marginX * 2f) / (COLS - 1)
    val stepY = (HEIGHT - marginY * 2f) / (ROWS - 1)
    step = minOf(stepX, stepY)
    originX = (WIDTH - step * (COLS - 1)) / 2f
    originY = (HEIGHT - step * (ROWS - 1)) / 2f
    baseRadius = step * 0.31f
    bowlCenterX = originX + 6.5f * step
    bowlCenterY = originY + 7.2f * step

    cells = buildList(128) {
      for (row in 0 until ROWS) {
        for (col in 0 until COLS) {
          val type =
            when {
              (row == 0 && col == 6) || (row == 1 && (col == 4 || col == 8)) -> WidgetCellType.STEAM
              (row in 3..9 && (col == 1 || col == 12)) ||
                (row == 10 && (col == 2 || col == 11)) ||
                (row == 11 && (col == 3 || col == 10)) ||
                (row == 12 && col in 4..9) ||
                ((row == 4 || row == 8) && col in 13..14) ||
                (row in 5..7 && col == 15) ||
                (row == 14 && col in 1..12) -> WidgetCellType.OUTLINE
              (row in 3..9 && col in 2..11) ||
                (row == 10 && col in 3..10) ||
                (row == 11 && col in 4..9) -> WidgetCellType.COFFEE
              else -> null
            }
          if (type != null) {
            add(
              WidgetCupCell(
                row = row,
                cx = originX + col * step,
                cy = originY + row * step,
                type = type,
              )
            )
          }
        }
      }
    }
  }

  private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val backingPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = DARK_PILL_BACKING
      style = Paint.Style.FILL
    }
  private val textPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  private val pillRect = RectF()

  fun computeFilledRows(
    isActive: Boolean,
    isInfiniteMode: Boolean,
    progressFraction: Float,
  ): Int {
    if (!isActive) return 0
    if (isInfiniteMode) return TOTAL_COFFEE_ROWS.toInt()
    var count = 0
    for (rowFromBottom in 0 until TOTAL_COFFEE_ROWS.toInt()) {
      val threshold = rowFromBottom / TOTAL_COFFEE_ROWS
      if (progressFraction > threshold + 0.02f) count++
    }
    return count
  }

  /**
   * Renders an ultra-minimal Nothing dot-matrix coffee cup bitmap (220x200 px) with precomputed
   * geometry and reused Paint/RectF objects to minimize allocations on ticker updates.
   */
  @Synchronized
  fun renderCoffeeCupBitmap(
    isActive: Boolean,
    isInfiniteMode: Boolean,
    progressFraction: Float,
    timerText: String,
    isDark: Boolean = true,
  ): Bitmap {
    val outlineActive = if (isDark) DARK_OUTLINE_ACTIVE else LIGHT_OUTLINE_ACTIVE
    val outlineMuted = if (isDark) DARK_OUTLINE_MUTED else LIGHT_OUTLINE_MUTED
    val inactiveText = if (isDark) DARK_INACTIVE_TEXT else LIGHT_INACTIVE_TEXT
    val dimDot = if (isDark) DARK_DIM_DOT else LIGHT_DIM_DOT
    backingPaint.color = if (isDark) DARK_PILL_BACKING else LIGHT_PILL_BACKING

    val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    for (i in cells.indices) {
      val cell = cells[i]
      when (cell.type) {
        WidgetCellType.STEAM -> {
          dotPaint.color = if (isActive) NOTHING_RED else dimDot
          canvas.drawCircle(
            cell.cx,
            cell.cy,
            baseRadius * if (isActive) 0.90f else 0.55f,
            dotPaint,
          )
        }

        WidgetCellType.OUTLINE -> {
          dotPaint.color = if (isActive) outlineActive else outlineMuted
          canvas.drawCircle(cell.cx, cell.cy, baseRadius * 0.96f, dotPaint)
        }

        WidgetCellType.COFFEE -> {
          if (isActive) {
            val rowFromBottom = 11 - cell.row
            val threshold = rowFromBottom / TOTAL_COFFEE_ROWS
            val isFilled = isInfiniteMode || progressFraction > threshold + 0.02f
            dotPaint.color = if (isFilled) NOTHING_RED else dimDot
            canvas.drawCircle(
              cell.cx,
              cell.cy,
              baseRadius * if (isFilled) 0.96f else 0.52f,
              dotPaint,
            )
          } else {
            dotPaint.color = dimDot
            canvas.drawCircle(cell.cx, cell.cy, baseRadius * 0.52f, dotPaint)
          }
        }
      }
    }

    textPaint.color = if (isActive) outlineActive else inactiveText
    textPaint.textSize =
      when {
        timerText == "∞" -> step * 3.1f
        timerText.length >= 6 -> step * 1.65f
        else -> step * 2.15f
      }

    val textWidth = textPaint.measureText(timerText)
    val fontMetrics = textPaint.fontMetrics
    val textHeight = fontMetrics.descent - fontMetrics.ascent
    val padX = step * 0.65f
    val padY = step * 0.25f

    pillRect.set(
      bowlCenterX - textWidth / 2f - padX,
      bowlCenterY - textHeight / 2f - padY,
      bowlCenterX + textWidth / 2f + padX,
      bowlCenterY + textHeight / 2f + padY,
    )
    canvas.drawRoundRect(pillRect, step * 0.7f, step * 0.7f, backingPaint)

    val baselineY = bowlCenterY - (fontMetrics.ascent + fontMetrics.descent) / 2f
    canvas.drawText(timerText, bowlCenterX, baselineY, textPaint)

    return bitmap
  }
}
