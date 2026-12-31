package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.RewardedAdController
import com.example.ads.RewardedAdUiState
import com.example.model.AppVisualStyle
import com.example.model.CaffeineState
import com.example.model.ContributorsUiState
import com.example.model.DeviceTelemetry
import com.example.ui.CaffeineViewModel
import com.example.ui.screens.CaffeineHomeScreen
import com.example.ui.screens.WidgetSetupScreen
import com.example.ui.theme.CaffeineTheme
import com.example.ui.theme.NothingRed

private enum class CaffeineTab(val m3Label: String, val nothingLabel: String) {
  CAFFEINE("Caffeine", "CAFFEINE"),
  WIDGET("Widgets & OS", "WIDGET & OS"),
}

class MainActivity : ComponentActivity() {

  private val viewModel: CaffeineViewModel by viewModels()
  private val rewardedAdController = RewardedAdController()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    rewardedAdController.initializeAndLoad(applicationContext)

    setContent {
      val state by viewModel.state.collectAsStateWithLifecycle()
      val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
      val widgetCount by viewModel.activeWidgetCount.collectAsStateWithLifecycle()
      val m3WidgetCount by viewModel.activeM3WidgetCount.collectAsStateWithLifecycle()
      val contributorsState by viewModel.contributorsState.collectAsStateWithLifecycle()
      val adUiState by rewardedAdController.uiState.collectAsStateWithLifecycle()

      // Keep window screen-on flag synced while Activity is foregrounded and Caffeine is active
      LaunchedEffect(state.isActive) {
        if (state.isActive) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_START -> viewModel.setForegroundPolling(true)
            Lifecycle.Event.ON_STOP -> viewModel.setForegroundPolling(false)
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
          lifecycleOwner.lifecycle.removeObserver(observer)
          viewModel.setForegroundPolling(false)
        }
      }

      CaffeineTheme(visualStyle = state.appVisualStyle) {
        CaffeineAppShell(
          viewModel = viewModel,
          state = state,
          telemetry = telemetry,
          widgetCount = widgetCount,
          m3WidgetCount = m3WidgetCount,
          adUiState = adUiState,
          contributorsState = contributorsState,
          onShowRewardedAd = { activity, customData, onRewardEarned, onUnavailable ->
            rewardedAdController.showAd(
              activity = activity,
              customData = customData,
              onRewardEarned = onRewardEarned,
              onUnavailable = onUnavailable,
            )
          },
          onRetryLoadAd = {
            rewardedAdController.loadAd(applicationContext)
          },
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshTelemetryAndWidgets()
  }

  override fun onDestroy() {
    rewardedAdController.clear()
    super.onDestroy()
  }
}

@Composable
private fun CaffeineAppShell(
  viewModel: CaffeineViewModel,
  state: CaffeineState,
  telemetry: DeviceTelemetry,
  widgetCount: Int,
  m3WidgetCount: Int,
  adUiState: RewardedAdUiState,
  contributorsState: ContributorsUiState,
  onShowRewardedAd: (Activity, String?, () -> Unit, () -> Unit) -> Unit,
  onRetryLoadAd: () -> Unit,
) {
  val context = LocalContext.current
  val isM3 = state.appVisualStyle == AppVisualStyle.MATERIAL_3
  var currentTab by rememberSaveable { mutableStateOf(CaffeineTab.CAFFEINE) }
  var hasNotificationPermission by rememberSaveable {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    )
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  val requestNotifIfNeeded: () -> Unit = {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  // Handle back gesture from secondary tab cleanly
  BackHandler(enabled = currentTab != CaffeineTab.CAFFEINE) {
    currentTab = CaffeineTab.CAFFEINE
  }

  val navBarContainer =
    if (isM3) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface
  val indicatorColor =
    if (isM3) MaterialTheme.colorScheme.primaryContainer else NothingRed
  val selectedIconTint =
    if (isM3) NothingRed else Color.White

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 600.dp

    if (isExpanded) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          NavigationRail(
            containerColor = navBarContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ) {
            CaffeineTab.entries.forEach { tab ->
              val selected = currentTab == tab
              val label = if (isM3) tab.m3Label else tab.nothingLabel
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector =
                      if (tab == CaffeineTab.CAFFEINE) {
                        if (selected) Icons.Filled.Coffee else Icons.Outlined.Coffee
                      } else {
                        if (selected) Icons.Filled.Widgets else Icons.Outlined.Widgets
                      },
                    contentDescription = label,
                  )
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = selectedIconTint,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = indicatorColor,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            TabContent(
              currentTab = currentTab,
              isWideLayout = true,
              state = state,
              telemetry = telemetry,
              widgetCount = widgetCount,
              m3WidgetCount = m3WidgetCount,
              adUiState = adUiState,
              contributorsState = contributorsState,
              hasNotificationPermission = hasNotificationPermission,
              viewModel = viewModel,
              onRequestNotificationIfNeeded = requestNotifIfNeeded,
              onShowRewardedAd = onShowRewardedAd,
              onRetryLoadAd = onRetryLoadAd,
            )
          }
        }
      }
    } else {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          NavigationBar(
            containerColor = navBarContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = if (isM3) 2.dp else 0.dp,
          ) {
            CaffeineTab.entries.forEach { tab ->
              val selected = currentTab == tab
              val label = if (isM3) tab.m3Label else tab.nothingLabel
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector =
                      if (tab == CaffeineTab.CAFFEINE) {
                        if (selected) Icons.Filled.Coffee else Icons.Outlined.Coffee
                      } else {
                        if (selected) Icons.Filled.Widgets else Icons.Outlined.Widgets
                      },
                    contentDescription = label,
                  )
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = selectedIconTint,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = indicatorColor,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          TabContent(
            currentTab = currentTab,
            isWideLayout = false,
            state = state,
            telemetry = telemetry,
            widgetCount = widgetCount,
            m3WidgetCount = m3WidgetCount,
            adUiState = adUiState,
            contributorsState = contributorsState,
            hasNotificationPermission = hasNotificationPermission,
            viewModel = viewModel,
            onRequestNotificationIfNeeded = requestNotifIfNeeded,
            onShowRewardedAd = onShowRewardedAd,
            onRetryLoadAd = onRetryLoadAd,
          )
        }
      }
    }
  }
}

