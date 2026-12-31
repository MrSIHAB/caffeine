package com.example.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.ContributorProfileSettings
import com.example.model.DeviceTelemetry
import com.example.model.QuickTileMode
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CaffeineRepository private constructor(context: Context) {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _state = MutableStateFlow(loadInitialState())
  val state: StateFlow<CaffeineState> = _state.asStateFlow()

  private fun loadInitialState(): CaffeineState {
    val selected = CaffeineDuration.fromId(prefs.getString(KEY_SELECTED_DURATION, null))
    val autoStop = prefs.getBoolean(KEY_AUTO_STOP_SCREEN_OFF, true)
    val lowBattery = prefs.getInt(KEY_LOW_BATTERY_GUARD, 15)
    val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
    val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
    val visualStyle = AppVisualStyle.fromId(prefs.getString(KEY_APP_VISUAL_STYLE, null))
    val quickTileMode = QuickTileMode.fromId(prefs.getString(KEY_QUICK_TILE_MODE, null))
    val sessions = prefs.getInt(KEY_SESSIONS_COUNT, 0)
    val adsWatched = prefs.getInt(KEY_CONTRIBUTION_ADS_WATCHED, 0)
    val contributorSettings =
      ContributorProfileSettings(
        isAnonymous = prefs.getBoolean(KEY_CONTRIB_ANONYMOUS, true),
        hasOpenedAdSettings = prefs.getBoolean(KEY_CONTRIB_SETTINGS_OPENED, false),
        displayName = prefs.getString(KEY_CONTRIB_NAME, "").orEmpty(),
        redirectUrl = prefs.getString(KEY_CONTRIB_REDIRECT_URL, "").orEmpty(),
        imageUrl = prefs.getString(KEY_CONTRIB_IMAGE_URL, "").orEmpty(),
      )

    val wasActive = prefs.getBoolean(KEY_IS_ACTIVE, false)
    val activeId = prefs.getString(KEY_ACTIVE_DURATION, null)
    val endTime = if (prefs.contains(KEY_END_TIME_ELAPSED)) prefs.getLong(KEY_END_TIME_ELAPSED, -1L) else -1L
    val totalMs = if (prefs.contains(KEY_TOTAL_DURATION_MS)) prefs.getLong(KEY_TOTAL_DURATION_MS, -1L) else -1L

    val activeDuration = if (wasActive && activeId != null) CaffeineDuration.fromId(activeId) else null
    val now = SystemClock.elapsedRealtime()
    val validEnd = if (endTime > 0L) endTime else null
    val remaining = when {
      !wasActive || activeDuration == null -> null
      activeDuration == CaffeineDuration.INFINITE -> null
      validEnd != null && validEnd > now -> validEnd - now
      else -> 0L
    }
    val stillActive =
      wasActive && activeDuration != null && (activeDuration == CaffeineDuration.INFINITE || (remaining != null && remaining > 0L))

    return CaffeineState(
      isActive = stillActive,
      selectedDuration = selected,
      activeDuration = if (stillActive) activeDuration else null,
      endTimeElapsedMs = if (stillActive && activeDuration != CaffeineDuration.INFINITE) validEnd else null,
      totalSessionDurationMs = if (stillActive && totalMs > 0L) totalMs else null,
      remainingMs = if (stillActive) remaining else null,
      autoStopOnScreenOff = autoStop,
      lowBatteryGuardPercent = lowBattery,
      themeMode = themeMode,
      appVisualStyle = visualStyle,
      quickTileMode = quickTileMode,
      totalSessionsCompleted = sessions,
      contributionAdsWatchedCount = adsWatched,
      contributorSettings = contributorSettings,
    )
  }

  @Synchronized
  fun selectDuration(duration: CaffeineDuration) {
    prefs.edit().putString(KEY_SELECTED_DURATION, duration.id).apply()
    _state.value = _state.value.copy(selectedDuration = duration)
  }

  @Synchronized
  fun activate(
    duration: CaffeineDuration,
    nowElapsedMs: Long = SystemClock.elapsedRealtime(),
  ): CaffeineState {
    val durationMs = duration.durationMillis
    val endElapsed = durationMs?.let { nowElapsedMs + it }
    val newSessions = _state.value.totalSessionsCompleted + 1

    prefs.edit()
      .putBoolean(KEY_IS_ACTIVE, true)
      .putString(KEY_SELECTED_DURATION, duration.id)
      .putString(KEY_ACTIVE_DURATION, duration.id)
      .putInt(KEY_SESSIONS_COUNT, newSessions)
      .apply {
        if (endElapsed != null && durationMs != null) {
          putLong(KEY_END_TIME_ELAPSED, endElapsed)
          putLong(KEY_TOTAL_DURATION_MS, durationMs)
        } else {
          remove(KEY_END_TIME_ELAPSED)
          remove(KEY_TOTAL_DURATION_MS)
        }
      }
      .apply()

    val updated = _state.value.copy(
      isActive = true,
      selectedDuration = duration,
      activeDuration = duration,
      endTimeElapsedMs = endElapsed,
      totalSessionDurationMs = durationMs,
      remainingMs = durationMs,
      totalSessionsCompleted = newSessions,
    )
    _state.value = updated
    return updated
  }

  @Synchronized
  fun extendByMinutes(
    minutes: Int,
    nowElapsedMs: Long = SystemClock.elapsedRealtime(),
  ): CaffeineState {
    val current = _state.value
    if (!current.isActive || current.activeDuration == CaffeineDuration.INFINITE) {
      return current
    }
    val extraMs = minutes * 60 * 1000L
    val currentEnd = current.endTimeElapsedMs ?: nowElapsedMs
    val newEnd = currentEnd.coerceAtLeast(nowElapsedMs) + extraMs
    val newRemaining = (newEnd - nowElapsedMs).coerceAtLeast(0L)
    val newTotal = ((current.totalSessionDurationMs ?: newRemaining) + extraMs).coerceAtLeast(newRemaining)

    prefs.edit()
      .putLong(KEY_END_TIME_ELAPSED, newEnd)
      .putLong(KEY_TOTAL_DURATION_MS, newTotal)
      .apply()

    val updated = current.copy(
      endTimeElapsedMs = newEnd,
      totalSessionDurationMs = newTotal,
      remainingMs = newRemaining,
    )
    _state.value = updated
    return updated
  }

  @Synchronized
  fun tick(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Boolean {
    val current = _state.value
    if (!current.isActive) return false
    if (current.activeDuration == CaffeineDuration.INFINITE) {
      if (current.remainingMs != null) {
        _state.value = current.copy(remainingMs = null)
      }
      return true
    }
    val end = current.endTimeElapsedMs ?: return false
    val remaining = end - nowElapsedMs
    if (remaining <= 0L) {
      deactivate()
      return false
    }
    _state.value = current.copy(remainingMs = remaining)
    return true
  }

  @Synchronized
  fun deactivate(): CaffeineState {
    prefs.edit()
      .putBoolean(KEY_IS_ACTIVE, false)
      .remove(KEY_ACTIVE_DURATION)
      .remove(KEY_END_TIME_ELAPSED)
      .remove(KEY_TOTAL_DURATION_MS)
      .apply()

    val updated = _state.value.copy(
      isActive = false,
      activeDuration = null,
      endTimeElapsedMs = null,
      totalSessionDurationMs = null,
      remainingMs = null,
    )
    _state.value = updated
    return updated
  }

  @Synchronized
  fun setAutoStopOnScreenOff(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_AUTO_STOP_SCREEN_OFF, enabled).apply()
    _state.value = _state.value.copy(autoStopOnScreenOff = enabled)
  }

  @Synchronized
  fun setLowBatteryGuardPercent(percent: Int) {
    prefs.edit().putInt(KEY_LOW_BATTERY_GUARD, percent).apply()
    _state.value = _state.value.copy(lowBatteryGuardPercent = percent)
  }

  @Synchronized
  fun setThemeMode(mode: ThemeMode) {
    prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    _state.value = _state.value.copy(themeMode = mode)
  }

  @Synchronized
  fun setQuickTileMode(mode: QuickTileMode) {
    prefs.edit().putString(KEY_QUICK_TILE_MODE, mode.id).apply()
    _state.value = _state.value.copy(quickTileMode = mode)
  }

  @Synchronized
  fun setAppVisualStyle(style: AppVisualStyle) {
    prefs.edit().putString(KEY_APP_VISUAL_STYLE, style.id).apply()
    _state.value = _state.value.copy(appVisualStyle = style)
  }

  @Synchronized
  fun incrementContributionAdsWatched(): Int {
    val updatedCount = _state.value.contributionAdsWatchedCount + 1
    prefs.edit().putInt(KEY_CONTRIBUTION_ADS_WATCHED, updatedCount).apply()
    _state.value = _state.value.copy(contributionAdsWatchedCount = updatedCount)
    return updatedCount
  }

  @Synchronized
  fun markAdSettingsOpened() {
    val updated = _state.value.contributorSettings.copy(hasOpenedAdSettings = true)
    prefs.edit().putBoolean(KEY_CONTRIB_SETTINGS_OPENED, true).apply()
    _state.value = _state.value.copy(contributorSettings = updated)
  }

  @Synchronized
  fun updateContributorSettings(settings: ContributorProfileSettings) {
    val saved = settings.copy(hasOpenedAdSettings = true)
    prefs.edit()
      .putBoolean(KEY_CONTRIB_ANONYMOUS, saved.isAnonymous)
      .putBoolean(KEY_CONTRIB_SETTINGS_OPENED, true)
      .putString(KEY_CONTRIB_NAME, saved.displayName)
      .putString(KEY_CONTRIB_REDIRECT_URL, saved.redirectUrl)
      .putString(KEY_CONTRIB_IMAGE_URL, saved.imageUrl)
      .apply()
    _state.value = _state.value.copy(contributorSettings = saved)
  }

  fun getM3WidgetDuration(appWidgetId: Int): CaffeineDuration {
    val raw = prefs.getString(m3WidgetKey(appWidgetId), null)
    return CaffeineDuration.fromId(raw)
  }

  fun setM3WidgetDuration(appWidgetId: Int, duration: CaffeineDuration) {
    prefs.edit().putString(m3WidgetKey(appWidgetId), duration.id).apply()
  }

  fun removeM3WidgetDuration(appWidgetId: Int) {
    prefs.edit().remove(m3WidgetKey(appWidgetId)).apply()
  }

  private fun m3WidgetKey(appWidgetId: Int): String = "$KEY_M3_WIDGET_PREFIX$appWidgetId"

  fun readDeviceTelemetry(context: Context): DeviceTelemetry {
    val batteryIntent =
      context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPercent =
      if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    val timeoutMs =
      try {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000)
      } catch (_: Exception) {
        30_000
      }

    val manufacturer = Build.MANUFACTURER.orEmpty()
    val model = Build.MODEL.orEmpty()
    val isNothing = manufacturer.equals("Nothing", ignoreCase = true) ||
      model.contains("Nothing", ignoreCase = true) ||
      model.startsWith("A0", ignoreCase = true) // Nothing Phone model codes (A063, A065, A142, etc.)

    val displayModel =
      when {
        model.isBlank() -> "Nothing Phone (3)"
        manufacturer.isNotBlank() && !model.startsWith(manufacturer, ignoreCase = true) ->
          "$manufacturer $model"
        else -> model
      }

    return DeviceTelemetry(
      batteryPercent = batteryPercent,
      isCharging = isCharging,
      systemTimeoutSeconds = (timeoutMs / 1000).coerceAtLeast(1),
      deviceLabel = displayModel,
      isNothingDevice = isNothing,
    )
  }

  companion object {
    private const val PREFS_NAME = "nothing_caffeine_prefs"
    private const val KEY_IS_ACTIVE = "is_active"
    private const val KEY_SELECTED_DURATION = "selected_duration"
    private const val KEY_ACTIVE_DURATION = "active_duration"
    private const val KEY_END_TIME_ELAPSED = "end_time_elapsed"
    private const val KEY_TOTAL_DURATION_MS = "total_duration_ms"
    private const val KEY_AUTO_STOP_SCREEN_OFF = "auto_stop_screen_off"
    private const val KEY_LOW_BATTERY_GUARD = "low_battery_guard"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_APP_VISUAL_STYLE = "app_visual_style"
    private const val KEY_QUICK_TILE_MODE = "quick_tile_mode"
    private const val KEY_SESSIONS_COUNT = "sessions_count"
    private const val KEY_CONTRIBUTION_ADS_WATCHED = "contribution_ads_watched"
    private const val KEY_CONTRIB_ANONYMOUS = "contrib_is_anonymous"
    private const val KEY_CONTRIB_SETTINGS_OPENED = "contrib_settings_opened"
    private const val KEY_CONTRIB_NAME = "contrib_display_name"
    private const val KEY_CONTRIB_REDIRECT_URL = "contrib_redirect_url"
    private const val KEY_CONTRIB_IMAGE_URL = "contrib_image_url"
    private const val KEY_M3_WIDGET_PREFIX = "m3_widget_duration_"

    @Volatile private var instance: CaffeineRepository? = null

    fun getInstance(context: Context): CaffeineRepository {
      return instance ?: synchronized(this) {
        instance ?: CaffeineRepository(context.applicationContext).also { instance = it }
      }
    }
  }
}
