package com.monogate.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.monogate.app.data.ThemeMode
import com.monogate.app.domain.UnlockTracker
import kotlin.math.abs

class FloatingTimerOverlay(
    private val context: Context,
    private val onLockRequested: (String) -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val density = context.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var rootContainer: LinearLayout? = null
    private var dotView: View? = null
    private var timerTextView: TextView? = null
    private var lockActionView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var currentPackage: String? = null
    private var isExpanded = false
    private var lastIsDarkTheme: Boolean? = null
    private var lastIsUrgent: Boolean? = null

    private var savedX: Int? = null
    private var savedY: Int? = null

    private val collapseRunnable = Runnable {
        isExpanded = false
        lockActionView?.visibility = View.GONE
        updateContainerLayout()
    }

    fun showOrUpdate(
        packageName: String,
        remainingMillis: Long,
        themeMode: ThemeMode
    ) {
        mainHandler.post {
            if (!PermissionHelper.hasOverlayPermission(context)) {
                hideInternal()
                return@post
            }

            currentPackage = packageName
            ensureAttached()

            val isDark = resolveIsDarkTheme(themeMode)
            val isUrgent = remainingMillis <= URGENT_THRESHOLD_MS

            if (isDark != lastIsDarkTheme || isUrgent != lastIsUrgent) {
                applyMonochromeStyle(isDark = isDark, isUrgent = isUrgent)
                lastIsDarkTheme = isDark
                lastIsUrgent = isUrgent
            }

            timerTextView?.text = UnlockTracker.formatCountdown(remainingMillis)
        }
    }

    fun hide() {
        mainHandler.post {
            hideInternal()
        }
    }

    private fun hideInternal() {
        mainHandler.removeCallbacks(collapseRunnable)
        isExpanded = false
        currentPackage = null
        lastIsDarkTheme = null
        lastIsUrgent = null
        val view = rootContainer ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        rootContainer = null
        dotView = null
        timerTextView = null
        lockActionView = null
        layoutParams = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureAttached() {
        if (rootContainer != null) return

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(6f).toFloat()
            setPadding(dp(12f), dp(7f), dp(12f), dp(7f))
        }

        val dot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(6f), dp(6f)).apply {
                marginEnd = dp(7f)
            }
        }

        val timerText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.MONOSPACE
            paint.isFakeBoldText = true
            fontFeatureSettings = "tnum"
            includeFontPadding = false
            text = "10:00"
        }

        val lockButton = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
            paint.isFakeBoldText = true
            letterSpacing = 0.08f
            includeFontPadding = false
            text = "LOCK"
            visibility = View.GONE
            setPadding(dp(9f), dp(4f), dp(9f), dp(4f))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(8f)
            }
            setOnClickListener {
                val pkg = currentPackage ?: return@setOnClickListener
                hideInternal()
                onLockRequested(pkg)
            }
        }

        container.addView(dot)
        container.addView(timerText)
        container.addView(lockButton)

        val (screenW, screenH) = getScreenSize()
        val defaultX = savedX ?: (screenW - dp(104f)).coerceAtLeast(dp(12f))
        val defaultY = savedY ?: (getStatusBarHeight() + dp(12f))

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = defaultX
            y = defaultY
        }

        var initialX = 0
        var initialY = 0
        var downRawX = 0f
        var downRawY = 0f
        var isDragging = false

        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val (w, h) = getScreenSize()
                        val maxX = (w - view.width - dp(8f)).coerceAtLeast(dp(8f))
                        val maxY = (h - view.height - dp(16f)).coerceAtLeast(dp(8f))
                        params.x = (initialX + dx).coerceIn(dp(8f), maxX)
                        params.y = (initialY + dy).coerceIn(dp(8f), maxY)
                        savedX = params.x
                        savedY = params.y
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        toggleLockAction()
                    }
                    true
                }
                else -> false
            }
        }

        rootContainer = container
        dotView = dot
        timerTextView = timerText
        lockActionView = lockButton
        layoutParams = params

        runCatching { windowManager.addView(container, params) }
    }

    private fun toggleLockAction() {
        mainHandler.removeCallbacks(collapseRunnable)
        isExpanded = !isExpanded
        lockActionView?.visibility = if (isExpanded) View.VISIBLE else View.GONE
        updateContainerLayout()
        if (isExpanded) {
            mainHandler.postDelayed(collapseRunnable, EXPAND_AUTO_HIDE_MS)
        }
    }

    private fun updateContainerLayout() {
        val container = rootContainer ?: return
        val params = layoutParams ?: return
        runCatching { windowManager.updateViewLayout(container, params) }
    }

    private fun applyMonochromeStyle(isDark: Boolean, isUrgent: Boolean) {
        val container = rootContainer ?: return
        val dot = dotView ?: return
        val timerText = timerTextView ?: return
        val lockButton = lockActionView ?: return

        val bgColor: Int
        val borderColor: Int
        val fgColor: Int
        val chipBgColor: Int
        val chipFgColor: Int

        if (isUrgent) {
            if (isDark) {
                bgColor = Color.parseColor("#F5FFFFFF")
                borderColor = Color.parseColor("#FFFFFF")
                fgColor = Color.parseColor("#000000")
                chipBgColor = Color.parseColor("#0A0A0A")
                chipFgColor = Color.parseColor("#FFFFFF")
            } else {
                bgColor = Color.parseColor("#F50A0A0A")
                borderColor = Color.parseColor("#0A0A0A")
                fgColor = Color.parseColor("#FFFFFF")
                chipBgColor = Color.parseColor("#FFFFFF")
                chipFgColor = Color.parseColor("#0A0A0A")
            }
        } else if (isDark) {
            bgColor = Color.parseColor("#EB0B0B0B")
            borderColor = Color.parseColor("#424242")
            fgColor = Color.parseColor("#FFFFFF")
            chipBgColor = Color.parseColor("#FFFFFF")
            chipFgColor = Color.parseColor("#000000")
        } else {
            bgColor = Color.parseColor("#F2FFFFFF")
            borderColor = Color.parseColor("#C2C2BC")
            fgColor = Color.parseColor("#0A0A0A")
            chipBgColor = Color.parseColor("#0A0A0A")
            chipFgColor = Color.parseColor("#FFFFFF")
        }

        container.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(100f).toFloat()
            setColor(bgColor)
            setStroke(dp(1f), borderColor)
        }

        dot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fgColor)
        }

        timerText.setTextColor(fgColor)

        lockButton.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(100f).toFloat()
            setColor(chipBgColor)
        }
        lockButton.setTextColor(chipFgColor)
    }

    private fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean {
        return when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                mask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun getStatusBarHeight(): Int {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else dp(24f)
    }

    private fun dp(value: Float): Int = (value * density).toInt().coerceAtLeast(1)

    companion object {
        private const val URGENT_THRESHOLD_MS = 60_000L
        private const val EXPAND_AUTO_HIDE_MS = 3_500L
    }
}
