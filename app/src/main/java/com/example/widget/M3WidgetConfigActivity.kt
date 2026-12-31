package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CaffeineRepository
import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.ui.components.M3ExpressiveWidgetPreview
import com.example.ui.theme.CaffeineTheme
import com.example.ui.theme.NothingRed

class M3WidgetConfigActivity : ComponentActivity() {

  private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Default to CANCELED if user backs out before confirming placement
    setResult(RESULT_CANCELED)

    appWidgetId =
      intent?.extras?.getInt(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID,
      ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val repository = CaffeineRepository.getInstance(applicationContext)
    val initialDuration = repository.getM3WidgetDuration(appWidgetId)

    setContent {
      CaffeineTheme(visualStyle = AppVisualStyle.MATERIAL_3) {
        M3WidgetConfigScreen(
          initialDuration = initialDuration,
          onCancel = {
            setResult(RESULT_CANCELED)
            finish()
          },
          onSave = { selectedDuration ->
            repository.setM3WidgetDuration(appWidgetId, selectedDuration)
            M3WidgetProvider.updateSingleWidget(applicationContext, appWidgetId)
            val resultIntent =
              Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
              }
            setResult(RESULT_OK, resultIntent)
            finish()
          },
        )
      }
    }
  }
}

@Composable
private fun M3WidgetConfigScreen(
  initialDuration: CaffeineDuration,
  onCancel: () -> Unit,
  onSave: (CaffeineDuration) -> Unit,
) {
  var selectedDurationId by rememberSaveable { mutableStateOf(initialDuration.id) }
  val selectedDuration = CaffeineDuration.fromId(selectedDurationId)
  var previewActive by rememberSaveable { mutableStateOf(false) }
  val haptic = LocalHapticFeedback.current
  val isDark = isSystemInDarkTheme()

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Configure Widget",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Choose the duration this 2×2 toggle activates. Tap the preview to check active state.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewActive = !previewActive
              }
              .padding(vertical = 28.dp)
              .testTag("m3_widget_config_preview"),
          contentAlignment = Alignment.Center,
        ) {
          M3ExpressiveWidgetPreview(
            durationLabel = selectedDuration.shortLabel,
            isActive = previewActive,
            progressFraction = if (previewActive) 0.72f else 0f,
            isInfiniteMode = selectedDuration == CaffeineDuration.INFINITE,
            isDark = isDark,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Widget duration",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CaffeineDuration.entries.forEach { preset ->
              val selected = preset == selectedDuration
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(
                      if (selected) NothingRed
                      else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .clickable {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedDurationId = preset.id
                    }
                    .testTag("m3_config_preset_${preset.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = preset.shortLabel,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) Color.White
                    else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
            }
          }
          Text(
            text =
              "Stays synced whenever Caffeine is active for any duration. Tap while running to stop, or long-press anytime to reconfigure.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onCancel,
          shape = CircleShape,
          modifier = Modifier.weight(1f).height(52.dp).testTag("m3_config_cancel"),
        ) {
          Text("Cancel", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.width(0.dp))
        Button(
          onClick = { onSave(selectedDuration) },
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = NothingRed,
              contentColor = Color.White,
            ),
          contentPadding = PaddingValues(horizontal = 20.dp),
          modifier = Modifier.weight(1.4f).height(52.dp).testTag("m3_config_save"),
        ) {
          Text(
            text = "Save ${selectedDuration.shortLabel}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
