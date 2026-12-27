package com.example

import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.model.QuickTileMode
import com.example.model.formatRemainingTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun duration_presets_cover_all_five_requested_options() {
    val entries = CaffeineDuration.entries
    assertEquals(5, entries.size)
    assertEquals(15 * 60 * 1000L, CaffeineDuration.FIFTEEN_MIN.durationMillis)
    assertEquals(30 * 60 * 1000L, CaffeineDuration.THIRTY_MIN.durationMillis)
    assertEquals(45 * 60 * 1000L, CaffeineDuration.FORTY_FIVE_MIN.durationMillis)
    assertEquals(60 * 60 * 1000L, CaffeineDuration.ONE_HOUR.durationMillis)
    assertNull(CaffeineDuration.INFINITE.durationMillis)
  }

  @Test
  fun swipe_stepping_increases_and_decreases_cleanly() {
    var current = CaffeineDuration.FIFTEEN_MIN
    current = current.increaseDuration()
    assertEquals(CaffeineDuration.THIRTY_MIN, current)
    current = current.increaseDuration()
    assertEquals(CaffeineDuration.FORTY_FIVE_MIN, current)
    current = current.increaseDuration()
    assertEquals(CaffeineDuration.ONE_HOUR, current)
    current = current.increaseDuration()
    assertEquals(CaffeineDuration.INFINITE, current)
    // Clamped at Infinite
    assertEquals(CaffeineDuration.INFINITE, current.increaseDuration())

    current = current.decreaseDuration()
    assertEquals(CaffeineDuration.ONE_HOUR, current)
    current = current.decreaseDuration()
    assertEquals(CaffeineDuration.FORTY_FIVE_MIN, current)
    current = current.decreaseDuration()
    assertEquals(CaffeineDuration.THIRTY_MIN, current)
    current = current.decreaseDuration()
    assertEquals(CaffeineDuration.FIFTEEN_MIN, current)
    // Clamped at 15m
    assertEquals(CaffeineDuration.FIFTEEN_MIN, current.decreaseDuration())
  }

  @Test
  fun formatting_outputs_expected_readouts() {
    assertEquals("∞", formatRemainingTime(null))
    assertEquals("15:00", formatRemainingTime(15 * 60 * 1000L))
    assertEquals("1:00:00", formatRemainingTime(60 * 60 * 1000L))
  }

  @Test
  fun quick_tile_mode_defaults_to_toggle_and_resolves_ids() {
    assertEquals(QuickTileMode.TOGGLE, QuickTileMode.fromId(null))
    assertEquals(QuickTileMode.TOGGLE, QuickTileMode.fromId("unknown"))
    assertEquals(QuickTileMode.CYCLE_1X1, QuickTileMode.fromId(QuickTileMode.CYCLE_1X1.id))
    assertEquals(QuickTileMode.DIALOG_2X1, QuickTileMode.fromId(QuickTileMode.DIALOG_2X1.id))
  }

  @Test
  fun app_visual_style_defaults_to_material3_and_resolves_ids() {
    assertEquals(AppVisualStyle.MATERIAL_3, AppVisualStyle.fromId(null))
    assertEquals(AppVisualStyle.MATERIAL_3, AppVisualStyle.fromId("unknown"))
    assertEquals(AppVisualStyle.MATERIAL_3, AppVisualStyle.fromId(AppVisualStyle.MATERIAL_3.id))
    assertEquals(AppVisualStyle.NOTHING, AppVisualStyle.fromId(AppVisualStyle.NOTHING.id))
  }
}
