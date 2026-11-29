package com.example.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.data.CaffeineRepository
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.QuickTileMode
import com.example.model.formatRemainingTime
import com.example.service.CaffeineService
import com.example.ui.util.NothingHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CaffeineTileService : TileService() {

  private var tileScope: CoroutineScope? = null
  private var stateJob: Job? = null

  override fun onStartListening() {
    super.onStartListening()
    isTileListening = true
    val repo = CaffeineRepository.getInstance(applicationContext)
    syncTile(repo.state.value)

    stateJob?.cancel()
    tileScope?.cancel()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    tileScope = scope
    stateJob =
      scope.launch {
        repo.state.collect { latest -> syncTile(latest) }
      }
  }

  override fun onStopListening() {
    isTileListening = false
    stateJob?.cancel()
    tileScope?.cancel()
    stateJob = null
    tileScope = null
    super.onStopListening()
  }

  override fun onClick() {
    super.onClick()
    val repo = CaffeineRepository.getInstance(applicationContext)
    val state = repo.state.value

    when (state.quickTileMode) {
      QuickTileMode.DIALOG_2X1 -> {
        NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = !state.isActive)
        if (isLocked) {
          unlockAndRun { openDurationDialog() }
        } else {
          openDurationDialog()
        }
      }

      QuickTileMode.CYCLE_1X1 -> {
        val updated =
          if (!state.isActive) {
            NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = true)
            repo.activate(CaffeineDuration.FIFTEEN_MIN)
          } else {
            val next = state.activeDuration?.nextInCycleOrNull()
            if (next != null) {
              NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = true)
              repo.activate(next)
            } else {
              NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = false)
              repo.deactivate()
            }
          }
        syncTile(updated)
        CaffeineService.syncToRepositoryState(applicationContext)
      }

      QuickTileMode.TOGGLE -> {
        val turningOn = !state.isActive
        NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = turningOn)
        val updated =
          if (state.isActive) {
            repo.deactivate()
          } else {
            repo.activate(state.selectedDuration)
          }
        syncTile(updated)
        CaffeineService.syncToRepositoryState(applicationContext)
      }
    }
  }

  private fun openDurationDialog() {
    try {
      val dialog =
        CaffeineTileDialog.create(
          context = this,
          onStateChanged = { updated -> syncTile(updated) },
        )
      showDialog(dialog)
    } catch (_: Exception) {
      // Fallback: launch transparent dialog activity if showDialog fails on an OEM skin
      TilePreferencesActivity.launch(applicationContext)
    }
  }

  private fun syncTile(state: CaffeineState) {
    val tile = qsTile ?: return
    val baseLabel = getString(R.string.tile_label)
    tile.label = baseLabel

    val statusText: String
    if (state.isActive) {
      tile.state = Tile.STATE_ACTIVE
      statusText =
        if (state.activeDuration == CaffeineDuration.INFINITE) {
          "Infinite (∞)"
        } else {
          formatRemainingTime(state.remainingMs)
        }
    } else {
      tile.state = Tile.STATE_INACTIVE
      statusText =
        when (state.quickTileMode) {
          QuickTileMode.DIALOG_2X1 -> "Off · Tap to set"
          QuickTileMode.CYCLE_1X1 -> "Off"
          QuickTileMode.TOGGLE -> "Off · ${state.selectedDuration.shortLabel}"
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.subtitle = statusText
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      tile.stateDescription = statusText
    }
    tile.contentDescription = "$baseLabel, $statusText"
    tile.updateTile()
  }

  companion object {
    @Volatile var isTileListening: Boolean = false
      private set
  }
}
