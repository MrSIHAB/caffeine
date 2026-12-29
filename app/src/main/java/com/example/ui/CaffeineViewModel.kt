package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CaffeineRepository
import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.DeviceTelemetry
import com.example.model.QuickTileMode
import com.example.service.CaffeineService
import com.example.widget.CaffeineWidgetProvider
import com.example.widget.M3WidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CaffeineViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val repository = CaffeineRepository.getInstance(appContext)

  val state: StateFlow<CaffeineState> = repository.state

  private val _telemetry = MutableStateFlow(repository.readDeviceTelemetry(appContext))
  val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

  private val _activeWidgetCount = MutableStateFlow(readWidgetCount())
  val activeWidgetCount: StateFlow<Int> = _activeWidgetCount.asStateFlow()

  private val _activeM3WidgetCount = MutableStateFlow(readM3WidgetCount())
  val activeM3WidgetCount: StateFlow<Int> = _activeM3WidgetCount.asStateFlow()

  private var pollingJob: Job? = null

  fun setForegroundPolling(active: Boolean) {
    if (active) {
      if (pollingJob?.isActive == true) return
      pollingJob =
        viewModelScope.launch {
          while (isActive) {
            _telemetry.value = repository.readDeviceTelemetry(appContext)
            _activeWidgetCount.value = readWidgetCount()
            _activeM3WidgetCount.value = readM3WidgetCount()
            delay(4000L)
          }
        }
    } else {
      pollingJob?.cancel()
      pollingJob = null
    }
  }

  fun onToggleCaffeine() {
    val current = state.value
    if (current.isActive) {
      CaffeineService.stop(appContext)
    } else {
      CaffeineService.startWithDuration(appContext, current.selectedDuration)
    }
  }

  fun onSelectDuration(duration: CaffeineDuration) {
    val current = state.value
    if (current.isActive) {
      if (current.activeDuration == duration) {
        CaffeineService.stop(appContext)
      } else {
        CaffeineService.startWithDuration(appContext, duration)
      }
    } else {
      repository.selectDuration(duration)
      CaffeineWidgetProvider.updateAllWidgets(appContext)
    }
  }

  fun onActivatePresetDirectly(duration: CaffeineDuration) {
    val current = state.value
    if (current.isActive && current.activeDuration == duration) {
      CaffeineService.stop(appContext)
    } else {
      CaffeineService.startWithDuration(appContext, duration)
    }
  }

  fun onIncreaseDuration() {
    val current = state.value
    val base = if (current.isActive) (current.activeDuration ?: current.selectedDuration) else current.selectedDuration
    val next = base.increaseDuration()
    if (next == base) return
    if (current.isActive) {
      CaffeineService.startWithDuration(appContext, next)
    } else {
      repository.selectDuration(next)
      CaffeineWidgetProvider.updateAllWidgets(appContext)
    }
  }

  fun onDecreaseDuration() {
    val current = state.value
    val base = if (current.isActive) (current.activeDuration ?: current.selectedDuration) else current.selectedDuration
    val prev = base.decreaseDuration()
    if (prev == base) return
    if (current.isActive) {
      CaffeineService.startWithDuration(appContext, prev)
    } else {
      repository.selectDuration(prev)
      CaffeineWidgetProvider.updateAllWidgets(appContext)
    }
  }

  fun onExtendFiveMinutes() {
    if (state.value.isActive && state.value.activeDuration != CaffeineDuration.INFINITE) {
      CaffeineService.extendFiveMinutes(appContext)
    }
  }

  fun onToggleAutoStopScreenOff(enabled: Boolean) {
    repository.setAutoStopOnScreenOff(enabled)
  }

  fun onSelectLowBatteryGuard(percent: Int) {
    repository.setLowBatteryGuardPercent(percent)
  }

  fun onSelectQuickTileMode(mode: QuickTileMode) {
    repository.setQuickTileMode(mode)
    CaffeineService.requestTileSync(appContext)
  }

  fun onSelectVisualStyle(style: AppVisualStyle) {
    repository.setAppVisualStyle(style)
  }

  fun onContributionAdWatched(): Int {
    return repository.incrementContributionAdsWatched()
  }

  fun refreshTelemetryAndWidgets() {
    _telemetry.value = repository.readDeviceTelemetry(appContext)
    _activeWidgetCount.value = readWidgetCount()
    _activeM3WidgetCount.value = readM3WidgetCount()
    CaffeineWidgetProvider.updateAllWidgets(appContext)
    M3WidgetProvider.updateAllWidgets(appContext)
  }

  private fun readWidgetCount(): Int {
    return try {
      val manager = AppWidgetManager.getInstance(appContext)
      val component = ComponentName(appContext, CaffeineWidgetProvider::class.java)
      manager.getAppWidgetIds(component).size
    } catch (_: Exception) {
      0
    }
  }

  private fun readM3WidgetCount(): Int {
    return try {
      val manager = AppWidgetManager.getInstance(appContext)
      val component = ComponentName(appContext, M3WidgetProvider::class.java)
      manager.getAppWidgetIds(component).size
    } catch (_: Exception) {
      0
    }
  }
}
