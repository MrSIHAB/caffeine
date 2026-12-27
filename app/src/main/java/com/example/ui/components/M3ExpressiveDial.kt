package com.example.ui.components

import android.graphics.Path as AndroidPath
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NothingRed
import com.example.ui.util.NothingHaptics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates an organic Material 3 Expressive scalloped badge path (soft rounded lobes)
 * usable in both Jetpack Compose and Android Canvas widget bitmaps.
 */
object M3ExpressiveShapeGeometry {
  fun buildComposePath(
    size: Size,
    lobes: Int = 8,
    amplitudeRatio: Float = 0.068f,
    insetPx: Float = 0f,
    samples: Int = 180,
  ): Path {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxRadius = (min(size.width, size.height) / 2f - insetPx).coerceAtLeast(1f)
    val baseRadius = maxRadius / (1f + amplitudeRatio)
    val path = Path()
    for (i in 0..samples) {
      val angle = (2.0 * PI * i) / samples
      val r = baseRadius * (1.0 + amplitudeRatio * cos(lobes * angle)).toFloat()
      val x = cx + r * cos(angle).toFloat()
      val y = cy + r * sin(angle).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
  }

  fun buildAndroidPath(
    width: Float,
    height: Float,
    lobes: Int = 8,
    amplitudeRatio: Float = 0.068f,
    insetPx: Float = 0f,
    samples: Int = 180,
  ): AndroidPath {
    val cx = width / 2f
    val cy = height / 2f
    val maxRadius = (min(width, height) / 2f - insetPx).coerceAtLeast(1f)
    val baseRadius = maxRadius / (1f + amplitudeRatio)
    val path = AndroidPath()
    for (i in 0..samples) {
      val angle = (2.0 * PI * i) / samples
      val r = baseRadius * (1.0 + amplitudeRatio * cos(lobes * angle)).toFloat()
      val x = cx + r * cos(angle).toFloat()
      val y = cy + r * sin(angle).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
  }
}

class M3ExpressiveCookieShape(
  private val lobes: Int = 8,
  private val amplitudeRatio: Float = 0.068f,
) : Shape {
  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
  ): Outline = Outline.Generic(
    M3ExpressiveShapeGeometry.buildComposePath(
      size = size,
      lobes = lobes,
      amplitudeRatio = amplitudeRatio,
    )
  )
}

@Composable
fun M3ExpressiveHeroDial(
  isActive: Boolean,
  isInfiniteMode: Boolean,
  progressFraction: Float,
  onToggle: () -> Unit,
  onSwipeLeftIncrease: () -> Unit,
  onSwipeRightDecrease: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val density = LocalDensity.current
  val stepThresholdPx = remember(density) { with(density) { 44.dp.toPx() } }
  val minFlickPx = remember(density) { with(density) { 20.dp.toPx() } }

  val currentIsActive by rememberUpdatedState(isActive)
  val currentOnToggle by rememberUpdatedState(onToggle)
  val currentIncrease by rememberUpdatedState(onSwipeLeftIncrease)
  val currentDecrease by rememberUpdatedState(onSwipeRightDecrease)

  var dragOffset by remember { mutableFloatStateOf(0f) }
  var isPressed by remember { mutableStateOf(false) }

  val animatedScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.94f else if (isActive) 1.02f else 1f,
      animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
      label = "m3_dial_scale",
    )

  val animatedSweep by
    animateFloatAsState(
      targetValue =
        when {
          !isActive -> 0f
          isInfiniteMode -> 360f
          else -> (progressFraction.coerceIn(0f, 1f) * 360f)
        },
      animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
      label = "m3_dial_sweep",
    )

  val shellColor by
    animateColorAsState(
      targetValue =
        if (isActive) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
      animationSpec = tween(260),
      label = "m3_dial_shell",
    )

  val innerBadgeColor by
    animateColorAsState(
      targetValue =
        if (isActive) NothingRed
        else MaterialTheme.colorScheme.surfaceContainerHighest,
      animationSpec = tween(260),
      label = "m3_dial_inner",
    )

  val iconTint by
    animateColorAsState(
      targetValue =
        if (isActive) Color.White
        else MaterialTheme.colorScheme.onSurface,
      animationSpec = tween(240),
      label = "m3_dial_icon",
    )

  val ringTrackColor = MaterialTheme.colorScheme.outlineVariant
  val ringActiveColor = NothingRed
  val cookieShape = remember { M3ExpressiveCookieShape(lobes = 10, amplitudeRatio = 0.048f) }

