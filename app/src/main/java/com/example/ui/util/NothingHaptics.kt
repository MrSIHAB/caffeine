package com.example.ui.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

object NothingHaptics {

  /**
   * Crisp linear-motor mechanical detent for duration stepping (swipe left/right or preset dial).
   * Fires a tight tick for valid steps and a tactile boundary reject bump at 15m / ∞ limits.
   */
  fun performSwipeDetent(view: View, hitBoundary: Boolean) {
    val constant =
      when {
        hitBoundary && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
          HapticFeedbackConstants.REJECT
        hitBoundary -> HapticFeedbackConstants.LONG_PRESS
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
          HapticFeedbackConstants.SEGMENT_TICK
        else -> HapticFeedbackConstants.CLOCK_TICK
      }
    view.performHapticFeedback(constant)
  }

  /**
   * Tactile switch click when toggling Caffeine heating ON or OFF.
   */
  fun performHeatingToggle(view: View, turningOn: Boolean) {
    val constant =
      when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
          if (turningOn) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
          if (turningOn) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
        else -> HapticFeedbackConstants.VIRTUAL_KEY
      }
    view.performHapticFeedback(constant)
  }

  /**
   * Hardware vibration pulse for Home Screen AppWidget taps (where no Compose View is attached).
   */
  @Suppress("DEPRECATION")
  fun performWidgetTapVibration(context: Context, turningOn: Boolean) {
    try {
      val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val manager =
            context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          manager?.defaultVibrator
        } else {
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

      if (vibrator == null || !vibrator.hasVibrator()) return

      when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
          val effectId =
            if (turningOn) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK
          vibrator.vibrate(VibrationEffect.createPredefined(effectId))
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
          vibrator.vibrate(
            VibrationEffect.createOneShot(if (turningOn) 18L else 12L, VibrationEffect.DEFAULT_AMPLITUDE)
          )
        }
        else -> {
          vibrator.vibrate(if (turningOn) 18L else 12L)
        }
      }
    } catch (_: Exception) {
    }
  }
}
