package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CaffeineRepository
import com.example.model.AppVisualStyle
import com.example.model.CaffeineDuration
import com.example.model.ContributorProfileSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Caffeine", appName)
  }

  @Test
  fun `repository activates ticks extends and deactivates finite session`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CaffeineRepository.getInstance(context)
    repo.deactivate()

    val startMs = 1_000_000L
    val active = repo.activate(CaffeineDuration.FIFTEEN_MIN, nowElapsedMs = startMs)
    assertTrue(active.isActive)
    assertEquals(CaffeineDuration.FIFTEEN_MIN, active.activeDuration)
    assertEquals(15 * 60 * 1000L, active.remainingMs)

    // Tick 5 minutes forward
    assertTrue(repo.tick(nowElapsedMs = startMs + 5 * 60 * 1000L))
    assertEquals(10 * 60 * 1000L, repo.state.value.remainingMs)

    // Extend by 5 minutes
    repo.extendByMinutes(5, nowElapsedMs = startMs + 5 * 60 * 1000L)
    assertEquals(15 * 60 * 1000L, repo.state.value.remainingMs)

    // Expire timer
    assertFalse(repo.tick(nowElapsedMs = startMs + 25 * 60 * 1000L))
    assertFalse(repo.state.value.isActive)
  }

  @Test
  fun `repository supports infinite mode without expiration`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CaffeineRepository.getInstance(context)
    val active = repo.activate(CaffeineDuration.INFINITE, nowElapsedMs = 500_000L)
    assertTrue(active.isActive)
    assertNull(active.remainingMs)
    assertTrue(repo.tick(nowElapsedMs = 500_000L + 10 * 60 * 60 * 1000L))
    assertTrue(repo.state.value.isActive)
    repo.deactivate()
  }

  @Test
  fun `repository defaults to material 3 style and toggles cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CaffeineRepository.getInstance(context)
    assertEquals(AppVisualStyle.MATERIAL_3, repo.state.value.appVisualStyle)

    repo.setAppVisualStyle(AppVisualStyle.NOTHING)
    assertEquals(AppVisualStyle.NOTHING, repo.state.value.appVisualStyle)

    repo.setAppVisualStyle(AppVisualStyle.MATERIAL_3)
    assertEquals(AppVisualStyle.MATERIAL_3, repo.state.value.appVisualStyle)
  }

  @Test
  fun `repository stores multiple m3 widget durations independently and cleans up on delete`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CaffeineRepository.getInstance(context)

    repo.setM3WidgetDuration(101, CaffeineDuration.THIRTY_MIN)
    repo.setM3WidgetDuration(202, CaffeineDuration.INFINITE)

    assertEquals(CaffeineDuration.THIRTY_MIN, repo.getM3WidgetDuration(101))
    assertEquals(CaffeineDuration.INFINITE, repo.getM3WidgetDuration(202))
    assertEquals(CaffeineDuration.FIFTEEN_MIN, repo.getM3WidgetDuration(303))

    repo.removeM3WidgetDuration(101)
    assertEquals(CaffeineDuration.FIFTEEN_MIN, repo.getM3WidgetDuration(101))
    assertEquals(CaffeineDuration.INFINITE, repo.getM3WidgetDuration(202))
    repo.removeM3WidgetDuration(202)
  }

  @Test
  fun `repository increments voluntary contribution ads watched counter`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CaffeineRepository.getInstance(context)
    val initial = repo.state.value.contributionAdsWatchedCount

    val first = repo.incrementContributionAdsWatched()
    assertEquals(initial + 1, first)
    assertEquals(first, repo.state.value.contributionAdsWatchedCount)

    val second = repo.incrementContributionAdsWatched()
    assertEquals(initial + 2, second)
    assertEquals(second, repo.state.value.contributionAdsWatchedCount)
  }

  @Test
  fun `repository defaults contributor settings to anonymous and persists changes`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CaffeineRepository.getInstance(context)
    assertTrue(repo.state.value.contributorSettings.isAnonymous)

    val updated =
      ContributorProfileSettings(
        isAnonymous = false,
        hasOpenedAdSettings = true,
        displayName = "Shoaib",
        redirectUrl = "https://github.com/MrSIHAB",
        imageUrl = "https://avatars.githubusercontent.com/u/1",
      )
    repo.updateContributorSettings(updated)
    assertFalse(repo.state.value.contributorSettings.isAnonymous)
    assertTrue(repo.state.value.contributorSettings.hasOpenedAdSettings)
    assertEquals("Shoaib", repo.state.value.contributorSettings.displayName)
    assertEquals("https://github.com/MrSIHAB", repo.state.value.contributorSettings.redirectUrl)

    // Restore anonymous default for clean shared state
    repo.updateContributorSettings(ContributorProfileSettings(isAnonymous = true, hasOpenedAdSettings = false))
  }
}
