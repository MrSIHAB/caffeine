package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CaffeineRepository
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.formatRemainingTime
import com.example.tile.CaffeineTileService
import com.example.ui.util.NothingHaptics
import com.example.widget.CaffeineWidgetProvider
import com.example.widget.M3WidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CaffeineService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var tickerJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var screenOffReceiverRegistered = false
  private var isInForeground = false

  private val repository by lazy { CaffeineRepository.getInstance(applicationContext) }
  private val notificationManager by lazy {
    getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  }
  private val powerManager by lazy {
    getSystemService(Context.POWER_SERVICE) as PowerManager
  }
  private val contentPendingIntent by lazy {
    val openAppIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    PendingIntent.getActivity(
      this,
      100,
      openAppIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
  private val stopPendingIntent by lazy {
    buildInServiceActionPendingIntent(
      context = this,
      requestCode = 101,
      action = ACTION_STOP,
    )
  }
  private val extendPendingIntent by lazy {
    buildInServiceActionPendingIntent(
      context = this,
      requestCode = 102,
      action = ACTION_EXTEND,
    )
  }

  private val screenOffReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_SCREEN_OFF && repository.state.value.autoStopOnScreenOff) {
          stopCaffeineSession()
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    isServiceRunning = true
    createNotificationChannel()
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    CaffeineWidgetProvider.updateAllWidgets(this, force = true)
    M3WidgetProvider.updateAllWidgets(this, force = true)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    // Guarantee startForeground() is ALWAYS called on every startForegroundService() /
    // PendingIntent.getForegroundService() invocation before any branch can stopSelf().
    if (!isInForeground) {
      promoteToForeground(repository.state.value)
    }

    val action = intent?.action ?: ACTION_START
    val durationId = intent?.getStringExtra(EXTRA_DURATION_ID)
    val fromWidget = intent?.getBooleanExtra(EXTRA_FROM_WIDGET, false) == true

    when (action) {
      ACTION_STOP -> {
        stopCaffeineSession()
        return START_NOT_STICKY
      }

      ACTION_EXTEND -> {
        if (repository.state.value.isActive) {
          val updated = repository.extendByMinutes(5)
          promoteToForeground(updated)
          syncExternalSurfaces()
        } else {
          stopCaffeineSession()
        }
        return START_NOT_STICKY
      }

      ACTION_TOGGLE -> {
        val current = repository.state.value
        val turningOn = !current.isActive
        if (fromWidget) {
          NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = turningOn)
        }
        if (current.isActive) {
          stopCaffeineSession()
        } else {
          val requested =
            if (durationId != null) CaffeineDuration.fromId(durationId)
            else current.selectedDuration
          startOrUpdateSession(requested)
        }
        return START_NOT_STICKY
      }

      ACTION_SELECT_PRESET -> {
        val requested = CaffeineDuration.fromId(durationId)
        val current = repository.state.value
        val turningOn = !(current.isActive && current.activeDuration == requested)
        if (fromWidget) {
          NothingHaptics.performWidgetTapVibration(applicationContext, turningOn = turningOn)
        }
        if (current.isActive && current.activeDuration == requested) {
          stopCaffeineSession()
        } else {
          startOrUpdateSession(requested)
        }
        return START_NOT_STICKY
      }

      ACTION_SYNC_STATE -> {
        val current = repository.state.value
        if (current.isActive) {
          acquireScreenWakeLock()
          registerScreenOffReceiver()
          promoteToForeground(current)
          syncExternalSurfaces()
          startTickerLoop()
        } else {
          stopCaffeineSession()
        }
        return START_NOT_STICKY
      }

      ACTION_START -> {
        val duration =
          if (durationId != null) CaffeineDuration.fromId(durationId)
          else repository.state.value.selectedDuration
        startOrUpdateSession(duration)
        return START_NOT_STICKY
      }

      else -> {
        stopCaffeineSession()
        return START_NOT_STICKY
      }
    }
  }

  private fun startOrUpdateSession(duration: CaffeineDuration) {
    val state = repository.activate(duration)
    acquireScreenWakeLock()
    registerScreenOffReceiver()
    promoteToForeground(state)
    syncExternalSurfaces()
    startTickerLoop()
  }

  private fun stopCaffeineSession() {
    tickerJob?.cancel()
    tickerJob = null
    releaseScreenWakeLock()
    unregisterScreenOffReceiver()
    repository.deactivate()
    syncExternalSurfaces()
    isInForeground = false
    isServiceRunning = false
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun startTickerLoop() {
    tickerJob?.cancel()
    tickerJob =
      serviceScope.launch {
        var batteryCheckCounter = 0
        while (isActive) {
          val preTickState = repository.state.value
          val isInfinite = preTickState.activeDuration == CaffeineDuration.INFINITE
          delay(if (isInfinite) 10_000L else 1_000L)

          val stillRunning = repository.tick()
          if (!stillRunning) {
            stopCaffeineSession()
            break
          }

          val current = repository.state.value
          val guardPercent = current.lowBatteryGuardPercent
          batteryCheckCounter = (batteryCheckCounter + 1) % 10
          if (guardPercent > 0 && (isInfinite || batteryCheckCounter == 0)) {
            val telemetry = repository.readDeviceTelemetry(this@CaffeineService)
            if (!telemetry.isCharging && telemetry.batteryPercent <= guardPercent) {
              stopCaffeineSession()
              break
            }
          }

          if (!isInfinite && powerManager.isInteractive) {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(current))
            CaffeineWidgetProvider.updateAllWidgets(this@CaffeineService)
            M3WidgetProvider.updateAllWidgets(this@CaffeineService)
          }
        }
      }
  }

  private fun promoteToForeground(state: CaffeineState) {
    val notification = buildNotification(state)
    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    isInForeground = true
  }

  @SuppressLint("WakelockTimeout")
  @Suppress("DEPRECATION")
  private fun acquireScreenWakeLock() {
    if (wakeLock?.isHeld == true) return
    wakeLock =
      powerManager
        .newWakeLock(
          PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
          WAKE_LOCK_TAG,
        )
        .apply {
          setReferenceCounted(false)
          acquire()
        }
  }

  private fun releaseScreenWakeLock() {
    try {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    } catch (_: Exception) {
    } finally {
      wakeLock = null
    }
  }

  private fun registerScreenOffReceiver() {
    if (!screenOffReceiverRegistered) {
      val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
      ContextCompat.registerReceiver(
        this,
        screenOffReceiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      screenOffReceiverRegistered = true
    }
  }

  private fun unregisterScreenOffReceiver() {
    if (screenOffReceiverRegistered) {
      try {
        unregisterReceiver(screenOffReceiver)
      } catch (_: Exception) {
      } finally {
        screenOffReceiverRegistered = false
      }
    }
  }

  private fun syncExternalSurfaces() {
    CaffeineWidgetProvider.updateAllWidgets(this)
    M3WidgetProvider.updateAllWidgets(this)
    requestTileSync(this)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
          }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(state: CaffeineState): Notification {
    val activeDuration = state.activeDuration ?: state.selectedDuration
    val contentText =
      if (activeDuration == CaffeineDuration.INFINITE) {
        getString(R.string.notification_text_infinite)
      } else {
        "${formatRemainingTime(state.remainingMs)} remaining (${activeDuration.label})"
      }

    val builder =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_caffeine_tile)
        .setContentTitle(getString(R.string.notification_title_active))
        .setContentText(contentText)
        .setContentIntent(contentPendingIntent)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

    if (activeDuration != CaffeineDuration.INFINITE) {
      builder.addAction(0, getString(R.string.notification_action_extend), extendPendingIntent)
    }

    builder.addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
    return builder.build()
  }

  override fun onDestroy() {
    tickerJob?.cancel()
    releaseScreenWakeLock()
    unregisterScreenOffReceiver()
    isInForeground = false
    isServiceRunning = false
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val CHANNEL_ID = "caffeine_active_channel"
    const val NOTIFICATION_ID = 3001
    private const val WAKE_LOCK_TAG = "NothingCaffeine:ScreenWakeLock"

    const val ACTION_START = "com.example.action.CAFFEINE_START"
    const val ACTION_STOP = "com.example.action.CAFFEINE_STOP"
    const val ACTION_TOGGLE = "com.example.action.CAFFEINE_TOGGLE"
    const val ACTION_SELECT_PRESET = "com.example.action.CAFFEINE_SELECT_PRESET"
    const val ACTION_EXTEND = "com.example.action.CAFFEINE_EXTEND"
    const val ACTION_SYNC_STATE = "com.example.action.CAFFEINE_SYNC_STATE"
    const val EXTRA_DURATION_ID = "extra_duration_id"
    const val EXTRA_FROM_WIDGET = "extra_from_widget"

    @Volatile var isServiceRunning: Boolean = false
      private set

    fun requestTileSync(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        try {
          TileService.requestListeningState(
            context,
            ComponentName(context, CaffeineTileService::class.java),
          )
        } catch (_: Exception) {
        }
      }
    }

    fun syncToRepositoryState(context: Context) {
      val state = CaffeineRepository.getInstance(context).state.value
      if (state.isActive) {
        val intent = Intent(context, CaffeineService::class.java).apply { action = ACTION_SYNC_STATE }
        if (isServiceRunning) {
          try {
            context.startService(intent)
            return
          } catch (_: Exception) {
          }
        }
        ContextCompat.startForegroundService(context, intent)
      } else {
        stop(context)
      }
    }

    fun startWithDuration(context: Context, duration: CaffeineDuration) {
      val intent =
        Intent(context, CaffeineService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_DURATION_ID, duration.id)
        }
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, CaffeineService::class.java).apply { action = ACTION_STOP }
      if (isServiceRunning) {
        try {
          context.startService(intent)
          return
        } catch (_: Exception) {
          try {
            context.stopService(intent)
          } catch (_: Exception) {
          }
        }
      }
      CaffeineRepository.getInstance(context).deactivate()
      CaffeineWidgetProvider.updateAllWidgets(context)
      M3WidgetProvider.updateAllWidgets(context)
      requestTileSync(context)
    }

    fun extendFiveMinutes(context: Context) {
      val intent = Intent(context, CaffeineService::class.java).apply { action = ACTION_EXTEND }
      if (isServiceRunning) {
        try {
          context.startService(intent)
          return
        } catch (_: Exception) {
        }
      }
      ContextCompat.startForegroundService(context, intent)
    }

    private fun buildInServiceActionPendingIntent(
      context: Context,
      requestCode: Int,
      action: String,
    ): PendingIntent {
      val intent = Intent(context, CaffeineService::class.java).apply { this.action = action }
      val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      return PendingIntent.getService(context, requestCode, intent, flags)
    }

    fun buildServicePendingIntent(
      context: Context,
      requestCode: Int,
      action: String,
      durationId: String?,
      fromWidget: Boolean = false,
    ): PendingIntent {
      val intent =
        Intent(context, CaffeineService::class.java).apply {
          this.action = action
          if (durationId != null) {
            putExtra(EXTRA_DURATION_ID, durationId)
          }
          if (fromWidget) {
            putExtra(EXTRA_FROM_WIDGET, true)
          }
        }
      val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        PendingIntent.getForegroundService(context, requestCode, intent, flags)
      } else {
        PendingIntent.getService(context, requestCode, intent, flags)
      }
    }
  }
}
