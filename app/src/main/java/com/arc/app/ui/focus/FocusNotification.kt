package com.arc.app.ui.focus

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import com.arc.app.MainActivity
import java.util.Locale

/** Quiet notification managed by Android; no background polling or foreground service. */
internal class FocusNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val channelId = "focus_timer_silent_v1"
    private val id = 2501

    fun update(state: FocusState) {
        if (state.status != "RUNNING" && state.status != "PAUSED") {
            manager.cancel(id)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        manager.createNotificationChannel(NotificationChannel(channelId, "Focus timer", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Silent progress for an ARC focus session"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        })
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val open = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val running = state.status == "RUNNING"
        val remaining = if (running) (state.deadlineMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L) else state.remainingMs
        if (running && remaining == 0L) { manager.cancel(id); return }
        val seconds = (remaining + 999L) / 1000L
        val text = if (running) "Focus session in progress · tap to open ARC" else String.format(Locale.getDefault(), "Paused · %02d:%02d remaining", seconds / 60, seconds % 60)
        val builder = Notification.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (running) "Focus session" else "Focus paused")
            .setContentText(text)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
        if (running) {
            // Android 16+ may promote eligible ongoing notifications to a status-bar chip.
            if (Build.VERSION.SDK_INT >= 36) {
                val extras = android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true) }
                builder.addExtras(extras)
            }
            builder.setWhen(System.currentTimeMillis() + remaining)
                .setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
                .setTimeoutAfter(remaining)
        } else {
            builder.setShowWhen(false)
        }
        try { manager.notify(id, builder.build()) } catch (_: SecurityException) { /* timer still works */ }
    }
}
