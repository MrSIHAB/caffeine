package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.DeviceTelemetry
import com.example.model.formatRemainingTime
import com.example.model.formatSystemTimeout
import com.example.ui.components.GlyphMatrixDial
import com.example.ui.components.M3ExpressiveHeroDial
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.NothingRed

@Composable
fun CaffeineHomeScreen(
  state: CaffeineState,
  telemetry: DeviceTelemetry,
  isWideLayout: Boolean,
  onToggleCaffeine: () -> Unit,
  onSelectDuration: (CaffeineDuration) -> Unit,
  onIncreaseDuration: () -> Unit,
  onDecreaseDuration: () -> Unit,
  onExtendFiveMinutes: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  var showHelpDialog by rememberSaveable { mutableStateOf(false) }
  val isM3 = LocalAppVisualStyle.current == AppVisualStyle.MATERIAL_3

  if (showHelpDialog) {
    CaffeineHelpDialog(isM3 = isM3, onDismiss = { showHelpDialog = false })
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = if (isWideLayout) 760.dp else 560.dp).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      TopTelemetryHeader(
        isActive = state.isActive,
        isM3 = isM3,
        deviceLabel =
          if (isM3) {
            if (telemetry.isNothingDevice) telemetry.deviceLabel else "Keep screen awake"
          } else {
            if (telemetry.isNothingDevice) telemetry.deviceLabel.uppercase() else "PHONE (3) PROFILE"
          },
        onOpenHelp = { showHelpDialog = true },
      )

      Spacer(modifier = Modifier.height(if (isM3) 24.dp else 20.dp))

      if (isWideLayout) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            HeroDialSlot(
              isM3 = isM3,
              state = state,
              onToggle = onToggleCaffeine,
              onIncrease = onIncreaseDuration,
              onDecrease = onDecreaseDuration,
            )
          }
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            ReadoutAndActions(
              isM3 = isM3,
              state = state,
              onToggleCaffeine = onToggleCaffeine,
              onSelectDuration = onSelectDuration,
              onExtendFiveMinutes = onExtendFiveMinutes,
            )
          }
        }
      } else {
        HeroDialSlot(
          isM3 = isM3,
          state = state,
          onToggle = onToggleCaffeine,
          onIncrease = onIncreaseDuration,
          onDecrease = onDecreaseDuration,
        )

        Spacer(modifier = Modifier.height(if (isM3) 20.dp else 18.dp))

        ReadoutAndActions(
          isM3 = isM3,
          state = state,
          onToggleCaffeine = onToggleCaffeine,
          onSelectDuration = onSelectDuration,
          onExtendFiveMinutes = onExtendFiveMinutes,
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      TelemetryRow(isM3 = isM3, state = state, telemetry = telemetry)

      Spacer(modifier = Modifier.height(14.dp))

      DeveloperFooterLink(isM3 = isM3)

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun HeroDialSlot(
  isM3: Boolean,
  state: CaffeineState,
  onToggle: () -> Unit,
  onIncrease: () -> Unit,
  onDecrease: () -> Unit,
) {
  if (isM3) {
    M3ExpressiveHeroDial(
      isActive = state.isActive,
      isInfiniteMode = state.activeDuration == CaffeineDuration.INFINITE,
      progressFraction = state.progressFraction,
      onToggle = onToggle,
      onSwipeLeftIncrease = onIncrease,
      onSwipeRightDecrease = onDecrease,
    )
  } else {
    GlyphMatrixDial(
      isActive = state.isActive,
      isInfiniteMode = state.activeDuration == CaffeineDuration.INFINITE,
      progressFraction = state.progressFraction,
      onToggle = onToggle,
      onSwipeLeftIncrease = onIncrease,
      onSwipeRightDecrease = onDecrease,
    )
  }
}

@Composable
private fun DeveloperFooterLink(isM3: Boolean) {
  val uriHandler = LocalUriHandler.current
  Surface(
    shape = CircleShape,
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .clickable {
          try {
            uriHandler.openUri("https://github.com/MrSIHAB")
          } catch (_: Exception) {
          }
        }
        .testTag("home_developer_github_link"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(NothingRed)
      )
      Text(
        text =
          if (isM3) "Shoaib Hossain · github.com/MrSIHAB"
          else "SHOAIB HOSSAIN · GITHUB.COM/MRSIHAB",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
        contentDescription = "Open GitHub profile",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(12.dp),
      )
    }
  }
}

@Composable
private fun TopTelemetryHeader(
  isActive: Boolean,
  isM3: Boolean,
  deviceLabel: String,
  onOpenHelp: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier
              .size(if (isM3) 10.dp else 8.dp)
              .clip(CircleShape)
              .background(if (isActive) NothingRed else MaterialTheme.colorScheme.outline)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isM3) "Caffeine" else "CAFFEINE",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = deviceLabel,
        style = if (isM3) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        shape = CircleShape,
        color =
          when {
            isActive && isM3 -> MaterialTheme.colorScheme.primaryContainer
            isActive -> NothingRed.copy(alpha = 0.16f)
            isM3 -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surface
          },
        border =
          if (isM3) {
            null
          } else {
            BorderStroke(
              width = 1.dp,
              color = if (isActive) NothingRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
            )
          },
      ) {
        Text(
          text =
            if (isM3) {
              if (isActive) "Awake" else "Standby"
            } else {
              if (isActive) "AWAKE" else "STANDBY"
            },
          style = MaterialTheme.typography.labelMedium,
          color = if (isActive) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }

      IconButton(
        onClick = onOpenHelp,
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .then(
              if (isM3) {
                Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
              } else {
                Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
              }
            )
            .testTag("help_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
          contentDescription = "How Caffeine works",
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun CaffeineHelpDialog(isM3: Boolean, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(NothingRed)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isM3) "How Caffeine works" else "HOW CAFFEINE WORKS",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text =
            "Caffeine keeps your screen awake temporarily without changing your system Display Timeout setting.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        HelpStepItem(
          title = if (isM3) "1. Tap dial to toggle" else "1. TAP CUP TO TOGGLE",
          body = "Single-tap the dial, a home widget, or the Start/Stop button to turn keep-awake ON or OFF.",
        )
        HelpStepItem(
          title = if (isM3) "2. Swipe to adjust time" else "2. SWIPE TO ADJUST TIME",
          body = "Swipe left to increase time (15m → 30m → 45m → 1h → ∞) or swipe right to decrease it, or tap any preset.",
        )
        HelpStepItem(
          title = if (isM3) "3. Dual style toggle" else "3. DUAL STYLE TOGGLE",
          body = "Switch anytime between Modern Material 3 and classic Nothing style in Widgets & OS.",
        )
        HelpStepItem(
          title = if (isM3) "4. Configurable 2×2 widgets" else "4. WIDGET & QUICK TILE",
          body = "Add multiple Material 3 Quick Toggle widgets with different durations, or pin the classic Nothing coffee cup widget.",
        )
        HelpStepItem(
          title = if (isM3) "5. Smart safeguards" else "5. AUTO SAFEGUARDS",
          body = "Stops automatically if you lock the screen or when unplugged battery drops below your guard limit.",
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("help_close_button"),
      ) {
        Text(
          text = if (isM3) "Got it" else "GOT IT",
          style = MaterialTheme.typography.labelLarge,
          color = NothingRed,
        )
      }
    },
  )
}

