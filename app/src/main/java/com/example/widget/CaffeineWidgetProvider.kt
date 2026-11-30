package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CaffeineRepository
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.formatRemainingTime
import com.example.service.CaffeineService

class CaffeineWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    lastRenderSignature = null
    val state = CaffeineRepository.getInstance(context).state.value
    for (appWidgetId in appWidgetIds) {
      updateWidget(context, appWidgetManager, appWidgetId, state)
    }
  }

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    lastRenderSignature = null
    updateAllWidgets(context)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    lastRenderSignature = null
    val state = CaffeineRepository.getInstance(context).state.value
    updateWidget(context, appWidgetManager, appWidgetId, state)
  }

  companion object {
    @Volatile private var lastRenderSignature: String? = null

    private fun isSystemDarkMode(context: Context): Boolean {
      val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
      return nightMask == Configuration.UI_MODE_NIGHT_YES
    }

    fun updateAllWidgets(context: Context, force: Boolean = false) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, CaffeineWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) {
        lastRenderSignature = null
        return
      }

      val state = CaffeineRepository.getInstance(context).state.value
      val shownDuration =
        if (state.isActive) (state.activeDuration ?: state.selectedDuration)
        else state.selectedDuration
      val isInfiniteMode = shownDuration == CaffeineDuration.INFINITE
      val timerInsideCup =
        when {
          !state.isActive -> shownDuration.shortLabel
          isInfiniteMode -> "∞"
          else -> formatRemainingTime(state.remainingMs)
        }
      val filledRows =
        WidgetCoffeeCupRenderer.computeFilledRows(
          isActive = state.isActive,
          isInfiniteMode = isInfiniteMode,
          progressFraction = state.progressFraction,
        )
      val isDark = isSystemDarkMode(context)
      val signature =
        "${state.isActive}|${shownDuration.id}|$filledRows|$timerInsideCup|$isDark|${ids.size}"
      if (!force && signature == lastRenderSignature) {
        return
      }
      lastRenderSignature = signature

      for (id in ids) {
        updateWidget(context, manager, id, state)
      }
    }

    private fun updateWidget(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetId: Int,
      state: CaffeineState,
    ) {
      val views = RemoteViews(context.packageName, R.layout.widget_caffeine)

      val isActive = state.isActive
      val isDark = isSystemDarkMode(context)
      val shownDuration =
        if (isActive) (state.activeDuration ?: state.selectedDuration) else state.selectedDuration

      views.setInt(
        R.id.widget_root,
        "setBackgroundResource",
        if (isActive) R.drawable.widget_bg_nothing_active else R.drawable.widget_bg_nothing,
      )

      val timerInsideCup =
        when {
          !isActive -> shownDuration.shortLabel
          shownDuration == CaffeineDuration.INFINITE -> "∞"
          else -> formatRemainingTime(state.remainingMs)
        }

      val cupBitmap =
        WidgetCoffeeCupRenderer.renderCoffeeCupBitmap(
          isActive = isActive,
          isInfiniteMode = shownDuration == CaffeineDuration.INFINITE,
          progressFraction = state.progressFraction,
          timerText = timerInsideCup,
          isDark = isDark,
        )
      views.setImageViewBitmap(R.id.widget_cup_slot_0, cupBitmap)
      views.setImageViewBitmap(R.id.widget_cup_slot_1, cupBitmap)

      val togglePendingIntent =
        CaffeineService.buildServicePendingIntent(
          context = context,
          requestCode = 201,
          action = CaffeineService.ACTION_TOGGLE,
          durationId = null,
          fromWidget = true,
        )
      views.setOnClickPendingIntent(R.id.widget_root, togglePendingIntent)
      views.setOnClickPendingIntent(R.id.widget_cup_flipper, togglePendingIntent)
      views.setOnClickPendingIntent(R.id.widget_cup_slot_0, togglePendingIntent)
      views.setOnClickPendingIntent(R.id.widget_cup_slot_1, togglePendingIntent)

      val dotIds =
        intArrayOf(
          R.id.widget_dot_0,
          R.id.widget_dot_1,
          R.id.widget_dot_2,
          R.id.widget_dot_3,
          R.id.widget_dot_4,
        )
      val activeIdx = CaffeineDuration.entries.indexOf(shownDuration)
      for (idx in dotIds.indices) {
        views.setImageViewResource(
          dotIds[idx],
          if (idx == activeIdx) R.drawable.widget_step_dot_active
          else R.drawable.widget_step_dot_inactive,
        )
      }

      val prevDuration = CaffeineDuration.entries[(activeIdx - 1).coerceAtLeast(0)]
      val nextDuration =
        CaffeineDuration.entries[(activeIdx + 1).coerceAtMost(CaffeineDuration.entries.lastIndex)]

      val prevPendingIntent =
        CaffeineService.buildServicePendingIntent(
          context = context,
          requestCode = 202,
          action = CaffeineService.ACTION_SELECT_PRESET,
          durationId = prevDuration.id,
          fromWidget = true,
        )
      val nextPendingIntent =
        CaffeineService.buildServicePendingIntent(
          context = context,
          requestCode = 203,
          action = CaffeineService.ACTION_SELECT_PRESET,
          durationId = nextDuration.id,
          fromWidget = true,
        )
      views.setOnClickPendingIntent(R.id.widget_prev_btn, prevPendingIntent)
      views.setOnClickPendingIntent(R.id.widget_next_btn, nextPendingIntent)

      val chevronEnabled = ContextCompat.getColor(context, R.color.widget_chevron)
      val chevronDisabled = ContextCompat.getColor(context, R.color.widget_chevron_disabled)
      views.setInt(
        R.id.widget_prev_btn,
        "setColorFilter",
        if (activeIdx <= 0) chevronDisabled else chevronEnabled,
      )
      views.setInt(
        R.id.widget_next_btn,
        "setColorFilter",
        if (activeIdx >= CaffeineDuration.entries.lastIndex) chevronDisabled else chevronEnabled,
      )

      appWidgetManager.updateAppWidget(appWidgetId, views)
    }
  }
}
