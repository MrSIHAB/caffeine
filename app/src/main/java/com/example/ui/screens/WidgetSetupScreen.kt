package com.example.ui.screens

import android.app.Activity
import android.app.PendingIntent
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.RewardedAdUiState
import com.example.model.AppVisualStyle
import com.example.model.AvatarLookupResult
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.ContributorProfileSettings
import com.example.model.ContributorsUiState
import com.example.model.QuickTileMode
import com.example.model.formatRemainingTime
import com.example.model.pickRandomThankYouMessage
import com.example.tile.CaffeineTileService
import com.example.ui.components.AdContributorsSection
import com.example.ui.components.AppStyleSelectorCard
import com.example.ui.components.CoffeeCupFillIcon
import com.example.ui.components.ContributionSettingsDialog
import com.example.ui.components.ContributionThankYouDialog
import com.example.ui.components.ExternalLinkRedirectDialog
import com.example.ui.components.M3WidgetShowcaseCard
import com.example.ui.components.MyAdCountRow
import com.example.ui.components.PatreonContributorsSection
import com.example.ui.components.PatreonRedirectDialog
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.NothingBorderDark
import com.example.ui.theme.NothingBorderLight
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingPaperCard
import com.example.ui.theme.NothingRed
import com.example.ui.util.NothingHaptics
import com.example.util.UrlSafety
import com.example.util.UrlValidationResult
import com.example.widget.CaffeineWidgetProvider
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

// Set to true to restore the full Contribution section (ads, leaderboard, and settings).
private const val SHOW_FULL_CONTRIBUTION_SECTION = false