@Composable
private fun HelpStepItem(title: String, body: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun ReadoutAndActions(
  isM3: Boolean,
  state: CaffeineState,
  onToggleCaffeine: () -> Unit,
  onSelectDuration: (CaffeineDuration) -> Unit,
  onExtendFiveMinutes: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val displayReadout =
    if (state.isActive) {
      if (state.activeDuration == CaffeineDuration.INFINITE) "∞"
      else formatRemainingTime(state.remainingMs)
    } else {
      if (state.selectedDuration == CaffeineDuration.INFINITE) "∞"
      else formatRemainingTime(state.selectedDuration.durationMillis)
    }

  val subtitleText =
    if (isM3) {
      when {
        state.isActive && state.activeDuration == CaffeineDuration.INFINITE ->
          "Infinite keep-awake active"
        state.isActive ->
          "Screen staying awake · ${state.activeDuration?.label}"
        else ->
          "Ready · ${state.selectedDuration.label}"
      }
    } else {
      when {
        state.isActive && state.activeDuration == CaffeineDuration.INFINITE ->
          "INFINITE KEEP-AWAKE ACTIVE"
        state.isActive ->
          "SCREEN LOCKED AWAKE · ${state.activeDuration?.label?.uppercase()}"
        else ->
          "READY · ${state.selectedDuration.label.uppercase()}"
      }
    }

  val readoutColor =
    if (state.isActive) MaterialTheme.colorScheme.onBackground
    else MaterialTheme.colorScheme.onSurfaceVariant

  if (isM3) {
    Text(
      text = displayReadout,
      style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
      color = readoutColor,
      textAlign = TextAlign.Center,
      modifier = Modifier.testTag("countdown_readout"),
    )
  } else {
    val colonId = "double_dot_colon"
    val annotatedReadout =
      remember(displayReadout) {
        buildAnnotatedString {
          displayReadout.forEach { ch ->
            if (ch == ':') {
              appendInlineContent(colonId, ":")
            } else {
              append(ch)
            }
          }
        }
      }
    val inlineContent =
      remember(readoutColor) {
        mapOf(
          colonId to
            InlineTextContent(
              Placeholder(
                width = 18.sp,
                height = 44.sp,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
              )
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val dotRadius = (size.minDimension * 0.20f).coerceAtLeast(3f)
                val cx = size.width / 2f
                drawCircle(
                  color = readoutColor,
                  radius = dotRadius,
                  center = Offset(cx, size.height * 0.34f),
                )
                drawCircle(
                  color = readoutColor,
                  radius = dotRadius,
                  center = Offset(cx, size.height * 0.68f),
                )
              }
            }
        )
      }

    Text(
      text = annotatedReadout,
      inlineContent = inlineContent,
      style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
      color = readoutColor,
      textAlign = TextAlign.Center,
      modifier = Modifier.testTag("countdown_readout"),
    )
  }

  Spacer(modifier = Modifier.height(4.dp))

  Text(
    text = subtitleText,
    style = if (isM3) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelMedium,
    color = if (state.isActive) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )

  Spacer(modifier = Modifier.height(20.dp))

  PresetSelectorRow(
    isM3 = isM3,
    state = state,
    onSelectDuration = onSelectDuration,
  )

  Spacer(modifier = Modifier.height(16.dp))

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Button(
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onToggleCaffeine()
      },
      modifier =
        Modifier
          .weight(1f)
          .height(if (isM3) 56.dp else 54.dp)
          .testTag("primary_toggle_button"),
      shape = if (isM3) RoundedCornerShape(28.dp) else CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor =
            when {
              state.isActive -> NothingRed
              isM3 -> MaterialTheme.colorScheme.onBackground
              else -> MaterialTheme.colorScheme.primary
            },
          contentColor =
            when {
              state.isActive -> Color.White
              isM3 -> MaterialTheme.colorScheme.background
              else -> MaterialTheme.colorScheme.onPrimary
            },
        ),
      contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.PowerSettingsNew,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text =
          if (isM3) {
            if (state.isActive) "Stop Caffeine"
            else "Start ${state.selectedDuration.shortLabel}"
          } else {
            if (state.isActive) "STOP CAFFEINE"
            else "START ${state.selectedDuration.shortLabel.uppercase()}"
          },
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    AnimatedVisibility(
      visible = state.isActive && state.activeDuration != CaffeineDuration.INFINITE,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      OutlinedButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onExtendFiveMinutes()
        },
        modifier = Modifier.height(if (isM3) 56.dp else 54.dp).testTag("extend_five_min_button"),
        shape = if (isM3) RoundedCornerShape(28.dp) else CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 16.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (isM3) "5m" else "5M",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun PresetSelectorRow(
  isM3: Boolean,
  state: CaffeineState,
  onSelectDuration: (CaffeineDuration) -> Unit,
) {
  val haptic = LocalHapticFeedback.current

  Surface(
    shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(if (isM3) 14.dp else 12.dp)) {
      Text(
        text = if (isM3) "Duration presets" else "DURATION PRESETS",
        style = if (isM3) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isM3) 8.dp else 6.dp),
      ) {
        CaffeineDuration.entries.forEach { preset ->
          val isCurrentActive = state.isActive && state.activeDuration == preset
          val isSelectedStandby = !state.isActive && state.selectedDuration == preset
          val isHighlighted = isCurrentActive || isSelectedStandby

          val containerColor by
            animateColorAsState(
              targetValue =
                when {
                  isCurrentActive && isM3 -> NothingRed
                  isCurrentActive && preset == CaffeineDuration.INFINITE -> NothingRed
                  isCurrentActive -> MaterialTheme.colorScheme.primary
                  isSelectedStandby && isM3 -> MaterialTheme.colorScheme.primaryContainer
                  isSelectedStandby -> MaterialTheme.colorScheme.surfaceVariant
                  isM3 -> MaterialTheme.colorScheme.surfaceContainerHigh
                  else -> Color.Transparent
                },
              animationSpec = tween(200),
              label = "preset_bg",
            )

          val textColor =
            when {
              isCurrentActive && isM3 -> Color.White
              isCurrentActive && preset == CaffeineDuration.INFINITE -> Color.White
              isCurrentActive -> MaterialTheme.colorScheme.onPrimary
              isSelectedStandby && isM3 -> MaterialTheme.colorScheme.onPrimaryContainer
              isSelectedStandby -> MaterialTheme.colorScheme.onSurface
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

          val borderColor =
            when {
              isM3 -> Color.Transparent
              isCurrentActive -> Color.Transparent
              isSelectedStandby -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
              else -> MaterialTheme.colorScheme.outline
            }

          Box(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(if (isM3 && isHighlighted) RoundedCornerShape(16.dp) else CircleShape)
                .background(containerColor)
                .then(
                  if (!isM3) Modifier.border(1.dp, borderColor, CircleShape)
                  else Modifier
                )
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectDuration(preset)
                }
                .testTag("preset_${preset.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = preset.shortLabel,
              style =
                if (preset == CaffeineDuration.INFINITE) {
                  MaterialTheme.typography.titleLarge
                } else {
                  MaterialTheme.typography.labelLarge
                },
              fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
              color = textColor,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TelemetryRow(
  isM3: Boolean,
  state: CaffeineState,
  telemetry: DeviceTelemetry,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    TelemetryCard(
      modifier = Modifier.weight(1f),
      isM3 = isM3,
      icon = if (telemetry.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
      label = if (isM3) "Battery" else "BATTERY",
      value = "${telemetry.batteryPercent}%",
      subValue =
        if (isM3) {
          when {
            telemetry.isCharging -> "Charging"
            state.lowBatteryGuardPercent > 0 -> "Guard ${state.lowBatteryGuardPercent}%"
            else -> "Guard off"
          }
        } else {
          if (telemetry.isCharging) "CHARGING"
          else if (state.lowBatteryGuardPercent > 0) "GUARD ${state.lowBatteryGuardPercent}%"
          else "GUARD OFF"
        },
      highlightRed = !telemetry.isCharging && telemetry.batteryPercent <= 20,
    )

    TelemetryCard(
      modifier = Modifier.weight(1f),
      isM3 = isM3,
      icon = Icons.Outlined.Timer,
      label = if (isM3) "Timeout" else "SYS TIMEOUT",
      value = formatSystemTimeout(telemetry.systemTimeoutSeconds),
      subValue =
        if (isM3) {
          if (state.isActive) "Overridden" else "Default"
        } else {
          if (state.isActive) "OVERRIDDEN" else "DEFAULT"
        },
      highlightRed = state.isActive,
    )

    TelemetryCard(
      modifier = Modifier.weight(1f),
      isM3 = isM3,
      icon = Icons.Outlined.Bolt,
      label = if (isM3) "Sessions" else "SESSIONS",
      value = state.totalSessionsCompleted.toString(),
      subValue =
        if (isM3) {
          if (state.autoStopOnScreenOff) "Lock stop" else "Manual"
        } else {
          if (state.autoStopOnScreenOff) "LOCK STOP" else "MANUAL"
        },
      highlightRed = false,
    )
  }
}

@Composable
private fun TelemetryCard(
  isM3: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  subValue: String,
  highlightRed: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(if (isM3) 24.dp else 20.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (highlightRed) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subValue,
        style = MaterialTheme.typography.labelSmall,
        color = if (highlightRed) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
