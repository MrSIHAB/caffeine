package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

sealed class RewardedAdUiState {
  data object Loading : RewardedAdUiState()
  data object Ready : RewardedAdUiState()
  data object Showing : RewardedAdUiState()
  data class Error(val message: String) : RewardedAdUiState()
}

class RewardedAdController(
  private val adUnitId: String = BuildConfig.ADMOB_REWARDED_UNIT_ID_DEFAULT,
) {

  private val _uiState = MutableStateFlow<RewardedAdUiState>(RewardedAdUiState.Loading)
  val uiState: StateFlow<RewardedAdUiState> = _uiState.asStateFlow()

  private val mainHandler = Handler(Looper.getMainLooper())
  private val isMobileAdsInitializing = AtomicBoolean(false)
  private val isMobileAdsInitialized = AtomicBoolean(false)
  private val isLoading = AtomicBoolean(false)

  @Volatile private var rewardedAd: RewardedAd? = null

  fun initializeAndLoad(context: Context) {
    val appContext = context.applicationContext
    if (adUnitId.isBlank()) {
      _uiState.value = RewardedAdUiState.Error("Ad unit ID is not configured.")
      return
    }
    if (isMobileAdsInitialized.get()) {
      loadAd(appContext)
      return
    }
    if (!isMobileAdsInitializing.compareAndSet(false, true)) {
      return
    }

    _uiState.value = RewardedAdUiState.Loading
    try {
      MobileAds.initialize(appContext) {
        isMobileAdsInitialized.set(true)
        isMobileAdsInitializing.set(false)
        mainHandler.post { loadAd(appContext) }
      }
    } catch (t: Throwable) {
      isMobileAdsInitializing.set(false)
      Log.w(TAG, "Unable to initialize Google Mobile Ads SDK", t)
      _uiState.value = RewardedAdUiState.Error("Ads unavailable right now.")
    }
  }

  fun loadAd(context: Context) {
    val appContext = context.applicationContext
    if (adUnitId.isBlank()) {
      _uiState.value = RewardedAdUiState.Error("Ad unit ID is not configured.")
      return
    }
    if (!isMobileAdsInitialized.get()) {
      initializeAndLoad(appContext)
      return
    }
    if (rewardedAd != null) {
      _uiState.value = RewardedAdUiState.Ready
      return
    }
    if (!isLoading.compareAndSet(false, true)) {
      return
    }

    _uiState.value = RewardedAdUiState.Loading
    try {
      RewardedAd.load(
        appContext,
        adUnitId,
        AdRequest.Builder().build(),
        object : RewardedAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedAd) {
            isLoading.set(false)
            rewardedAd = ad
            _uiState.value = RewardedAdUiState.Ready
          }

          override fun onAdFailedToLoad(loadAdError: LoadAdError) {
            isLoading.set(false)
            rewardedAd = null
            Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
            _uiState.value = RewardedAdUiState.Error("Ad unavailable. Check connection and retry.")
          }
        },
      )
    } catch (t: Throwable) {
      isLoading.set(false)
      rewardedAd = null
      Log.w(TAG, "Exception while loading rewarded ad", t)
      _uiState.value = RewardedAdUiState.Error("Ad unavailable. Please try again.")
    }
  }

  fun showAd(
    activity: Activity,
    customData: String? = null,
    onRewardEarned: () -> Unit,
    onUnavailable: () -> Unit,
  ) {
    val currentAd = rewardedAd
    if (currentAd == null) {
      onUnavailable()
      loadAd(activity.applicationContext)
      return
    }

    val appContext = activity.applicationContext
    _uiState.value = RewardedAdUiState.Showing
    currentAd.fullScreenContentCallback =
      object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() {
          rewardedAd = null
          mainHandler.post { loadAd(appContext) }
        }

        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
          Log.w(TAG, "Rewarded ad failed to show: ${adError.message}")
          rewardedAd = null
          _uiState.value = RewardedAdUiState.Error("Could not play ad. Tap to retry.")
          onUnavailable()
          mainHandler.post { loadAd(appContext) }
        }
      }

    try {
      if (!customData.isNullOrBlank()) {
        val options =
          ServerSideVerificationOptions.Builder()
            .setCustomData(customData)
            .build()
        currentAd.setServerSideVerificationOptions(options)
      }
      currentAd.show(activity) {
        onRewardEarned()
      }
    } catch (t: Throwable) {
      Log.w(TAG, "Exception while showing rewarded ad", t)
      rewardedAd = null
      _uiState.value = RewardedAdUiState.Error("Could not play ad. Tap to retry.")
      onUnavailable()
      loadAd(appContext)
    }
  }

  fun clear() {
    rewardedAd = null
  }

  companion object {
    private const val TAG = "RewardedAdController"
  }
}
