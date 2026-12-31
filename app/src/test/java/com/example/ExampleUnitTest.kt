package com.example

import com.example.model.AppVisualStyle
import com.example.model.CONTRIBUTION_THANK_YOU_MESSAGES
import com.example.model.CaffeineDuration
import com.example.model.QuickTileMode
import com.example.model.formatCompactCount
import com.example.model.formatCompactUsdFromCents
import com.example.model.formatExactCount
import com.example.model.formatRemainingTime
import com.example.model.pickRandomThankYouMessage
import com.example.util.UrlSafety
import com.example.util.UrlValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

  @Test
  fun contributor_number_formatters_shorten_and_preserve_exact_counts() {
    assertEquals("999", formatCompactCount(999))
    assertEquals("1k", formatCompactCount(1_000))
    assertEquals("1.3k", formatCompactCount(1_250))
    assertEquals("1.5m", formatCompactCount(1_500_000))
    assertEquals("2b", formatCompactCount(2_000_000_000))

    assertEquals("5", formatCompactUsdFromCents(500))
    assertEquals("5.5", formatCompactUsdFromCents(550))
    assertEquals("1.5k", formatCompactUsdFromCents(150_000))
    assertEquals("2.4m", formatCompactUsdFromCents(240_000_000))

    assertEquals("1,250", formatExactCount(1_250))
    assertEquals("1,000,042", formatExactCount(1_000_042))
  }

  @Test
  fun thank_you_messages_have_at_least_fifteen_varied_entries() {
    assertTrue(CONTRIBUTION_THANK_YOU_MESSAGES.size >= 15)
    assertEquals(CONTRIBUTION_THANK_YOU_MESSAGES.size, CONTRIBUTION_THANK_YOU_MESSAGES.toSet().size)
    val (idx1, msg1) = pickRandomThankYouMessage(null)
    val (idx2, msg2) = pickRandomThankYouMessage(idx1)
    assertTrue(msg1.isNotBlank() && msg2.isNotBlank())
    assertTrue(idx1 != idx2)
  }

  @Test
  fun url_safety_allows_https_normalizes_and_blocks_sensitive_or_private_hosts() {
    val valid = UrlSafety.validateAndNormalize("https://www.github.com/MrSIHAB/?utm_source=app&fbclid=123")
    assertEquals(UrlValidationResult.Valid("https://github.com/MrSIHAB"), valid)

    assertTrue(UrlSafety.validateAndNormalize("http://example.com") is UrlValidationResult.Invalid)
    assertTrue(UrlSafety.validateAndNormalize("https://pornhub.com/video") is UrlValidationResult.Invalid)
    assertTrue(UrlSafety.validateAndNormalize("https://sub.onlyfans.com/me") is UrlValidationResult.Invalid)
    assertTrue(UrlSafety.validateAndNormalize("https://localhost/admin") is UrlValidationResult.Invalid)
    assertTrue(UrlSafety.validateAndNormalize("https://192.168.1.1/panel") is UrlValidationResult.Invalid)

    assertTrue(UrlSafety.isSupportedSocialUrl("https://github.com/MrSIHAB"))
    assertTrue(UrlSafety.isSupportedSocialUrl("https://www.reddit.com/user/test"))
    assertFalse(UrlSafety.isSupportedSocialUrl("https://example.com/profile"))
  }
}
