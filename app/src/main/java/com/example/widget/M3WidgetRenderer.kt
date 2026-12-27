package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.components.M3ExpressiveShapeGeometry

object M3WidgetRenderer {

  private const val BITMAP_SIZE_PX = 420

  fun renderWidgetBitmap(
    context: Context,
    durationText: String,
    isActive: Boolean,
    isInfiniteMode: Boolean,
    progressFraction: Float,
    isDark: Boolean,
  ): Bitmap {
    val size = BITMAP_SIZE_PX
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val red = Color.parseColor("#D71921")
    val bgColor =
      when {
        isActive -> red
        isDark -> Color.parseColor("#1C1C22")
        else -> Color.parseColor("#FFFFFF")
      }
    val strokeColor =
      when {
        isActive -> red
        isDark -> Color.parseColor("#31313A")
        else -> Color.parseColor("#E0DDD8")
      }
    val fgColor =
      when {
        isActive -> Color.WHITE
        isDark -> Color.parseColor("#F5F5F7")
        else -> Color.parseColor("#121214")
      }
    val mutedColor =
      when {
        isActive -> Color.argb(220, 255, 255, 255)
        isDark -> Color.parseColor("#A0A0AB")
        else -> Color.parseColor("#62626B")
      }
    val iconColor = if (isActive) Color.WHITE else red

    val shapePath = M3ExpressiveShapeGeometry.buildAndroidPath(
      width = size.toFloat(),
      height = size.toFloat(),
      lobes = 8,
      amplitudeRatio = 0.068f,
      insetPx = 10f,
    )

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = bgColor
    }
    canvas.drawPath(shapePath, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 4f
      color = strokeColor
    }
    canvas.drawPath(shapePath, borderPaint)

    if (isActive) {
      val ringInset = 50f
      val arcRect = RectF(ringInset, ringInset, size - ringInset, size - ringInset)
      val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 11f
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(72, 255, 255, 255)
      }
      canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)

      val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 11f
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
      }
      val sweep = if (isInfiniteMode) 360f else (progressFraction.coerceIn(0f, 1f) * 360f)
      if (sweep > 0.5f) {
        canvas.drawArc(arcRect, -90f, sweep, false, progressPaint)
      }
    }

    // Minimalist rounded coffee cup icon above the duration label
    drawMinimalCupIcon(
      canvas = canvas,
      cx = size / 2f,
      topY = size * 0.255f,
      cupWidth = size * 0.165f,
      color = iconColor,
      filled = isActive,
    )

    val baseTypeface =
      try {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT_BOLD
      } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
      }
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

    val labelSizePx =
      when {
        durationText == "∞" -> size * 0.20f
        durationText.length >= 7 -> size * 0.105f
        durationText.length >= 5 -> size * 0.128f
        else -> size * 0.165f
      }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = fgColor
      textAlign = Paint.Align.CENTER
      textSize = labelSizePx
      typeface = boldTypeface
      fontFeatureSettings = "tnum"
    }
    val textBaseline = size * 0.625f - ((textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText(durationText, size / 2f, textBaseline, textPaint)

    val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedColor
      textAlign = Paint.Align.CENTER
      textSize = size * 0.068f
      typeface = boldTypeface
      letterSpacing = 0.08f
    }
    val statusText = if (isActive) "AWAKE" else "OFF"
    val statusBaseline = size * 0.755f - ((statusPaint.descent() + statusPaint.ascent()) / 2f)
    canvas.drawText(statusText, size / 2f, statusBaseline, statusPaint)

    return bitmap
  }

  private fun drawMinimalCupIcon(
    canvas: Canvas,
    cx: Float,
    topY: Float,
    cupWidth: Float,
    color: Int,
    filled: Boolean,
  ) {
    val cupHeight = cupWidth * 0.78f
    val left = cx - cupWidth / 2f
    val right = cx + cupWidth / 2f
    val bottom = topY + cupHeight

    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = cupWidth * 0.11f
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      this.color = color
    }

    val cupRect = RectF(left, topY, right, bottom)
    val cupPath = Path().apply {
      addRoundRect(
        cupRect,
        floatArrayOf(
          cupWidth * 0.08f, cupWidth * 0.08f,
          cupWidth * 0.08f, cupWidth * 0.08f,
          cupWidth * 0.34f, cupWidth * 0.34f,
          cupWidth * 0.34f, cupWidth * 0.34f,
        ),
        Path.Direction.CW,
      )
    }

    if (filled) {
      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
      }
      canvas.drawPath(cupPath, fillPaint)
    } else {
      canvas.drawPath(cupPath, stroke)
    }

    // Handle on the right
    val handleRect = RectF(
      right - cupWidth * 0.04f,
      topY + cupHeight * 0.18f,
      right + cupWidth * 0.28f,
      topY + cupHeight * 0.68f,
    )
    canvas.drawArc(handleRect, -90f, 180f, false, stroke)

    // Minimal saucer line
    val saucerY = bottom + cupWidth * 0.16f
    canvas.drawLine(left - cupWidth * 0.08f, saucerY, right + cupWidth * 0.08f, saucerY, stroke)
  }
}
