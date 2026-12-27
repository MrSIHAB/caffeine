package com.example.ui.components

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.formatRemainingTime
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.NothingRed
import com.example.ui.util.NothingHaptics
import com.example.widget.M3WidgetProvider

@Composable
fun AppStyleSelectorCard(
  currentStyle: AppVisualStyle,
  onSelectStyle: (AppVisualStyle) -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val isM3 = currentStyle == AppVisualStyle.MATERIAL_3

  Surface(
    shape = RoundedCornerShape(if (isM3) 28.dp else 22.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth().testTag("app_style_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Palette,
            contentDescription = null,
            tint = NothingRed,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isM3) "App style" else "APP STYLE",
            style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Surface(
          shape = CircleShape,
          color = if (isM3) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (isM3) "Default: M3" else "CLASSIC",
            style = MaterialTheme.typography.labelSmall,
            color = if (isM3) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AppVisualStyle.entries.forEach { style ->
          val selected = style == currentStyle
          val bgColor by
            animateColorAsState(
              targetValue =
                when {
                  selected && isM3 -> NothingRed
                  selected -> NothingRed
                  isM3 -> MaterialTheme.colorScheme.surfaceContainerHigh
                  else -> MaterialTheme.colorScheme.surfaceVariant
                },
              animationSpec = tween(200),
              label = "style_pill_bg",
            )
          val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
          val subColor =
            if (selected) Color.White.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.onSurfaceVariant

          Box(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(if (isM3) 22.dp else 16.dp))
                .background(bgColor)
                .then(
                  if (!isM3) {
                    Modifier.border(
                      width = 1.dp,
                      color = if (selected) NothingRed else MaterialTheme.colorScheme.outline,
                      shape = RoundedCornerShape(16.dp),
                    )
                  } else {
                    Modifier
                  }
                )
                .clickable {
                  NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                  onSelectStyle(style)
                }
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("style_option_${style.id}"),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector =
                    if (style == AppVisualStyle.MATERIAL_3) Icons.Rounded.AutoAwesome
                    else Icons.Rounded.GridView,
                  contentDescription = null,
                  tint = contentColor,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = if (isM3) {
                    if (style == AppVisualStyle.MATERIAL_3) "Material 3" else "Nothing"
                  } else {
                    style.shortLabel
                  },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = contentColor,
                  maxLines = 1,
                )
              }
              Text(
                text =
                  if (style == AppVisualStyle.MATERIAL_3) "Expressive sans & red tones"
                  else "Dot-matrix & hairline UI",
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 2,
              )
            }
          }
        }
      }

      Text(
        text = currentStyle.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun M3WidgetShowcaseCard(
  state: CaffeineState,
  activeM3WidgetCount: Int,
  onToggleCaffeine: () -> Unit,
  onRefreshWidgets: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val isM3 = LocalAppVisualStyle.current == AppVisualStyle.MATERIAL_3
  val isDark = isSystemInDarkTheme()
  var pinFeedback by remember { mutableStateOf<String?>(null) }

  val shownDuration =
    if (state.isActive) (state.activeDuration ?: state.selectedDuration) else state.selectedDuration
  val labelText =
    when {
      !state.isActive -> shownDuration.shortLabel
      shownDuration == CaffeineDuration.INFINITE -> "∞"
      else -> formatRemainingTime(state.remainingMs)
    }

  Surface(
    shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth().testTag("m3_widget_showcase_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = NothingRed,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (isM3) "Quick Toggle Widget (2×2)" else "M3 EXPRESSIVE 2×2 TOGGLE",
            style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        if (activeM3WidgetCount > 0) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "$activeM3WidgetCount pinned",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Box(
        modifier =
          Modifier
            .clip(CircleShape)
            .clickable {
              NothingHaptics.performHeatingToggle(view, turningOn = !state.isActive)
              onToggleCaffeine()
            }
            .testTag("m3_widget_preview_toggle"),
        contentAlignment = Alignment.Center,
      ) {
        M3ExpressiveWidgetPreview(
          durationLabel = labelText,
          isActive = state.isActive,
          progressFraction = state.progressFraction,
          isInfiniteMode = shownDuration == CaffeineDuration.INFINITE,
          isDark = isDark,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text =
          if (isM3) {
            "Pick a preset when placing, add multiple widgets with different durations, and long-press anytime to reconfigure."
          } else {
            "SELECT DURATION ON PLACEMENT · MULTI-INSTANCE & RECONFIGURABLE"
          },
        style = if (isM3) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(14.dp))

      Button(
        onClick = {
          pinFeedback = tryPinM3WidgetToHome(context)
          onRefreshWidgets()
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pin_m3_widget_button"),
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = Color.White,
          ),
      ) {
        Icon(
          imageVector = Icons.Outlined.AddToHomeScreen,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isM3) "Add Quick Toggle widget" else "PIN M3E 2×2 WIDGET",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      if (pinFeedback != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = pinFeedback!!,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

private fun tryPinM3WidgetToHome(context: Context): String {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
    return "Long-press your home screen, open Widgets, and drag Caffeine Quick Toggle to place it."
  }
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) {
    return "Long-press your home screen -> Widgets -> Caffeine Quick Toggle to pick a duration and place it."
  }
  val provider = ComponentName(context, M3WidgetProvider::class.java)
  val callbackIntent = Intent(context, M3WidgetProvider::class.java)
  val successCallback =
    PendingIntent.getBroadcast(
      context,
      401,
      callbackIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  val requested = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
  return if (requested) {
    "Quick Toggle widget prompt sent — choose a duration when placing it."
  } else {
    "Long-press your home screen -> Widgets -> Caffeine Quick Toggle."
  }
}
