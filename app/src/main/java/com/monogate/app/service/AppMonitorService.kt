package com.monogate.app.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.monogate.app.MonoGateApplication
import com.monogate.app.R
import com.monogate.app.data.MonoGateState
import com.monogate.app.domain.GateDecision
import com.monogate.app.domain.GateDecisionEngine
import com.monogate.app.domain.UnlockTracker
import com.monogate.app.ui.MainActivity
import com.monogate.app.ui.MathGateActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var observerJob: Job? = null

    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var powerManager: PowerManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var floatingTimerOverlay: FloatingTimerOverlay

    @Volatile
    private var isScreenActive = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenActive = false
                    floatingTimerOverlay.hide()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> isScreenActive = true
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val app = application as MonoGateApplication
        floatingTimerOverlay = FloatingTimerOverlay(this) { pkg ->
            serviceScope.launch {
                app.container.preferencesRepository.revokeUnlock(pkg)
                launchGateActivity(pkg)
            }
        }

        isScreenActive = powerManager.isInteractive && !keyguardManager.isKeyguardLocked

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val initialCount = app.container.preferencesRepository.currentState.gatedPackages.size
        startForegroundWithNotification(initialCount)

        observeState(app)
        startMonitoring(app)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        floatingTimerOverlay.hide()
        monitorJob?.cancel()
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun observeState(app: MonoGateApplication) {
        observerJob?.cancel()
        observerJob = serviceScope.launch {
            var lastCount = -1
            app.container.preferencesRepository.stateFlow.collect { state ->
                if (state.isLoaded && (!state.protectionEnabled || state.gatedPackages.isEmpty())) {
                    floatingTimerOverlay.hide()
                    app.container.gateSessionManager.requestDismissIfActive()
                    stopSelf()
                    return@collect
                }
                if (state.gatedPackages.size != lastCount) {
                    lastCount = state.gatedPackages.size
                    notificationManager.notify(
                        NOTIFICATION_ID,
                        buildNotification(lastCount)
                    )
                }
            }
        }
    }

    private fun startMonitoring(app: MonoGateApplication) {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val prefsRepo = app.container.preferencesRepository
            val gateSessionManager = app.container.gateSessionManager

            var lastEventTimestamp = System.currentTimeMillis() - INITIAL_LOOKBACK_MS
            var currentForegroundPackage: String? = null
            var lastLaunchPackage: String? = null
            var lastLaunchElapsedMs = 0L

            while (isActive) {
                val state: MonoGateState = prefsRepo.currentState
                if (!state.isLoaded) {
                    delay(300L)
                    continue
                }

                if (!state.protectionEnabled ||
                    state.gatedPackages.isEmpty() ||
                    !PermissionHelper.hasCorePermissions(this@AppMonitorService)
                ) {
                    floatingTimerOverlay.hide()
                    delay(1_200L)
                    continue
                }

                val interactiveNow = isScreenActive &&
                    powerManager.isInteractive &&
                    !keyguardManager.isKeyguardLocked

                if (!interactiveNow) {
                    floatingTimerOverlay.hide()
                    delay(IDLE_POLL_MS)
                    continue
                }

                val nowEpoch = System.currentTimeMillis()
                val begin = (lastEventTimestamp + 1L).coerceAtLeast(nowEpoch - INITIAL_LOOKBACK_MS)
                val events = runCatching {
                    usageStatsManager.queryEvents(begin, nowEpoch)
                }.getOrNull()

                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        if (event.timeStamp > lastEventTimestamp) {
                            lastEventTimestamp = event.timeStamp
                        }
                        if (isForegroundEvent(event.eventType)) {
                            val pkg = event.packageName ?: continue
                            if (pkg == SYSTEM_UI_PACKAGE) continue

                            if (pkg == packageName) {
                                if (event.className == MainActivity::class.java.name ||
                                    (event.className == null && gateSessionManager.activeSession.value == null)
                                ) {
                                    currentForegroundPackage = pkg
                                }
                            } else {
                                currentForegroundPackage = pkg
                            }
                        }
                    }
                }

                val activeSession = gateSessionManager.activeSession.value
                val activeGatePackage = if (activeSession != null && !activeSession.isPreview) {
                    activeSession.packageName
                } else {
                    null
                }

                val decision = GateDecisionEngine.evaluate(
                    protectionEnabled = state.protectionEnabled,
                    foregroundPackage = currentForegroundPackage,
                    ownPackage = packageName,
                    gatedPackages = state.gatedPackages,
                    unlockExpiryMillis = currentForegroundPackage?.let { state.unlockExpiries[it] },
                    nowEpochMillis = nowEpoch,
                    activeGatePackage = activeGatePackage,
                    lastLaunchPackage = lastLaunchPackage,
                    lastLaunchElapsedMillis = lastLaunchElapsedMs,
                    nowElapsedMillis = SystemClock.elapsedRealtime()
                )

                when (decision) {
                    GateDecision.NoOp -> Unit
                    GateDecision.DismissGate -> gateSessionManager.requestDismissIfActive()
                    is GateDecision.ShowGate -> {
                        floatingTimerOverlay.hide()
                        lastLaunchPackage = decision.packageName
                        lastLaunchElapsedMs = SystemClock.elapsedRealtime()
                        launchGateActivity(decision.packageName)
                    }
                }

                val fgPkg = currentForegroundPackage
                val fgExpiry = fgPkg?.let { state.unlockExpiries[it] }
                val shouldShowFloatingTimer = state.floatingTimerEnabled &&
                    activeSession == null &&
                    decision !is GateDecision.ShowGate &&
                    fgPkg != null &&
                    fgPkg != packageName &&
                    fgPkg in state.gatedPackages &&
                    UnlockTracker.isUnlocked(fgExpiry, nowEpoch)

                if (shouldShowFloatingTimer && fgPkg != null) {
                    floatingTimerOverlay.showOrUpdate(
                        packageName = fgPkg,
                        remainingMillis = UnlockTracker.remainingMillis(fgExpiry, nowEpoch),
                        themeMode = state.themeMode
                    )
                } else {
                    floatingTimerOverlay.hide()
                }

                delay(ACTIVE_POLL_MS)
            }
        }
    }

    private fun launchGateActivity(targetPackage: String) {
        val intent = MathGateActivity.createIntent(
            context = this,
            targetPackage = targetPackage,
            isPreview = false
        )
        runCatching { startActivity(intent) }
    }

    private fun isForegroundEvent(eventType: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
        }
    }

    private fun startForegroundWithNotification(gatedCount: Int) {
        val notification = buildNotification(gatedCount)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                0
            )
        }
    }

    private fun buildNotification(gatedCount: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = when (gatedCount) {
            0 -> "Ready • Select distracting apps"
            1 -> "Shielding 1 distracting app"
            else -> "Shielding $gatedCount distracting apps"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle("MonoGate Active")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "monogate_shield"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.monogate.app.ACTION_STOP_MONITOR"
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        private const val INITIAL_LOOKBACK_MS = 60_000L
        private const val ACTIVE_POLL_MS = 420L
        private const val IDLE_POLL_MS = 1_200L

        fun syncServiceState(context: Context, state: MonoGateState) {
            val shouldRun = state.isLoaded &&
                state.protectionEnabled &&
                state.gatedPackages.isNotEmpty() &&
                PermissionHelper.hasCorePermissions(context)

            if (shouldRun) {
                start(context)
            } else {
                stop(context)
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, AppMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AppMonitorService::class.java)
            runCatching { context.stopService(intent) }
        }
    }
}
