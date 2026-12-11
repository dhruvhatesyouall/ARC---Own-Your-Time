package com.arc.app.ui.focus

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.roundToInt

internal class FocusBlockPopup(
    context: Context,
    appName: String,
    icon: Drawable?,
    onAccess: (Int) -> Unit,
    onClose: () -> Unit,
    onHome: () -> Unit
) : FrameLayout(context) {
    private val mint = 0xFFE6F9ED.toInt()
    private val muted = 0xFFD0DCD8.toInt()
    private val status = text("Trying to move $appName out of the foreground…", 14, muted)

    init {
        setBackgroundColor(0xE6071313.toInt())
        isClickable = true
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = surface(0xFF112823.toInt(), 24, 0xFF39594C.toInt())
        }
        val header = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            if (icon != null) {
                addView(ImageView(context).apply { setImageDrawable(icon) },
                    LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(12) })
            }
            addView(text("$appName is restricted", 22, Color.WHITE, bold = true),
                LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        }
        card.addView(header)
        card.addView(status, rowParams(12))
        card.addView(text("Allow temporary access", 16, Color.WHITE, bold = true), rowParams(20))
        val durations = LinearLayout(context).apply {
            listOf(1, 5, 10).forEachIndexed { index, minutes ->
                addView(button("$minutes min") { onAccess(minutes) },
                    LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (index > 0) marginStart = dp(8)
                    })
            }
        }
        card.addView(durations, rowParams(8))
        card.addView(button("Close app", primary = true, action = onClose), rowParams(16))
        card.addView(button("Return to home screen", action = onHome), rowParams(8))
        val scroll = ScrollView(context).apply {
            isFillViewport = false
            addView(card, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        val width = minOf(dp(420), (resources.displayMetrics.widthPixels - dp(32)).coerceAtLeast(dp(1)))
        addView(scroll, LayoutParams(width, LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            topMargin = dp(16)
            bottomMargin = dp(16)
        })
    }

    fun showStatus(message: String) {
        if (status.text != message) status.text = message
    }

    private fun rowParams(top: Int) =
        LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }

    private fun text(value: String, size: Int, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun button(label: String, primary: Boolean = false, action: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        minimumHeight = dp(48)
        minHeight = dp(48)
        minimumWidth = 0
        minWidth = 0
        setPadding(dp(4), dp(8), dp(4), dp(8))
        val color = if (primary) mint else 0xFF23443A.toInt()
        setTextColor(if (primary) 0xFF09251B.toInt() else Color.WHITE)
        background = RippleDrawable(ColorStateList.valueOf(0x308DBBAA), surface(color, 14), null)
        setOnClickListener { action() }
    }

    private fun surface(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
