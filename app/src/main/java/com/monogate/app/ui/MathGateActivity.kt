package com.monogate.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.monogate.app.MonoGateApplication
import com.monogate.app.ui.screens.MathGateScreen
import com.monogate.app.ui.theme.MonoGateTheme
import kotlinx.coroutines.launch

class MathGateActivity : ComponentActivity() {

    private val targetPackageState = mutableStateOf("")
    private val isPreviewState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val transparentDark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = transparentDark, navigationBarStyle = transparentDark)

        readExtras(intent)

        val app = application as MonoGateApplication
        val container = app.container

        if (targetPackageState.value.isBlank()) {
            finish()
            return
        }

        container.gateSessionManager.onGateShown(
            packageName = targetPackageState.value,
            isPreview = isPreviewState.value
        )

        lifecycleScope.launch {
            container.gateSessionManager.dismissEvents.collect {
                if (!isPreviewState.value && !isFinishing) {
                    finish()
                }
            }
        }

        setContent {
            val state by container.preferencesRepository.stateFlow.collectAsStateWithLifecycle()
            val targetPackage = targetPackageState.value
            val isPreview = isPreviewState.value
            var appLabel by remember(targetPackage) {
                mutableStateOf(if (isPreview) "MonoGate Preview" else targetPackage)
            }

            LaunchedEffect(targetPackage, isPreview) {
                appLabel = if (isPreview) {
                    "MonoGate Preview"
                } else {
                    container.appRepository.getAppLabel(targetPackage)
                }
            }

            fun exitToHome() {
                container.gateSessionManager.onGateClosed(targetPackage)
                if (!isPreview) {
                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    runCatching { startActivity(homeIntent) }
                }
                finish()
            }

            BackHandler {
                exitToHome()
            }

            MonoGateTheme(themeMode = state.themeMode) {
                MathGateScreen(
                    targetPackage = targetPackage,
                    appLabel = appLabel,
                    isPreview = isPreview,
                    unlockMinutes = state.unlockDurationMinutes,
                    difficulty = state.difficulty,
                    allowedOperations = state.allowedOperations,
                    totalProblems = state.problemsPerUnlock,
                    questionTimeoutSeconds = state.questionTimeoutSeconds,
                    monochromeIcons = state.monochromeIcons,
                    appRepository = container.appRepository,
                    onUnlocked = {
                        lifecycleScope.launch {
                            if (!isPreview) {
                                container.preferencesRepository.grantUnlock(
                                    packageName = targetPackage,
                                    durationMinutes = state.unlockDurationMinutes
                                )
                            }
                            container.gateSessionManager.onGateClosed(targetPackage)
                            finish()
                        }
                    },
                    onExitApp = ::exitToHome
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
        val app = application as MonoGateApplication
        if (targetPackageState.value.isNotBlank()) {
            app.container.gateSessionManager.onGateShown(
                packageName = targetPackageState.value,
                isPreview = isPreviewState.value
            )
        }
    }

    override fun onDestroy() {
        val app = application as MonoGateApplication
        app.container.gateSessionManager.onGateClosed(targetPackageState.value)
        super.onDestroy()
    }

    private fun readExtras(intent: Intent?) {
        targetPackageState.value = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        isPreviewState.value = intent?.getBooleanExtra(EXTRA_IS_PREVIEW, false) ?: false
    }

    companion object {
        private const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        private const val EXTRA_IS_PREVIEW = "extra_is_preview"

        fun createIntent(
            context: Context,
            targetPackage: String,
            isPreview: Boolean
        ): Intent {
            return Intent(context, MathGateActivity::class.java).apply {
                putExtra(EXTRA_TARGET_PACKAGE, targetPackage)
                putExtra(EXTRA_IS_PREVIEW, isPreview)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            }
        }
    }
}
