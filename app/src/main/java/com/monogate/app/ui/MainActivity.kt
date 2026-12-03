package com.monogate.app.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.monogate.app.MonoGateApplication
import com.monogate.app.data.InstalledApp
import com.monogate.app.data.ThemeMode
import com.monogate.app.service.AppMonitorService
import com.monogate.app.service.PermissionHelper
import com.monogate.app.ui.components.SettingsSheet
import com.monogate.app.ui.screens.HomeScreen
import com.monogate.app.ui.theme.MonoGateTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission status is refreshed on resume and when state syncs.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as MonoGateApplication
        val container = app.container

        setContent {
            val state by container.preferencesRepository.stateFlow.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            val lifecycleOwner = LocalLifecycleOwner.current

            var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
            var isLoadingApps by remember { mutableStateOf(true) }
            var showSettings by remember { mutableStateOf(false) }

            var hasUsageAccess by remember {
                mutableStateOf(PermissionHelper.hasUsageStatsPermission(this@MainActivity))
            }
            var hasOverlay by remember {
                mutableStateOf(PermissionHelper.hasOverlayPermission(this@MainActivity))
            }
            var hasNotification by remember {
                mutableStateOf(PermissionHelper.hasNotificationPermission(this@MainActivity))
            }
            var isBatteryUnrestricted by remember {
                mutableStateOf(PermissionHelper.isIgnoringBatteryOptimizations(this@MainActivity))
            }

            fun refreshPermissionsAndSync() {
                hasUsageAccess = PermissionHelper.hasUsageStatsPermission(this@MainActivity)
                hasOverlay = PermissionHelper.hasOverlayPermission(this@MainActivity)
                hasNotification = PermissionHelper.hasNotificationPermission(this@MainActivity)
                isBatteryUnrestricted =
                    PermissionHelper.isIgnoringBatteryOptimizations(this@MainActivity)
                AppMonitorService.syncServiceState(this@MainActivity, state)
            }

            fun loadApps() {
                scope.launch {
                    isLoadingApps = true
                    installedApps = container.appRepository.getInstalledApps()
                    isLoadingApps = false
                }
            }

            val isDarkTheme = when (state.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LaunchedEffect(isDarkTheme) {
                val style = if (isDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            LaunchedEffect(Unit) {
                loadApps()
                container.preferencesRepository.pruneExpiredUnlocks()
            }

            LaunchedEffect(state.isLoaded, state.protectionEnabled, state.gatedPackages, hasUsageAccess, hasOverlay) {
                if (state.isLoaded) {
                    AppMonitorService.syncServiceState(this@MainActivity, state)
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        container.gateSessionManager.requestDismissIfActive()
                        refreshPermissionsAndSync()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            MonoGateTheme(themeMode = state.themeMode) {
                HomeScreen(
                    state = state,
                    installedApps = installedApps,
                    isLoadingApps = isLoadingApps,
                    appRepository = container.appRepository,
                    hasUsageAccess = hasUsageAccess,
                    hasOverlay = hasOverlay,
                    hasNotification = hasNotification,
                    onToggleProtection = {
                        scope.launch {
                            container.preferencesRepository.setProtectionEnabled(!state.protectionEnabled)
                        }
                    },
                    onToggleAppGated = { pkg ->
                        scope.launch {
                            container.preferencesRepository.togglePackageGated(pkg)
                        }
                    },
                    onRevokeUnlock = { pkg ->
                        scope.launch {
                            container.preferencesRepository.revokeUnlock(pkg)
                        }
                    },
                    onRefreshApps = ::loadApps,
                    onOpenSettings = { showSettings = true },
                    onRequestUsageAccess = {
                        PermissionHelper.openUsageAccessSettings(this@MainActivity)
                    },
                    onRequestOverlay = {
                        PermissionHelper.openOverlaySettings(this@MainActivity)
                    },
                    onRequestNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        }
                    }
                )

                if (showSettings) {
                    SettingsSheet(
                        state = state,
                        hasUsageAccess = hasUsageAccess,
                        hasOverlay = hasOverlay,
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        onDismiss = { showSettings = false },
                        onSetProtectionEnabled = { enabled ->
                            scope.launch {
                                container.preferencesRepository.setProtectionEnabled(enabled)
                            }
                        },
                        onSetFloatingTimerEnabled = { enabled ->
                            scope.launch {
                                container.preferencesRepository.setFloatingTimerEnabled(enabled)
                            }
                        },
                        onSetUnlockMinutes = { minutes ->
                            scope.launch {
                                container.preferencesRepository.setUnlockDurationMinutes(minutes)
                            }
                        },
                        onSetDifficulty = { difficulty ->
                            scope.launch {
                                container.preferencesRepository.setDifficulty(difficulty)
                            }
                        },
                        onToggleOperation = { op ->
                            scope.launch {
                                container.preferencesRepository.toggleOperation(op)
                            }
                        },
                        onSetProblemsPerUnlock = { count ->
                            scope.launch {
                                container.preferencesRepository.setProblemsPerUnlock(count)
                            }
                        },
                        onSetQuestionTimeoutSeconds = { seconds ->
                            scope.launch {
                                container.preferencesRepository.setQuestionTimeoutSeconds(seconds)
                            }
                        },
                        onSetThemeMode = { mode ->
                            scope.launch {
                                container.preferencesRepository.setThemeMode(mode)
                            }
                        },
                        onSetMonochromeIcons = { enabled ->
                            scope.launch {
                                container.preferencesRepository.setMonochromeIcons(enabled)
                            }
                        },
                        onTestMathGate = {
                            startActivity(
                                MathGateActivity.createIntent(
                                    context = this@MainActivity,
                                    targetPackage = packageName,
                                    isPreview = true
                                )
                            )
                        },
                        onOpenUsageAccess = {
                            PermissionHelper.openUsageAccessSettings(this@MainActivity)
                        },
                        onOpenOverlay = {
                            PermissionHelper.openOverlaySettings(this@MainActivity)
                        },
                        onOpenBatterySettings = {
                            PermissionHelper.openBatteryOptimizationSettings(this@MainActivity)
                        }
                    )
                }
            }
        }
    }
}