@Composable
private fun TabContent(
  currentTab: CaffeineTab,
  isWideLayout: Boolean,
  state: CaffeineState,
  telemetry: DeviceTelemetry,
  widgetCount: Int,
  m3WidgetCount: Int,
  adUiState: RewardedAdUiState,
  contributorsState: ContributorsUiState,
  hasNotificationPermission: Boolean,
  viewModel: CaffeineViewModel,
  onRequestNotificationIfNeeded: () -> Unit,
  onShowRewardedAd: (Activity, String?, () -> Unit, () -> Unit) -> Unit,
  onRetryLoadAd: () -> Unit,
) {
  when (currentTab) {
    CaffeineTab.CAFFEINE ->
      CaffeineHomeScreen(
        state = state,
        telemetry = telemetry,
        isWideLayout = isWideLayout,
        onToggleCaffeine = {
          if (!state.isActive) onRequestNotificationIfNeeded()
          viewModel.onToggleCaffeine()
        },
        onSelectDuration = { duration ->
          if (state.isActive) onRequestNotificationIfNeeded()
          viewModel.onSelectDuration(duration)
        },
        onIncreaseDuration = viewModel::onIncreaseDuration,
        onDecreaseDuration = viewModel::onDecreaseDuration,
        onExtendFiveMinutes = viewModel::onExtendFiveMinutes,
      )

    CaffeineTab.WIDGET ->
      WidgetSetupScreen(
        state = state,
        activeWidgetCount = widgetCount,
        activeM3WidgetCount = m3WidgetCount,
        hasNotificationPermission = hasNotificationPermission,
        onIncreaseDuration = viewModel::onIncreaseDuration,
        onDecreaseDuration = viewModel::onDecreaseDuration,
        onToggleCaffeine = {
          if (!state.isActive) onRequestNotificationIfNeeded()
          viewModel.onToggleCaffeine()
        },
        onToggleAutoStopScreenOff = viewModel::onToggleAutoStopScreenOff,
        onSelectLowBatteryGuard = viewModel::onSelectLowBatteryGuard,
        onSelectQuickTileMode = viewModel::onSelectQuickTileMode,
        onSelectVisualStyle = viewModel::onSelectVisualStyle,
        onRequestNotificationPermission = onRequestNotificationIfNeeded,
        onRefreshWidgets = viewModel::refreshTelemetryAndWidgets,
        adUiState = adUiState,
        contributorsState = contributorsState,
        onEnsureContributorsLoaded = viewModel::ensureContributorsLoaded,
        onRefreshContributors = { viewModel.loadContributors(forceRefresh = true) },
        onLoadMoreAdContributors = viewModel::loadMoreAdContributors,
        onSaveContributorSettings = viewModel::saveContributorSettings,
        onMarkAdSettingsOpened = viewModel::markAdSettingsOpened,
        onPrepareAdIntent = viewModel::prepareAdIntentIfNeeded,
        onResolveSocialAvatar = viewModel::resolveSocialAvatar,
        onShowRewardedAd = onShowRewardedAd,
        onAdRewardEarned = viewModel::onContributionAdWatched,
        onRetryLoadAd = onRetryLoadAd,
      )
  }
}