@Composable
fun WidgetSetupScreen(
  state: CaffeineState,
  activeWidgetCount: Int,
  activeM3WidgetCount: Int,
  hasNotificationPermission: Boolean,
  onIncreaseDuration: () -> Unit,
  onDecreaseDuration: () -> Unit,
  onToggleCaffeine: () -> Unit,
  onToggleAutoStopScreenOff: (Boolean) -> Unit,
  onSelectLowBatteryGuard: (Int) -> Unit,
  onSelectQuickTileMode: (QuickTileMode) -> Unit,
  onSelectVisualStyle: (AppVisualStyle) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRefreshWidgets: () -> Unit,
  adUiState: RewardedAdUiState,
  contributorsState: ContributorsUiState,
  onEnsureContributorsLoaded: () -> Unit,
  onRefreshContributors: () -> Unit,
  onLoadMoreAdContributors: () -> Unit,
  onSaveContributorSettings: (ContributorProfileSettings) -> Unit,
  onMarkAdSettingsOpened: () -> Unit,
  onPrepareAdIntent: suspend () -> Result<String?>,
  onResolveSocialAvatar: suspend (String) -> Result<AvatarLookupResult>,
  onShowRewardedAd: (Activity, String?, () -> Unit, () -> Unit) -> Unit,
  onAdRewardEarned: () -> Int,
  onRetryLoadAd: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  var pinFeedback by remember { mutableStateOf<String?>(null) }
  var tileFeedback by remember { mutableStateOf<String?>(null) }
  val isM3 = LocalAppVisualStyle.current == AppVisualStyle.MATERIAL_3
  val totalPinned = activeWidgetCount + activeM3WidgetCount
  val cardCorner = if (isM3) 28.dp else 22.dp
  val cardColor = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface
  val cardBorder = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

  val nothingWidgetCard: @Composable () -> Unit = {
    Surface(
      shape = RoundedCornerShape(if (isM3) 28.dp else 24.dp),
      color = cardColor,
      border = cardBorder,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Widgets,
              contentDescription = null,
              tint = NothingRed,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isM3) "Classic Coffee Widget (2×2)" else "INTERACTIVE 2×2 COFFEE WIDGET",
              style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          if (activeWidgetCount > 0) {
            Surface(
              shape = CircleShape,
              color = if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = if (isM3) "$activeWidgetCount pinned" else "$activeWidgetCount PINNED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NothingWidget2x2LiveMirror(
          state = state,
          onToggle = onToggleCaffeine,
          onSwipeLeftIncrease = onIncreaseDuration,
          onSwipeRightDecrease = onDecreaseDuration,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text =
            if (isM3) "Tap cup to toggle · Swipe left/right or tap arrows to adjust time"
            else "TAP CUP TO TOGGLE · SWIPE LEFT/RIGHT OR TAP ‹ › TO ADJUST TIME",
          style = if (isM3) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Button(
          onClick = {
            pinFeedback = tryPinWidgetToHome(context)
            onRefreshWidgets()
          },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pin_widget_button"),
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = if (isM3) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.primary,
              contentColor = if (isM3) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Icon(
            imageVector = Icons.Outlined.AddToHomeScreen,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isM3) "Pin Classic 2×2 widget" else "PIN 2×2 WIDGET TO HOME",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        if (pinFeedback != null) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = pinFeedback!!,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (isM3) "Widgets & OS" else "WIDGET & OS",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text =
              if (isM3) "Style, home widgets & quick settings"
              else "NOTHING LAUNCHER 2×2 + QUICK SETTINGS",
            style = if (isM3) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          shape = CircleShape,
          color = if (isM3 && totalPinned > 0) MaterialTheme.colorScheme.primaryContainer else cardColor,
          border = cardBorder,
        ) {
          Text(
            text =
              if (isM3) {
                if (totalPinned > 0) "$totalPinned pinned" else "2 widgets"
              } else {
                if (totalPinned > 0) "$totalPinned PINNED" else "2×2 WIDGETS"
              },
            style = MaterialTheme.typography.labelMedium,
            color = if (totalPinned > 0) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      // Prominent App Style Toggle: Modern Material 3 (Default) vs Nothing Style
      AppStyleSelectorCard(
        currentStyle = state.appVisualStyle,
        onSelectStyle = onSelectVisualStyle,
      )

      // Show the active visual style's signature widget first
      if (isM3) {
        M3WidgetShowcaseCard(
          state = state,
          activeM3WidgetCount = activeM3WidgetCount,
          onToggleCaffeine = onToggleCaffeine,
          onRefreshWidgets = onRefreshWidgets,
        )
        nothingWidgetCard()
      } else {
        nothingWidgetCard()
        M3WidgetShowcaseCard(
          state = state,
          activeM3WidgetCount = activeM3WidgetCount,
          onToggleCaffeine = onToggleCaffeine,
          onRefreshWidgets = onRefreshWidgets,
        )
      }

      // Quick Settings Tile Mode & Placement Card
      Surface(
        shape = RoundedCornerShape(cardCorner),
        color = cardColor,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth(),
      ) {
        val view = LocalView.current
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Tune,
              contentDescription = null,
              tint = if (isM3) NothingRed else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isM3) "Quick Settings tile" else "NOTHING OS QUICK SETTINGS TILE",
              style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Text(
            text = if (isM3) "Tile tap behavior" else "TILE TAP BEHAVIOR",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickTileMode.entries.forEach { mode ->
              val selected = state.quickTileMode == mode
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(
                      if (selected) NothingRed else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                      width = 1.dp,
                      color = if (selected) NothingRed else MaterialTheme.colorScheme.outline,
                      shape = CircleShape,
                    )
                    .clickable {
                      NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                      onSelectQuickTileMode(mode)
                    }
                    .testTag("tile_mode_${mode.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = mode.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                  color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 6.dp),
                )
              }
            }
          }

          Text(
            text = state.quickTileMode.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text =
              "By default, a single tap turns Caffeine ON/OFF and a long-press opens the duration dialog. You can switch single-tap behavior above anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            OutlinedButton(
              onClick = {
                val sbm = context.getSystemService(StatusBarManager::class.java)
                if (sbm == null) {
                  tileFeedback = "Open Quick Settings → Edit and drag Caffeine into your grid."
                  return@OutlinedButton
                }
                sbm.requestAddTileService(
                  ComponentName(context, CaffeineTileService::class.java),
                  context.getString(R.string.tile_label),
                  Icon.createWithResource(context, R.drawable.ic_caffeine_tile),
                  context.mainExecutor,
                ) { resultCode ->
                  tileFeedback =
                    when (resultCode) {
                      StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                        "Caffeine tile added to Quick Settings."
                      StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        "Caffeine tile is already in Quick Settings."
                      else ->
                        "Open Quick Settings → Edit and drag Caffeine into your grid."
                    }
                }
              },
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_qs_tile_button"),
            ) {
              Text(
                text = "ADD TILE TO QUICK SETTINGS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (tileFeedback != null) {
              Text(
                text = tileFeedback!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Notification Permission Banner (Android 13+)
      if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = NothingRed.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, NothingRed.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.NotificationsActive,
              contentDescription = null,
              tint = NothingRed,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "LIVE STATUS NOTIFICATION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Allow notifications to view remaining countdown & quick +5m/Stop controls in the shade.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = onRequestNotificationPermission,
              shape = CircleShape,
              border = BorderStroke(1.dp, NothingRed),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text("ALLOW", style = MaterialTheme.typography.labelMedium, color = NothingRed)
            }
          }
        }
      }

      // Hardware Safeguards & Appearance Settings
      Surface(
        shape = RoundedCornerShape(cardCorner),
        color = cardColor,
        border = cardBorder,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(
            text = if (isM3) "Hardware safeguards" else "HARDWARE SAFEGUARDS",
            style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall,
            color = if (isM3) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = "Auto-stop when screen locks",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Releases wake lock automatically if you press the power key.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = state.autoStopOnScreenOff,
              onCheckedChange = onToggleAutoStopScreenOff,
              modifier = Modifier.testTag("auto_stop_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = NothingRed,
                ),
            )
          }

          Column {
            Text(
              text = "Low-battery safeguard (unplugged)",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(0 to "OFF", 10 to "10%", 15 to "15%", 20 to "20%").forEach { (pct, label) ->
                val selected = state.lowBatteryGuardPercent == pct
                Box(
                  modifier =
                    Modifier
                      .weight(1f)
                      .minimumInteractiveComponentSize()
                      .height(44.dp)
                      .clip(CircleShape)
                      .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                      )
                      .clickable { onSelectLowBatteryGuard(pct) }
                      .testTag("battery_guard_$pct"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color =
                      if (selected) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      DeveloperCreditCard(isM3 = isM3)

      if (SHOW_FULL_CONTRIBUTION_SECTION) {
        ContributionCard(
          isM3 = isM3,
          adsWatchedCount = state.contributionAdsWatchedCount,
          contributorSettings = state.contributorSettings,
          contributorsState = contributorsState,
          adUiState = adUiState,
          onEnsureContributorsLoaded = onEnsureContributorsLoaded,
          onRefreshContributors = onRefreshContributors,
          onLoadMoreAdContributors = onLoadMoreAdContributors,
          onSaveContributorSettings = onSaveContributorSettings,
          onMarkAdSettingsOpened = onMarkAdSettingsOpened,
          onPrepareAdIntent = onPrepareAdIntent,
          onResolveSocialAvatar = onResolveSocialAvatar,
          onShowRewardedAd = onShowRewardedAd,
          onAdRewardEarned = onAdRewardEarned,
          onRetryLoadAd = onRetryLoadAd,
        )
      } else {
        PatreonSupportCard(isM3 = isM3)
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun DeveloperCreditCard(isM3: Boolean) {
  val uriHandler = LocalUriHandler.current
  val openSafely: (String) -> Unit = { url ->
    try {
      uriHandler.openUri(url)
    } catch (_: Exception) {
    }
  }

  Surface(
    shape = RoundedCornerShape(if (isM3) 28.dp else 22.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("developer_credit_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(NothingRed)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "DEVELOPER",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            text = "@MRSIHAB",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Shoaib Hossain",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Software Engineer & Open-Source Contributor · Web, Mobile, Desktop & Backend",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "STACK: TS · DART · GO · FLUTTER · DENO · REACT · NODE",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DeveloperLinkPill(
          label = "GITHUB",
          icon = Icons.Outlined.Person,
          onClick = { openSafely("https://github.com/MrSIHAB") },
          modifier = Modifier.weight(1f).testTag("dev_link_github"),
        )
        DeveloperLinkPill(
          label = "REPO",
          icon = Icons.Outlined.Code,
          onClick = { openSafely("https://github.com/MrSIHAB/caffeine") },
          modifier = Modifier.weight(1f).testTag("dev_link_repo"),
        )
        DeveloperLinkPill(
          label = "WEB",
          icon = Icons.Outlined.Language,
          onClick = { openSafely("https://port.sihab.deno.net") },
          modifier = Modifier.weight(1f).testTag("dev_link_website"),
        )
      }
    }
  }
}

@Composable
private fun PatreonSupportCard(isM3: Boolean) {
  val uriHandler = LocalUriHandler.current
  val view = LocalView.current
  var showPatreonDialog by remember { mutableStateOf(false) }
  val patreonUrl = stringResource(R.string.patreon_url)

  if (showPatreonDialog) {
    PatreonRedirectDialog(
      isM3 = isM3,
      url = patreonUrl,
      onDismiss = { showPatreonDialog = false },
      onConfirmRedirect = {
        showPatreonDialog = false
        val validUrl =
          (UrlSafety.validateAndNormalize(patreonUrl) as? UrlValidationResult.Valid)?.normalizedUrl
        if (validUrl != null) {
          try {
            uriHandler.openUri(validUrl)
          } catch (_: Exception) {
          }
        }
      },
    )
  }

  Surface(
    shape = RoundedCornerShape(if (isM3) 28.dp else 22.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("patreon_support_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(NothingRed)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isM3) "Support" else "SUPPORT",
          style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall,
          color = if (isM3) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Support Caffeine's development",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Core keep-awake features remain free and local. You can optionally support ongoing development on Patreon.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Button(
        onClick = {
          NothingHaptics.performSwipeDetent(view, hitBoundary = false)
          showPatreonDialog = true
        },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = Color.White,
          ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("support_patreon_button"),
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_patreon),
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            stringResource(
              if (isM3) R.string.contribution_patreon_m3
              else R.string.contribution_patreon_nothing
            ),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private data class PendingExternalRedirect(
  val heading: String,
  val description: String,
  val url: String,
)

@Composable
private fun ContributionCard(
  isM3: Boolean,
  adsWatchedCount: Int,
  contributorSettings: ContributorProfileSettings,
  contributorsState: ContributorsUiState,
  adUiState: RewardedAdUiState,
  onEnsureContributorsLoaded: () -> Unit,
  onRefreshContributors: () -> Unit,
  onLoadMoreAdContributors: () -> Unit,
  onSaveContributorSettings: (ContributorProfileSettings) -> Unit,
  onMarkAdSettingsOpened: () -> Unit,
  onPrepareAdIntent: suspend () -> Result<String?>,
  onResolveSocialAvatar: suspend (String) -> Result<AvatarLookupResult>,
  onShowRewardedAd: (Activity, String?, () -> Unit, () -> Unit) -> Unit,
  onAdRewardEarned: () -> Int,
  onRetryLoadAd: () -> Unit,
) {
  val context = LocalContext.current
  val uriHandler = LocalUriHandler.current
  val view = LocalView.current
  val coroutineScope = rememberCoroutineScope()

  var showPatreonDialog by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var proceedToAdAfterSave by remember { mutableStateOf(false) }
  var isPreparingIntent by remember { mutableStateOf(false) }
  var transientNotice by remember { mutableStateOf<String?>(null) }

  var thankYouPopupMessage by remember { mutableStateOf<String?>(null) }
  var lastThankYouIndex by remember { mutableStateOf<Int?>(null) }
  var pendingRedirect by remember { mutableStateOf<PendingExternalRedirect?>(null) }

  val patreonUrl = stringResource(R.string.patreon_url)

  LaunchedEffect(Unit) {
    onEnsureContributorsLoaded()
  }

  val openSafeExternalUrl: (String) -> Unit = { rawUrl ->
    val validUrl = (UrlSafety.validateAndNormalize(rawUrl) as? UrlValidationResult.Valid)?.normalizedUrl
    if (validUrl != null) {
      try {
        uriHandler.openUri(validUrl)
      } catch (_: Exception) {
        transientNotice = "Unable to open link in browser."
      }
    } else {
      transientNotice = "This link was blocked for safety."
    }
  }

  val startWatchAdFlow: (ContributorProfileSettings) -> Unit = { effectiveSettings ->
    transientNotice = null
    when (adUiState) {
      is RewardedAdUiState.Ready -> {
        val activity = context.findActivity()
        if (activity == null) {
          transientNotice = "Unable to open ad from this screen."
        } else {
          val shouldVerifyOnServer =
            !effectiveSettings.isAnonymous &&
              effectiveSettings.displayName.isNotBlank() &&
              effectiveSettings.redirectUrl.isNotBlank() &&
              contributorsState.isBackendConfigured

          val showNow: (String?) -> Unit = { customData ->
            NothingHaptics.performHeatingToggle(view, turningOn = true)
            onShowRewardedAd(
              activity,
              customData,
              {
                onAdRewardEarned()
                NothingHaptics.performHeatingToggle(view, turningOn = true)
                val (nextIndex, nextMsg) = pickRandomThankYouMessage(lastThankYouIndex)
                lastThankYouIndex = nextIndex
                thankYouPopupMessage = nextMsg
                transientNotice = null
              },
              {
                transientNotice = "Ad unavailable right now. Please try again."
              },
            )
          }

          if (shouldVerifyOnServer) {
            isPreparingIntent = true
            coroutineScope.launch {
              val intentResult = onPrepareAdIntent()
              isPreparingIntent = false
              intentResult.onSuccess { intentId ->
                showNow(intentId)
              }.onFailure { err ->
                transientNotice =
                  err.message?.takeIf { it.isNotBlank() }
                    ?: "Could not prepare verification ID. Check connection or switch to anonymous."
              }
            }
          } else {
            showNow(null)
          }
        }
      }

      is RewardedAdUiState.Error -> {
        NothingHaptics.performSwipeDetent(view, hitBoundary = false)
        onRetryLoadAd()
      }

      else -> Unit
    }
  }

  if (showPatreonDialog) {
    PatreonRedirectDialog(
      isM3 = isM3,
      url = patreonUrl,
      onDismiss = { showPatreonDialog = false },
      onConfirmRedirect = {
        showPatreonDialog = false
        openSafeExternalUrl(patreonUrl)
      },
    )
  }

  pendingRedirect?.let { target ->
    ExternalLinkRedirectDialog(
      isM3 = isM3,
      heading = target.heading,
      description = target.description,
      url = target.url,
      onDismiss = { pendingRedirect = null },
      onConfirmRedirect = {
        val url = target.url
        pendingRedirect = null
        openSafeExternalUrl(url)
      },
    )
  }

  thankYouPopupMessage?.let { message ->
    ContributionThankYouDialog(
      isM3 = isM3,
      message = message,
      adsWatchedCount = adsWatchedCount,
      isAnonymous = contributorSettings.isAnonymous,
      isBackendConfigured = contributorsState.isBackendConfigured,
      onDismiss = { thankYouPopupMessage = null },
    )
  }

  if (showSettingsDialog) {
    ContributionSettingsDialog(
      isM3 = isM3,
      initialSettings = contributorSettings,
      isBackendConfigured = contributorsState.isBackendConfigured,
      proceedToAdOnSave = proceedToAdAfterSave,
      onResolveAvatar = onResolveSocialAvatar,
      onDismiss = {
        showSettingsDialog = false
        proceedToAdAfterSave = false
      },
      onSave = { updated ->
        val shouldProceedToAd = proceedToAdAfterSave
        showSettingsDialog = false
        proceedToAdAfterSave = false
        onSaveContributorSettings(updated)
        if (shouldProceedToAd) {
          startWatchAdFlow(updated)
        }
      },
    )
  }

  Surface(
    shape = RoundedCornerShape(if (isM3) 28.dp else 22.dp),
    color = if (isM3) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
    border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("contribution_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header row with title, watched badge, and settings gear icon
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(NothingRed)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isM3) "Contribution" else "CONTRIBUTION",
            style = if (isM3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelSmall,
            color = if (isM3) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Surface(
            shape = CircleShape,
            color =
              if (isM3 && adsWatchedCount > 0) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceVariant,
            border = if (isM3) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.testTag("contribution_ads_count_badge"),
          ) {
            Text(
              text = if (isM3) "$adsWatchedCount watched" else "$adsWatchedCount WATCHED",
              style = MaterialTheme.typography.labelSmall,
              color =
                if (adsWatchedCount > 0) NothingRed
                else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }

          if (contributorsState.isBackendConfigured) {
            IconButton(
              onClick = {
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                onRefreshContributors()
              },
              modifier = Modifier.testTag("contribution_refresh_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Refresh contributors",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
          }

          IconButton(
            onClick = {
              NothingHaptics.performSwipeDetent(view, hitBoundary = false)
              onMarkAdSettingsOpened()
              proceedToAdAfterSave = false
              showSettingsDialog = true
            },
            modifier = Modifier.testTag("contribution_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = stringResource(R.string.contribution_settings_cd),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Support Caffeine's development",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "Core keep-awake features remain free and local. Contribute on Patreon or watch an optional rewarded video ad via Google AdMob (uses internet).",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Option 1: Patreon
          Button(
            onClick = {
              NothingHaptics.performSwipeDetent(view, hitBoundary = false)
              showPatreonDialog = true
            },
            shape = CircleShape,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = NothingRed,
                contentColor = Color.White,
              ),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("contribute_patreon_button"),
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_patreon),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                stringResource(
                  if (isM3) R.string.contribution_patreon_m3
                  else R.string.contribution_patreon_nothing
                ),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          // Option 2: Watch an ad (opt-in Google AdMob rewarded video)
          val isAdLoading = adUiState is RewardedAdUiState.Loading || isPreparingIntent
          val isAdShowing = adUiState is RewardedAdUiState.Showing
          val isAdError = adUiState is RewardedAdUiState.Error
          val watchAdEnabled =
            !isPreparingIntent && (adUiState is RewardedAdUiState.Ready || isAdError)

          OutlinedButton(
            onClick = {
              if (!contributorSettings.hasOpenedAdSettings) {
                NothingHaptics.performSwipeDetent(view, hitBoundary = false)
                onMarkAdSettingsOpened()
                proceedToAdAfterSave = true
                showSettingsDialog = true
              } else {
                startWatchAdFlow(contributorSettings)
              }
            },
            enabled = watchAdEnabled,
            shape = CircleShape,
            border =
              BorderStroke(
                1.dp,
                if (watchAdEnabled) MaterialTheme.colorScheme.outline
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
              ),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor =
                  if (isM3) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("contribute_watch_ad_button"),
          ) {
            when {
              isAdLoading -> {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = NothingRed,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    when {
                      isPreparingIntent && isM3 -> "Preparing…"
                      isPreparingIntent -> "PREPARING…"
                      isM3 -> "Loading…"
                      else -> "LOADING…"
                    },
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              isAdShowing -> {
                Text(
                  text = if (isM3) "Playing…" else "PLAYING…",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              isAdError -> {
                Icon(
                  imageVector = Icons.Outlined.Refresh,
                  contentDescription = "Retry loading ad",
                  tint = NothingRed,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isM3) "Retry ad" else "RETRY AD",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              else -> {
                Icon(
                  imageVector = Icons.Outlined.PlayCircle,
                  contentDescription = null,
                  tint = NothingRed,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    stringResource(
                      if (isM3) R.string.contribution_watch_ad_m3
                      else R.string.contribution_watch_ad_nothing
                    ),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        val statusMessage =
          transientNotice ?: (adUiState as? RewardedAdUiState.Error)?.message
        if (statusMessage != null) {
          Text(
            text = statusMessage,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("contribution_ad_status_text"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

      // Top 10 Patreon Contributors (above Ad Contributors)
      PatreonContributorsSection(
        isM3 = isM3,
        isBackendConfigured = contributorsState.isBackendConfigured,
        isLoading = contributorsState.isLoadingPatreon,
        patreonConfigured = contributorsState.patreonConfigured,
        contributors = contributorsState.patreonContributors,
        onContributorClick = { supporter ->
          val link = supporter.redirectUrl ?: return@PatreonContributorsSection
          pendingRedirect =
            PendingExternalRedirect(
              heading = if (isM3) "Leaving Caffeine" else "LEAVING CAFFEINE",
              description = "You're about to visit ${supporter.displayName}'s Patreon profile in your browser.",
              url = link,
            )
        },
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

      // Top 20 -> 100 Ad Contributors
      AdContributorsSection(
        isM3 = isM3,
        isBackendConfigured = contributorsState.isBackendConfigured,
        isLoading = contributorsState.isLoadingAdContributors,
        isLoadingMore = contributorsState.isLoadingMore,
        contributors = contributorsState.adContributors,
        hasMore = contributorsState.hasMoreAdContributors,
        errorMessage = contributorsState.errorMessage,
        onLoadMore = onLoadMoreAdContributors,
        onContributorClick = { contributor ->
          pendingRedirect =
            PendingExternalRedirect(
              heading = if (isM3) "Leaving Caffeine" else "LEAVING CAFFEINE",
              description = "You're about to visit the link shared by ${contributor.displayName} in your browser.",
              url = contributor.redirectUrl,
            )
        },
      )

      // Personal exact unshortened "Your Ad Count" row (only when non-anonymous & exists in DB)
      val myProfile = contributorsState.myAdProfile
      if (!contributorSettings.isAnonymous && myProfile != null) {
        MyAdCountRow(
          isM3 = isM3,
          profile = myProfile,
          onClick = {
            if (myProfile.redirectUrl.isNotBlank()) {
              pendingRedirect =
                PendingExternalRedirect(
                  heading = if (isM3) "Leaving Caffeine" else "LEAVING CAFFEINE",
                  description = "Open your shared contributor link (${myProfile.displayName}) in your browser.",
                  url = myProfile.redirectUrl,
                )
            }
          },
        )
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
private fun DeveloperLinkPill(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(48.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(15.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.width(3.dp))
    Icon(
      imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
      contentDescription = null,
      tint = NothingRed,
      modifier = Modifier.size(12.dp),
    )
  }
}

@Composable
private fun NothingWidget2x2LiveMirror(
  state: CaffeineState,
  onToggle: () -> Unit,
  onSwipeLeftIncrease: () -> Unit,
  onSwipeRightDecrease: () -> Unit,
) {
  val view = LocalView.current
  val density = LocalDensity.current
  val stepThresholdPx = remember(density) { with(density) { 24.dp.toPx() } }
  val minFlickPx = remember(density) { with(density) { 9.dp.toPx() } }

  val shownDuration =
    if (state.isActive) (state.activeDuration ?: state.selectedDuration) else state.selectedDuration
  val currentDuration by rememberUpdatedState(shownDuration)
  val currentIncrease by rememberUpdatedState(onSwipeLeftIncrease)
  val currentDecrease by rememberUpdatedState(onSwipeRightDecrease)
  val currentToggle by rememberUpdatedState(onToggle)
  val currentActive by rememberUpdatedState(state.isActive)

  val timerInsideCup =
    when {
      !state.isActive -> shownDuration.shortLabel
      shownDuration == CaffeineDuration.INFINITE -> "∞"
      else -> formatRemainingTime(state.remainingMs)
    }

  var dragAccumulator by remember { mutableFloatStateOf(0f) }
  var isDragging by remember { mutableStateOf(false) }
  // -1 = swiped left / stepped up (slides out left, enters from right)
  // +1 = swiped right / stepped down (slides out right, enters from left)
  var slideDirection by remember { mutableIntStateOf(-1) }

  val animatedCupTranslation by
    animateFloatAsState(
      targetValue = if (isDragging) dragAccumulator.coerceIn(-44f, 44f) else 0f,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
      label = "widget_cup_drag_follow",
    )

  val animatedScale by
    animateFloatAsState(
      targetValue = if (isDragging) 0.96f else 1f,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
      label = "widget_swipe_scale",
    )

  val triggerIncrease = {
    val atMax = currentDuration == CaffeineDuration.INFINITE
    slideDirection = -1
    NothingHaptics.performSwipeDetent(view, hitBoundary = atMax)
    if (!atMax) currentIncrease()
  }

  val triggerDecrease = {
    val atMin = currentDuration == CaffeineDuration.FIFTEEN_MIN
    slideDirection = 1
    NothingHaptics.performSwipeDetent(view, hitBoundary = atMin)
    if (!atMin) currentDecrease()
  }

  val isDark = isSystemInDarkTheme()
  val widgetBg = if (isDark) NothingCharcoal else NothingPaperCard
  val widgetBorder =
    if (state.isActive) NothingRed.copy(alpha = 0.55f)
    else if (isDark) NothingBorderDark else NothingBorderLight
  val chevronEnabledColor = if (isDark) Color(0xFF9E9EA7) else Color(0xFF4A4A54)
  val chevronDisabledColor = if (isDark) Color(0xFF45454D) else Color(0xFFC4C4CC)
  val inactiveDotColor = if (isDark) Color(0xFF3A3A40) else Color(0xFFCFCFD6)

  Box(
    modifier =
      Modifier
        .size(196.dp)
        .aspectRatio(1f)
        .scale(animatedScale)
        .clip(RoundedCornerShape(26.dp))
        .background(widgetBg)
        .border(
          width = 1.dp,
          color = widgetBorder,
          shape = RoundedCornerShape(26.dp),
        )
        .padding(horizontal = 10.dp, vertical = 10.dp)
        .testTag("widget_preview_2x2"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Nothing Music Player style horizontally-sliding cup carousel with unified tap+swipe
      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .pointerInput(stepThresholdPx, minFlickPx) {
              val touchSlop = viewConfiguration.touchSlop
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var dragX = 0f
                var dragY = 0f
                var stepAccum = 0f
                var isHorizontal = false
                var movedBeyondSlop = false
                var stepped = false

                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull { it.id == down.id }
                  if (change == null) {
                    isDragging = false
                    dragAccumulator = 0f
                    break
                  }

                  if (!change.pressed) {
                    if (isHorizontal) {
                      change.consume()
                      if (!stepped && abs(dragX) >= minFlickPx) {
                        if (dragX < 0f) triggerIncrease() else triggerDecrease()
                      }
                    } else if (!movedBeyondSlop && !change.isConsumed) {
                      change.consume()
                      NothingHaptics.performHeatingToggle(view, turningOn = !currentActive)
                      currentToggle()
                    }
                    isDragging = false
                    dragAccumulator = 0f
                    break
                  }

                  val delta = change.positionChange()
                  dragX += delta.x
                  dragY += delta.y

                  if (!movedBeyondSlop && hypot(dragX, dragY) > touchSlop * 0.65f) {
                    movedBeyondSlop = true
                    if (abs(dragX) >= abs(dragY)) {
                      isHorizontal = true
                      isDragging = true
                    } else {
                      isDragging = false
                      dragAccumulator = 0f
                      break
                    }
                  }

                  if (isHorizontal) {
                    change.consume()
                    stepAccum += delta.x
                    dragAccumulator = stepAccum
                    while (stepAccum <= -stepThresholdPx) {
                      stepAccum += stepThresholdPx
                      stepped = true
                      triggerIncrease()
                    }
                    while (stepAccum >= stepThresholdPx) {
                      stepAccum -= stepThresholdPx
                      stepped = true
                      triggerDecrease()
                    }
                  }
                }
              }
            }
            .graphicsLayer {
              translationX = animatedCupTranslation * 0.55f
              alpha = (1f - (abs(animatedCupTranslation) / 140f)).coerceIn(0.75f, 1f)
            },
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(
          targetState = shownDuration,
          transitionSpec = {
            val dir = slideDirection
            if (dir <= 0) {
              (slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                initialOffsetX = { fullWidth -> (fullWidth * 0.55f).toInt() },
              ) +
                fadeIn(animationSpec = tween(220)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(220))) togetherWith
                (slideOutHorizontally(
                  animationSpec = tween(200),
                  targetOffsetX = { fullWidth -> -(fullWidth * 0.55f).toInt() },
                ) +
                  fadeOut(animationSpec = tween(180)) +
                  scaleOut(targetScale = 0.88f, animationSpec = tween(180)))
            } else {
              (slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                initialOffsetX = { fullWidth -> -(fullWidth * 0.55f).toInt() },
              ) +
                fadeIn(animationSpec = tween(220)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(220))) togetherWith
                (slideOutHorizontally(
                  animationSpec = tween(200),
                  targetOffsetX = { fullWidth -> (fullWidth * 0.55f).toInt() },
                ) +
                  fadeOut(animationSpec = tween(180)) +
                  scaleOut(targetScale = 0.88f, animationSpec = tween(180)))
            }
          },
          label = "nothing_music_cup_slide",
        ) { targetDuration ->
          val slotTimer =
            when {
              !state.isActive -> targetDuration.shortLabel
              targetDuration == CaffeineDuration.INFINITE -> "∞"
              targetDuration == shownDuration -> formatRemainingTime(state.remainingMs)
              else -> targetDuration.shortLabel
            }
          CoffeeCupFillIcon(
            isActive = state.isActive,
            isInfiniteMode = targetDuration == CaffeineDuration.INFINITE,
            progressFraction = if (targetDuration == shownDuration) state.progressFraction else 1f,
            timerText = slotTimer,
            isDark = isDark,
            modifier = Modifier.fillMaxSize().padding(4.dp),
          )
        }
      }

      // Minimal Nothing Music Player bottom bar: ‹  • • • • •  ›
      Row(
        modifier = Modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .size(34.dp)
              .clip(CircleShape)
              .clickable { triggerDecrease() }
              .testTag("widget_preview_prev"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = "Decrease duration",
            tint =
              if (shownDuration == CaffeineDuration.FIFTEEN_MIN) chevronDisabledColor
              else chevronEnabledColor,
            modifier = Modifier.size(16.dp),
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CaffeineDuration.entries.forEach { preset ->
            val activeDot = preset == shownDuration
            val dotSize by animateDpAsState(if (activeDot) 6.dp else 5.dp, label = "dot_size")
            val dotColor by
              animateColorAsState(
                if (activeDot) NothingRed else inactiveDotColor,
                label = "dot_color",
              )
            Box(modifier = Modifier.size(dotSize).clip(CircleShape).background(dotColor))
          }
        }

        Box(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .size(34.dp)
              .clip(CircleShape)
              .clickable { triggerIncrease() }
              .testTag("widget_preview_next"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = "Increase duration",
            tint =
              if (shownDuration == CaffeineDuration.INFINITE) chevronDisabledColor
              else chevronEnabledColor,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

private fun tryPinWidgetToHome(context: Context): String {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
    return "Long-press your Nothing home screen, tap Widgets, and drag Caffeine Control onto your screen."
  }
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) {
    return "Your current launcher doesn't support one-tap pinning. Long-press your home screen -> Widgets -> Caffeine."
  }
  val provider = ComponentName(context, CaffeineWidgetProvider::class.java)
  val callbackIntent = Intent(context, CaffeineWidgetProvider::class.java)
  val successCallback =
    PendingIntent.getBroadcast(
      context,
      400,
      callbackIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  val requested = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
  return if (requested) {
    "2×2 Caffeine widget pin prompt sent to your launcher."
  } else {
    "Long-press your home screen -> Widgets -> Caffeine to add the 2×2 widget."
  }
}
