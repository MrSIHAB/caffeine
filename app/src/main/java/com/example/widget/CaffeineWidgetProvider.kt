package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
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
    val state = CaffeineRepository.getInstance(context).state.value
    for (appWidgetId in appWidgetIds) {
      updateWidget(context, appWidgetManager, appWidgetId, state)
    }
  }

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    updateAllWidgets(context)
  }

  companion object {
    fun updateAllWidgets(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, CaffeineWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) return
      val state = CaffeineRepository.getInstance(context).state.value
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
      val shownDuration =
        if (isActive) (state.activeDuration ?: state.selectedDuration) else state.selectedDuration

      val timerInsideCup =
        when {
          !isActive -> shownDuration.shortLabel
          shownDuration == CaffeineDuration.INFINITE -> "∞"
          else -> formatRemainingTime(state.remainingMs)
        }

      // Ultra-minimal Nothing Music Player style: Coffee Cup with draining red coffee + timer inside
      val cupBitmap =
        WidgetCoffeeCupRenderer.renderCoffeeCupBitmap(
          isActive = isActive,
          isInfiniteMode = shownDuration == CaffeineDuration.INFINITE,
          progressFraction = state.progressFraction,
          timerText = timerInsideCup,
        )
      views.setImageViewBitmap(R.id.widget_coffee_toggle, cupBitmap)

      // Single click anywhere on the widget toggles heating ON / OFF
      val togglePendingIntent =
        CaffeineService.buildServicePendingIntent(
          context = context,
          requestCode = 201,
          action = CaffeineService.ACTION_TOGGLE,
          durationId = null,
          fromWidget = true,
        )
      views.setOnClickPendingIntent(R.id.widget_root, togglePendingIntent)
      views.setOnClickPendingIntent(R.id.widget_coffee_toggle, togglePendingIntent)

      // Minimal 5-dot preset indicator at bottom (15m, 30m, 45m, 1h, ∞)
      val dotIds =
        listOf(
          R.id.widget_dot_0,
          R.id.widget_dot_1,
          R.id.widget_dot_2,
          R.id.widget_dot_3,
          R.id.widget_dot_4,
        )
      val activeIdx = CaffeineDuration.entries.indexOf(shownDuration)
      dotIds.forEachIndexed { idx, dotId ->
        views.setImageViewResource(
          dotId,
          if (idx == activeIdx) R.drawable.widget_step_dot_active else R.drawable.widget_step_dot_inactive,
        )
      }

      appWidgetManager.updateAppWidget(appWidgetId, views)
    }
  }
}
