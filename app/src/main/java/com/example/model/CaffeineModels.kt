package com.example.model

enum class CaffeineDuration(
  val id: String,
  val label: String,
  val shortLabel: String,
  val durationMillis: Long?,
) {
  FIFTEEN_MIN(id = "15m", label = "15 Minutes", shortLabel = "15m", durationMillis = 15 * 60 * 1000L),
  THIRTY_MIN(id = "30m", label = "30 Minutes", shortLabel = "30m", durationMillis = 30 * 60 * 1000L),
  FORTY_FIVE_MIN(
    id = "45m",
    label = "45 Minutes",
    shortLabel = "45m",
    durationMillis = 45 * 60 * 1000L,
  ),
  ONE_HOUR(id = "1h", label = "1 Hour", shortLabel = "1h", durationMillis = 60 * 60 * 1000L),
  INFINITE(id = "inf", label = "Infinite", shortLabel = "∞", durationMillis = null);

  fun increaseDuration(): CaffeineDuration =
    when (this) {
      FIFTEEN_MIN -> THIRTY_MIN
      THIRTY_MIN -> FORTY_FIVE_MIN
      FORTY_FIVE_MIN -> ONE_HOUR
      ONE_HOUR -> INFINITE
      INFINITE -> INFINITE
    }

  fun decreaseDuration(): CaffeineDuration =
    when (this) {
      INFINITE -> ONE_HOUR
      ONE_HOUR -> FORTY_FIVE_MIN
      FORTY_FIVE_MIN -> THIRTY_MIN
      THIRTY_MIN -> FIFTEEN_MIN
      FIFTEEN_MIN -> FIFTEEN_MIN
    }

  fun nextInCycleOrNull(): CaffeineDuration? =
    when (this) {
      FIFTEEN_MIN -> THIRTY_MIN
      THIRTY_MIN -> FORTY_FIVE_MIN
      FORTY_FIVE_MIN -> ONE_HOUR
      ONE_HOUR -> INFINITE
      INFINITE -> null
    }

  companion object {
    fun fromId(id: String?): CaffeineDuration =
      entries.firstOrNull { it.id == id } ?: FIFTEEN_MIN
  }
}

enum class QuickTileMode(
  val id: String,
  val shortLabel: String,
  val description: String,
) {
  TOGGLE(
    id = "toggle",
    shortLabel = "TOGGLE",
    description = "Single tap turns Caffeine ON/OFF · Long-press opens time dialog",
  ),
  CYCLE_1X1(
    id = "cycle_1x1",
    shortLabel = "1×1 CYCLE",
    description = "Tap cycles 15m → 30m → 45m → 1h → ∞ → Off · Long-press opens dialog",
  ),
  DIALOG_2X1(
    id = "dialog_2x1",
    shortLabel = "DIALOG",
    description = "Tap or long-press opens time picker & ON/OFF dialog",
  );

  companion object {
    fun fromId(id: String?): QuickTileMode =
      entries.firstOrNull { it.id == id } ?: TOGGLE
  }
}

enum class ThemeMode(val label: String) {
  DARK("OLED Dark"),
  LIGHT("Nothing Light"),
  SYSTEM("System"),
}

enum class AppVisualStyle(
  val id: String,
  val label: String,
  val shortLabel: String,
  val description: String,
) {
  MATERIAL_3(
    id = "material_3",
    label = "Modern Material 3",
    shortLabel = "MATERIAL 3",
    description = "Soft expressive sans, rounded tonal surfaces & red accents",
  ),
  NOTHING(
    id = "nothing",
    label = "Nothing Style",
    shortLabel = "NOTHING",
    description = "Classic dot-matrix numerals, hairline borders & Glyph dial",
  );

  companion object {
    fun fromId(id: String?): AppVisualStyle =
      entries.firstOrNull { it.id == id } ?: MATERIAL_3
  }
}

data class CaffeineState(
  val isActive: Boolean = false,
  val selectedDuration: CaffeineDuration = CaffeineDuration.FIFTEEN_MIN,
  val activeDuration: CaffeineDuration? = null,
  val endTimeElapsedMs: Long? = null,
  val totalSessionDurationMs: Long? = null,
  val remainingMs: Long? = null,
  val autoStopOnScreenOff: Boolean = true,
  val lowBatteryGuardPercent: Int = 15,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val appVisualStyle: AppVisualStyle = AppVisualStyle.MATERIAL_3,
  val quickTileMode: QuickTileMode = QuickTileMode.TOGGLE,
  val totalSessionsCompleted: Int = 0,
  val contributionAdsWatchedCount: Int = 0,
  val contributorSettings: ContributorProfileSettings = ContributorProfileSettings(),
) {
  val progressFraction: Float
    get() {
      if (!isActive) return 0f
      val total = totalSessionDurationMs ?: return 1f
      val remaining = remainingMs ?: return 0f
      if (total <= 0L) return 0f
      return (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

data class DeviceTelemetry(
  val batteryPercent: Int = 100,
  val isCharging: Boolean = false,
  val systemTimeoutSeconds: Int = 30,
  val deviceLabel: String = "Nothing Phone (3)",
  val isNothingDevice: Boolean = false,
)

fun formatRemainingTime(millis: Long?): String {
  if (millis == null) return "∞"
  val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format("%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%02d:%02d", minutes, seconds)
  }
}

fun formatSystemTimeout(seconds: Int): String {
  if (seconds <= 0) return "Unknown"
  return if (seconds >= 60) {
    val mins = seconds / 60
    val rem = seconds % 60
    if (rem == 0) "${mins}m" else "${mins}m ${rem}s"
  } else {
    "${seconds}s"
  }
}