  Box(
    modifier =
      modifier
        .size(248.dp)
        .graphicsLayer {
          scaleX = animatedScale
          scaleY = animatedScale
          translationX = dragOffset * 0.16f
        }
        .pointerInput(stepThresholdPx, minFlickPx) {
          val touchSlop = viewConfiguration.touchSlop
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            var dragX = 0f
            var dragY = 0f
            var stepAccum = 0f
            var isHorizontal = false
            var movedBeyondSlop = false
            var stepped = false

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id }
              if (change == null) {
                isPressed = false
                dragOffset = 0f
                break
              }
              if (!change.pressed) {
                isPressed = false
                if (isHorizontal) {
                  change.consume()
                  if (!stepped && abs(dragX) >= minFlickPx) {
                    NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                    if (dragX < 0f) currentIncrease() else currentDecrease()
                  }
                } else if (!movedBeyondSlop && !change.isConsumed) {
                  change.consume()
                  NothingHaptics.performHeatingToggle(view, turningOn = !currentIsActive)
                  currentOnToggle()
                }
                dragOffset = 0f
                break
              }
              val delta = change.positionChange()
              dragX += delta.x
              dragY += delta.y

              if (!movedBeyondSlop && hypot(dragX, dragY) > touchSlop * 0.8f) {
                movedBeyondSlop = true
                if (abs(dragX) >= abs(dragY)) {
                  isHorizontal = true
                } else {
                  isPressed = false
                  dragOffset = 0f
                  break
                }
              }

              if (isHorizontal) {
                change.consume()
                stepAccum += delta.x
                dragOffset = stepAccum.coerceIn(-48f, 48f)
                while (stepAccum <= -stepThresholdPx) {
                  stepAccum += stepThresholdPx
                  stepped = true
                  NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                  currentIncrease()
                }
                while (stepAccum >= stepThresholdPx) {
                  stepAccum -= stepThresholdPx
                  stepped = true
                  NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                  currentDecrease()
                }
              }
            }
          }
        }
        .testTag("glyph_matrix_dial"),
    contentAlignment = Alignment.Center,
  ) {
    // Soft outer expressive tonal silhouette
    Canvas(modifier = Modifier.fillMaxSize()) {
      val path = M3ExpressiveShapeGeometry.buildComposePath(
        size = size,
        lobes = 10,
        amplitudeRatio = 0.048f,
        insetPx = 4.dp.toPx(),
      )
      drawPath(path = path, color = shellColor)
    }

    // Crisp circular draining progress indicator inside the outer silhouette
    Canvas(modifier = Modifier.size(204.dp)) {
      val strokeWidth = 8.dp.toPx()
      val arcInset = strokeWidth / 2f
      val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
      drawArc(
        color = ringTrackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(arcInset, arcInset),
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
      if (animatedSweep > 0.5f) {
        drawArc(
          color = ringActiveColor,
          startAngle = -90f,
          sweepAngle = animatedSweep,
          useCenter = false,
          topLeft = Offset(arcInset, arcInset),
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    // Inner interactive expressive button core
    Surface(
      shape = cookieShape,
      color = innerBadgeColor,
      shadowElevation = if (isActive) 8.dp else 0.dp,
      modifier = Modifier.size(144.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = if (isActive) Icons.Rounded.LocalCafe else Icons.Rounded.Coffee,
          contentDescription = if (isActive) "Caffeine active, tap to stop" else "Caffeine standby, tap to start",
          tint = iconTint,
          modifier = Modifier.size(54.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isActive) "AWAKE" else "TAP TO START",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color =
            if (isActive) Color.White.copy(alpha = 0.92f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 0.6.sp,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

/**
 * Reusable Compose live preview of the new 2×2 Material 3 Expressive toggle widget.
 */
@Composable
fun M3ExpressiveWidgetPreview(
  durationLabel: String,
  isActive: Boolean,
  progressFraction: Float,
  isInfiniteMode: Boolean,
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  val bgColor by
    animateColorAsState(
      targetValue =
        when {
          isActive -> NothingRed
          isDark -> Color(0xFF1C1C22)
          else -> Color(0xFFFFFFFF)
        },
      animationSpec = tween(220),
      label = "m3_widget_bg",
    )
  val borderColor by
    animateColorAsState(
      targetValue =
        when {
          isActive -> NothingRed
          isDark -> Color(0xFF31313A)
          else -> Color(0xFFE0DDD8)
        },
      animationSpec = tween(220),
      label = "m3_widget_border",
    )
  val fgColor =
    when {
      isActive -> Color.White
      isDark -> Color(0xFFF5F5F7)
      else -> Color(0xFF121214)
    }
  val mutedColor =
    when {
      isActive -> Color.White.copy(alpha = 0.85f)
      isDark -> Color(0xFFA0A0AB)
      else -> Color(0xFF62626B)
    }
  val trackColor =
    when {
      isActive -> Color.White.copy(alpha = 0.28f)
      isDark -> Color(0xFF2D2D36)
      else -> Color(0xFFECEAE6)
    }

  Box(
    modifier = modifier.size(164.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val path = M3ExpressiveShapeGeometry.buildComposePath(
        size = size,
        lobes = 8,
        amplitudeRatio = 0.068f,
        insetPx = 3.dp.toPx(),
      )
      drawPath(path = path, color = bgColor)
      drawPath(
        path = path,
        color = borderColor,
        style = Stroke(width = 1.5.dp.toPx()),
      )

      if (isActive) {
        val ringInset = 19.dp.toPx()
        val ringSize = Size(size.width - ringInset * 2f, size.height - ringInset * 2f)
        val stroke = 4.5.dp.toPx()
        drawArc(
          color = trackColor,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = Offset(ringInset, ringInset),
          size = ringSize,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val sweep = if (isInfiniteMode) 360f else (progressFraction.coerceIn(0f, 1f) * 360f)
        drawArc(
          color = Color.White,
          startAngle = -90f,
          sweepAngle = sweep,
          useCenter = false,
          topLeft = Offset(ringInset, ringInset),
          size = ringSize,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }
    }

    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = if (isActive) Icons.Rounded.LocalCafe else Icons.Rounded.Coffee,
        contentDescription = null,
        tint = if (isActive) Color.White else NothingRed,
        modifier = Modifier.size(32.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = durationLabel,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontSize = if (durationLabel.length > 5) 20.sp else 26.sp,
          fontFeatureSettings = "tnum",
        ),
        fontWeight = FontWeight.Bold,
        color = fgColor,
        maxLines = 1,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = if (isActive) "AWAKE" else "OFF",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = mutedColor,
        letterSpacing = 0.8.sp,
      )
    }
  }
}
