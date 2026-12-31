package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.widget.RemoteViews
import com.example.R
import com.example.data.CaffeineRepository
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.formatRemainingTime
import com.example.service.CaffeineService

class M3WidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    lastRenderSignature = null
    val repository = CaffeineRepository.getInstance(context)
    val state = repository.state.value
    for (appWidgetId in appWidgetIds) {
      updateWidget(context, appWidgetManager, appWidgetId, state, repository)
    }
  }

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    val repository = CaffeineRepository.getInstance(context)
    for (appWidgetId in appWidgetIds) {
      repository.removeM3WidgetDuration(appWidgetId)
    }
    lastRenderSignature = null
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    lastRenderSignature = null
    val repository = CaffeineRepository.getInstance(context)
    updateWidget(context, appWidgetManager, appWidgetId, repository.state.value, repository)
  }

  companion object {
    @Volatile private var lastRenderSignature: String? = null

    private fun isSystemDarkMode(context: Context): Boolean {
      val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
      return nightMask == Configuration.UI_MODE_NIGHT_YES
    }

    fun updateAllWidgets(context: Context, force: Boolean = false) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, M3WidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) {
        lastRenderSignature = null
        return
      }

      val repository = CaffeineRepository.getInstance(context)
      val state = repository.state.value
      val isDark = isSystemDarkMode(context)
      val timerSignature =
        if (state.isActive && state.activeDuration != CaffeineDuration.INFINITE) {
          "${formatRemainingTime(state.remainingMs)}|${(state.progressFraction * 100).toInt()}"
        } else {
          "static"
        }
      val instanceKey = ids.joinToString(",") { "$it:${repository.getM3WidgetDuration(it).id}" }
      val signature = "${state.isActive}|${state.activeDuration?.id}|$timerSignature|$isDark|$instanceKey"

      if (!force && signature == lastRenderSignature) {
        return
      }
      lastRenderSignature = signature

      for (id in ids) {
        updateWidget(context, manager, id, state, repository)
      }
    }

    fun updateSingleWidget(context: Context, appWidgetId: Int) {
      lastRenderSignature = null
      val manager = AppWidgetManager.getInstance(context)
      val repository = CaffeineRepository.getInstance(context)
      updateWidget(context, manager, appWidgetId, repository.state.value, repository)
    }

    private fun updateWidget(
      context: Context,
      appWidgetManager: AppWidgetManager,
      appWidgetId: Int,
      state: CaffeineState,
      repository: CaffeineRepository,
    ) {
      val widgetDuration = repository.getM3WidgetDuration(appWidgetId)
      val isActive = state.isActive
      val shownDuration =
        if (isActive) (state.activeDuration ?: state.selectedDuration) else widgetDuration
      val isInfinite = shownDuration == CaffeineDuration.INFINITE
      val isDark = isSystemDarkMode(context)

      val displayText =
        when {
          !isActive -> widgetDuration.shortLabel
          isInfinite -> "∞"
          else -> formatRemainingTime(state.remainingMs)
        }

      val bitmap = M3WidgetRenderer.renderWidgetBitmap(
        context = context,
        durationText = displayText,
        isActive = isActive,
        isInfiniteMode = isInfinite,
        progressFraction = if (isActive) state.progressFraction else 0f,
        isDark = isDark,
      )

      val views = RemoteViews(context.packageName, R.layout.widget_caffeine_m3)
      views.setImageViewBitmap(R.id.m3_widget_badge_image, bitmap)

      val actionDesc =
        if (isActive) {
          "Stop ${shownDuration.label} Caffeine"
        } else {
          "Keep screen awake for ${widgetDuration.label}"
        }
      views.setContentDescription(R.id.m3_widget_badge_image, actionDesc)

      // Unique requestCode per appWidgetId ensures multiple instances never collide.
      val toggleIntent = CaffeineService.buildServicePendingIntent(
        context = context,
        requestCode = 5000 + appWidgetId,
        action = CaffeineService.ACTION_TOGGLE,
        durationId = widgetDuration.id,
        fromWidget = true,
      )
      views.setOnClickPendingIntent(R.id.m3_widget_root, toggleIntent)
      views.setOnClickPendingIntent(R.id.m3_widget_badge_image, toggleIntent)

      appWidgetManager.updateAppWidget(appWidgetId, views)
    }
  }
}
