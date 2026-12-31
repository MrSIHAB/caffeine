package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CaffeineRepository
import com.example.data.ContributorsApiClient
import com.example.model.AppVisualStyle
import com.example.model.AvatarLookupResult
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.ContributorProfileSettings
import com.example.model.ContributorsUiState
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
  private val contributorsApi = ContributorsApiClient(appContext)

  val state: StateFlow<CaffeineState> = repository.state

  private val _contributorsState =
    MutableStateFlow(
      ContributorsUiState(
        isBackendConfigured = contributorsApi.isConfigured,
        patreonContributors = contributorsApi.readCachedPatreon()?.contributors.orEmpty(),
        patreonConfigured = contributorsApi.readCachedPatreon()?.configured ?: false,
        adContributors = contributorsApi.readCachedAdContributors().orEmpty(),
      ),
    )
  val contributorsState: StateFlow<ContributorsUiState> = _contributorsState.asStateFlow()

  private val _telemetry = MutableStateFlow(repository.readDeviceTelemetry(appContext))
  val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

  private val _activeWidgetCount = MutableStateFlow(readWidgetCount())
  val activeWidgetCount: StateFlow<Int> = _activeWidgetCount.asStateFlow()

  private val _activeM3WidgetCount = MutableStateFlow(readM3WidgetCount())
  val activeM3WidgetCount: StateFlow<Int> = _activeM3WidgetCount.asStateFlow()

  private var pollingJob: Job? = null
  private var initialContributorsLoaded = false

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
    val count = repository.incrementContributionAdsWatched()
    refreshMyAdProfileAfterReward()
    return count
  }

  fun markAdSettingsOpened() {
    repository.markAdSettingsOpened()
  }

  fun saveContributorSettings(settings: ContributorProfileSettings) {
    repository.updateContributorSettings(settings)
    if (settings.isAnonymous) {
      _contributorsState.value = _contributorsState.value.copy(myAdProfile = null)
    } else if (contributorsApi.isConfigured) {
      loadContributors(forceRefresh = true)
    }
  }

  suspend fun prepareAdIntentIfNeeded(): Result<String?> {
    val settings = state.value.contributorSettings
    if (settings.isAnonymous || settings.displayName.isBlank() || settings.redirectUrl.isBlank()) {
      return Result.success(null)
    }
    if (!contributorsApi.isConfigured) {
      return Result.success(null)
    }
    return contributorsApi.createAdIntent(
      displayName = settings.displayName,
      redirectUrl = settings.redirectUrl,
      imageUrl = settings.imageUrl.takeIf { it.isNotBlank() },
    )
  }

  suspend fun resolveSocialAvatar(profileUrl: String): Result<AvatarLookupResult> {
    return contributorsApi.resolveSocialAvatar(profileUrl)
  }

  fun ensureContributorsLoaded() {
    if (!initialContributorsLoaded) {
      initialContributorsLoaded = true
      loadContributors(forceRefresh = false)
    }
  }

  fun loadContributors(forceRefresh: Boolean = true) {
    if (!contributorsApi.isConfigured) {
      _contributorsState.value =
        _contributorsState.value.copy(
          isBackendConfigured = false,
          isLoadingAdContributors = false,
          isLoadingPatreon = false,
        )
      return
    }

    val settings = state.value.contributorSettings
    val myRedirectUrl =
      if (!settings.isAnonymous && settings.redirectUrl.isNotBlank()) settings.redirectUrl else null

    // Fetch Patreon Top 10 (respect cache unless forced)
    val cachedPatreon = if (forceRefresh) null else contributorsApi.readCachedPatreon()
    if (cachedPatreon != null) {
      _contributorsState.value =
        _contributorsState.value.copy(
          patreonConfigured = cachedPatreon.configured,
          patreonContributors = cachedPatreon.contributors,
          isLoadingPatreon = false,
        )
    } else {
      viewModelScope.launch {
        _contributorsState.value = _contributorsState.value.copy(isLoadingPatreon = true)
        val res = contributorsApi.fetchPatreonContributors()
        res.onSuccess { patreon ->
          _contributorsState.value =
            _contributorsState.value.copy(
              isLoadingPatreon = false,
              patreonConfigured = patreon.configured,
              patreonContributors = patreon.contributors,
            )
        }.onFailure {
          _contributorsState.value = _contributorsState.value.copy(isLoadingPatreon = false)
        }
      }
    }

    // Fetch first 20 ad contributors + real-time personal record in ONE call
    viewModelScope.launch {
      _contributorsState.value =
        _contributorsState.value.copy(isLoadingAdContributors = true, errorMessage = null)
      val res = contributorsApi.fetchContributorsPage(offset = 0, limit = 20, myRedirectUrl = myRedirectUrl)
      res.onSuccess { page ->
        contributorsApi.saveCachedAdContributors(page.contributors)
        _contributorsState.value =
          _contributorsState.value.copy(
            isLoadingAdContributors = false,
            adContributors = page.contributors,
            hasMoreAdContributors = page.hasMore && page.contributors.size < 100,
            myAdProfile = if (myRedirectUrl != null) page.myProfile else null,
            errorMessage = null,
          )
      }.onFailure { err ->
        _contributorsState.value =
          _contributorsState.value.copy(
            isLoadingAdContributors = false,
            errorMessage = err.message,
          )
      }
    }
  }

  fun loadMoreAdContributors() {
    val current = _contributorsState.value
    if (current.isLoadingMore || !current.hasMoreAdContributors || current.adContributors.size >= 100) {
      return
    }
    if (!contributorsApi.isConfigured) return

    val offset = current.adContributors.size
    val remainingToCap = (100 - offset).coerceAtLeast(1)
    val limit = remainingToCap.coerceAtMost(20)

    viewModelScope.launch {
      _contributorsState.value = _contributorsState.value.copy(isLoadingMore = true)
      val res = contributorsApi.fetchContributorsPage(offset = offset, limit = limit, myRedirectUrl = null)
      res.onSuccess { page ->
        val merged =
          (_contributorsState.value.adContributors + page.contributors)
            .distinctBy { it.redirectUrl }
            .take(100)
        contributorsApi.saveCachedAdContributors(merged)
        _contributorsState.value =
          _contributorsState.value.copy(
            isLoadingMore = false,
            adContributors = merged,
            hasMoreAdContributors = page.hasMore && merged.size < 100 && page.contributors.isNotEmpty(),
          )
      }.onFailure {
        _contributorsState.value = _contributorsState.value.copy(isLoadingMore = false)
      }
    }
  }

  private fun refreshMyAdProfileAfterReward() {
    val settings = state.value.contributorSettings
    if (settings.isAnonymous || settings.redirectUrl.isBlank() || !contributorsApi.isConfigured) {
      return
    }
    viewModelScope.launch {
      // Allow brief moment for Google's SSV webhook to hit Cloudflare Worker
      delay(1500L)
      loadContributors(forceRefresh = true)
      delay(3500L)
      val fresh = contributorsApi.fetchContributorsPage(offset = 0, limit = 20, myRedirectUrl = settings.redirectUrl)
      fresh.onSuccess { page ->
        contributorsApi.saveCachedAdContributors(page.contributors)
        _contributorsState.value =
          _contributorsState.value.copy(
            adContributors = page.contributors,
            hasMoreAdContributors = page.hasMore && page.contributors.size < 100,
            myAdProfile = page.myProfile,
          )
      }
    }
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
