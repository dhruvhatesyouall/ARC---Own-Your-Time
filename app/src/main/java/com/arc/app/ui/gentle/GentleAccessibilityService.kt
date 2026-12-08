package com.arc.app.ui.gentle

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Only receives window-change events; never requests the window's contents. */
class GentleAccessibilityService : AccessibilityService() {
    private lateinit var prefs: SharedPreferences
    private var overlay: View? = null
    private var lastPackage: String? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        if (!prefs.getBoolean("enabled", false)) hideReminder()
    }
    override fun onServiceConnected() {
        prefs = getSharedPreferences("arc_gentle", 0)
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::prefs.isInitialized || event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val name = event.packageName?.toString() ?: return
        if (name == packageName) return
        if (!prefs.getBoolean("enabled", false)) { hideReminder(); lastPackage = null; return }
        if (name == lastPackage) return
        lastPackage = name
        hideReminder()
        if (name in (prefs.getStringSet("packages", emptySet()) ?: emptySet())) showReminder()
    }
    private fun showReminder() {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(16))
            background = GradientDrawable().apply { setColor(Color.rgb(30, 30, 42)); cornerRadius = dp(28).toFloat() }
            addView(TextView(context).apply { text = "Take a moment"; setTextColor(Color.WHITE); textSize = 23f; setTypeface(null, Typeface.BOLD) })
            addView(TextView(context).apply { text = "Is this how you want to spend your time right now?"; setTextColor(Color.LTGRAY); textSize = 16f; setPadding(0, dp(12), 0, dp(12)) })
            addView(Button(context).apply { text = "Continue to app"; setOnClickListener { hideReminder() } })
            addView(Button(context).apply { text = "Go to home screen"; setOnClickListener { hideReminder(); performGlobalAction(GLOBAL_ACTION_HOME) } })
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_DIM_BEHIND,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER; horizontalMargin = 0.05f; dimAmount = 0.45f }
        try { getSystemService(WindowManager::class.java).addView(panel, params); overlay = panel } catch (_: RuntimeException) { overlay = null }
    }
    private fun hideReminder() {
        val current = overlay ?: return
        overlay = null
        try { getSystemService(WindowManager::class.java).removeView(current) } catch (_: IllegalArgumentException) { }
    }
    override fun onInterrupt() { hideReminder() }
    override fun onDestroy() {
        hideReminder()
        if (::prefs.isInitialized) prefs.unregisterOnSharedPreferenceChangeListener(listener)
        super.onDestroy()
    }
}
