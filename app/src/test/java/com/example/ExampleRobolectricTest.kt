package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CaffeineRepository
import com.example.model.CaffeineDuration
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
}
