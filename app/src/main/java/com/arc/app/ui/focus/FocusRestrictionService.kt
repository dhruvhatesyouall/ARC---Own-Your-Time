package com.arc.app.ui.focus

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import com.arc.app.ArcApplication
import com.arc.app.MainActivity
import com.arc.app.domain.restriction.Decision
import com.arc.app.domain.restriction.Mode
import com.arc.app.domain.restriction.RestrictionEngine
import com.arc.app.domain.restriction.RestrictionInput
import com.arc.app.system.usage.AndroidUsageSource
import com.arc.app.system.usage.UsageReadResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.LocalDate
import java.time.ZoneId

class FocusRestrictionService : Service() {
    private val timer get() = (application as ArcApplication).focusTimer
    private val plans get() = (application as ArcApplication).focusPlans
    private val restrictions by lazy { FocusRestrictions(this) }
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val usage by lazy { getSystemService(UsageStatsManager::class.java) }
    private val usageSource by lazy { AndroidUsageSource(this) }
    private var usageDay: Pair<LocalDate, ZoneId>? = null
    private var dailyUsage = emptyMap<String, Long>()
    private var nextUsageRead = 0L
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitor: Job? = null
    private var deadline = 0L
    private var activeStartId = 0
    private var block: BlockedApp? = null
    private val temporaryAccess = mutableMapOf<String, Long>()
    private var noticeShown: RestrictionNotice? = null
    private var failure: String? = null

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeStartId = startId
        val requested = intent?.getLongExtra(DEADLINE, 0L) ?: 0L
        when (intent?.action) {
            END -> {
                if (isCurrent(requested)) timer.stop()
                if (monitor?.isActive != true) stopSelf(startId)
                return START_NOT_STICKY
            }
            STOP_PLAN -> {
                plans.stopAll()
                if (monitor?.isActive != true) stopSelf(startId)
                return START_NOT_STICKY
            }
        }
        if (isCurrent(requested) && requested != deadline) {
            if (!plans.state.value.blocking) temporaryAccess.clear()
            deadline = requested
        }
        failure = null
        try {
            val notice = currentNotice()
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification(notice), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification(notice))
            }
            noticeShown = notice
            if (monitor?.isActive != true) monitor = scope.launch { monitorApps() }
        } catch (_: RuntimeException) {
            fail("Focus restrictions could not start. Open ARC and try again.")
        }
        return START_NOT_STICKY
    }

    private fun isCurrent(session: Long): Boolean {
        val state = timer.state.value
        return session > SystemClock.elapsedRealtime() && state.status == "RUNNING" && state.deadlineMs == session
    }

    private fun currentNotice(): RestrictionNotice {
        val plan = plans.state.value
        return RestrictionNotice(if (isCurrent(deadline)) deadline else 0L, plan.manual, plan.armed, plan.inWindow, plan.limitsEnabled)
    }

    private fun blockingNow(): Boolean {
        val plan = plans.state.value
        return isCurrent(deadline) || plan.manual || plan.limitsEnabled ||
            (plan.armed && plan.schedule.isActive(LocalDateTime.now()))
    }

    private suspend fun monitorApps() {
        var foreground: ForegroundApp? = null
        var from = 0L
        var lastNow = System.currentTimeMillis()
        try {
            while (true) {
                if (deadline != 0L) timer.updateRemaining()
                val plan = plans.state.value
                plans.updateWindow(plan.armed && plan.schedule.isActive(LocalDateTime.now()))
                if (!isCurrent(deadline) && !plan.enabled) break

                val missing = restrictions.missingPermissions()
                if (missing.isNotEmpty()) {
                    fail("Restrictions stopped. Enable ${missing.joinToString()}, then restart restrictions in ARC.")
                    return
                }
                val selected = restrictions.selected
                if (selected.isEmpty() && (plan.manual || plan.armed)) plans.clearAppBlocking()
                if (!isCurrent(deadline) && !plans.state.value.enabled) break
                if (isCurrent(deadline)) timer.reportRestrictions("App restrictions active")
                val notice = currentNotice()
                if (noticeShown != notice) {
                    getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(notice))
                    noticeShown = notice
                }

                val blocking = blockingNow()
                val now = System.currentTimeMillis()
                if (!blocking || !canDisplay()) {
                    foreground = null
                    from = 0L
                    removeOverlay()
                    if (!blocking) temporaryAccess.clear()
                } else {
                    if (from == 0L || now < lastNow || now - lastNow > 10_000L) {
                        foreground = null
                        from = now - INITIAL_LOOKBACK_MS
                        removeOverlay()
                    }
                    foreground = withContext(Dispatchers.IO) { readForeground(from, now, foreground) }
                    from = now - EVENT_OVERLAP_MS
                    refreshDailyUsage(foreground?.packageName)
                    if (blockingNow() && canDisplay()) updatePopup(foreground?.packageName, restrictions.selected)
                    else removeOverlay()
                }
                lastNow = now
                delay(if (blocking) POLL_MS else WAITING_POLL_MS)
            }
            removeOverlay()
            stopSelf(activeStartId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            fail("Restrictions could not monitor or cover apps. Open ARC and try again.")
        }
    }

    private fun shouldCover(packageName: String, selected: Set<String>): Boolean {
        val plan = plans.state.value
        val immediate = packageName in selected &&
            (isCurrent(deadline) || plan.manual || (plan.armed && plan.schedule.isActive(LocalDateTime.now())))
        val limit = plan.limits[packageName]?.takeIf { plan.limitsEnabled }
        if (!immediate && limit == null) return false
        return RestrictionEngine.decide(
            RestrictionInput(
                mode = Mode.FOCUS,
                selected = true,
                essential = !restrictions.canCover(packageName),
                usageAccess = true,
                detectionServiceAvailable = true,
                sessionActive = immediate,
                appBlockEnabled = immediate,
                timeBlockEnabled = limit != null,
                observedUsageMs = dailyUsage[packageName],
                dailyLimitMs = limit
            )
        ) == Decision.RESTRICT
    }

    private suspend fun refreshDailyUsage(packageName: String?) {
        val zone = ZoneId.systemDefault()
        val day = LocalDate.now(zone) to zone
        if (usageDay != day) {
            usageDay = day
            dailyUsage = emptyMap()
            nextUsageRead = 0L
        }
        val plan = plans.state.value
        if (!plan.limitsEnabled || packageName == null || packageName !in plan.limits ||
            SystemClock.elapsedRealtime() < nextUsageRead) return
        nextUsageRead = SystemClock.elapsedRealtime() + 5_000L
        val result = usageSource.read(day.first, zone, includeOngoingFromYesterday = true)
        if (result is UsageReadResult.Available) {
            dailyUsage = result.snapshot.apps.associate { it.packageName to it.durationMs }
        }
    }

    private fun canDisplay(): Boolean =
        power.isInteractive && !keyguard.isKeyguardLocked && audio.mode == AudioManager.MODE_NORMAL

    private fun readForeground(from: Long, now: Long, previous: ForegroundApp?): ForegroundApp? {
        val events = checkNotNull(usage.queryEvents(from, now)) { "Usage events unavailable" }
        val event = UsageEvents.Event()
        var foreground = previous
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val activity = event.className
            @Suppress("DEPRECATION")
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> foreground = ForegroundApp(pkg, activity)
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    if (foreground?.packageName == pkg && foreground.activity == activity) foreground = null
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN -> foreground = null
            }
        }
        return foreground
    }

    private fun updatePopup(foreground: String?, selected: Set<String>) {
        block?.let { if (!shouldCover(it.packageName, selected)) removeOverlay() }
        val now = SystemClock.elapsedRealtime()
        val accessUntil = temporaryAccess[foreground]
        if (accessUntil != null && accessUntil <= now) temporaryAccess.remove(foreground)
        if (foreground != null && (accessUntil == null || now >= accessUntil) && shouldCover(foreground, selected)) {
            val current = block
            if (current?.packageName != foreground || current.leftForeground) {
                showOverlay(foreground)
                return
            }
            if (!current.triedHome && current.popup.isShown) {
                requestHome(current, dismiss = false)
            } else if (current.confirmBy != 0L && now >= current.confirmBy) {
                current.confirmBy = 0L
                showHomeFailure(current)
            }
            return
        }

        val current = block ?: return
        if (foreground != null && foreground == current.homePackage) {
            current.leftForeground = true
            current.confirmBy = 0L
            if (current.dismissAfterHome) removeOverlay()
            else current.popup.showStatus("Returned to the home screen.")
        } else if (foreground != null || current.confirmBy == 0L || now >= current.confirmBy) {
            removeOverlay()
        }
    }

    private fun showOverlay(packageName: String) {
        removeOverlay()
        val label = com.arc.app.system.usage.AndroidUsageSource(this).displayName(packageName)
        val icon = try {
            packageManager.getApplicationIcon(packageName)
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            null
        }
        val homePackage = packageManager.resolveActivity(homeIntent(), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
        val popup = FocusBlockPopup(
            this, label, icon,
            onAccess = { minutes -> block?.let { allowAccess(it, minutes) } },
            onClose = { block?.let { if (it.leftForeground) removeOverlay() else requestHome(it, dismiss = true) } },
            onHome = { block?.let { if (it.leftForeground) removeOverlay() else requestHome(it, dismiss = true) } }
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        windows.addView(popup, params)
        val current = BlockedApp(packageName, homePackage, popup)
        block = current
        popup.post {
            if (block === current && !current.triedHome && popup.isShown) {
                requestHome(current, dismiss = false)
            }
        }
    }

    private fun homeIntent() = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_HOME)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun requestHome(current: BlockedApp, dismiss: Boolean) {
        if (!shouldCover(current.packageName, restrictions.selected) || !canDisplay()) return
        current.triedHome = true
        current.dismissAfterHome = dismiss
        if (!launchFromPopup(current, homeIntent())) {
            current.confirmBy = 0L
            showHomeFailure(current)
            return
        }
        current.confirmBy = SystemClock.elapsedRealtime() + HOME_CONFIRM_MS
        current.popup.showStatus("Returning to Home…")
    }

    private fun showHomeFailure(current: BlockedApp) {
        current.popup.showStatus("Could not return to Home. Use the system Home button or gesture.")
    }

    private fun allowAccess(current: BlockedApp, minutes: Int) {
        val now = SystemClock.elapsedRealtime()
        if (!shouldCover(current.packageName, restrictions.selected) || !canDisplay()) return
        val passEnds = now + minutes * 60_000L
        val plan = plans.state.value
        temporaryAccess[current.packageName] = if (plan.blocking || plan.limitsEnabled) passEnds else minOf(deadline, passEnds)
        if (current.leftForeground || current.confirmBy != 0L) {
            val launch = packageManager.getLaunchIntentForPackage(current.packageName)
            val requested = launch != null && launchFromPopup(current, launch)
            val message = if (requested) "Temporary access allowed. Open the app from Home if needed."
                else "Temporary access allowed. Open the app from Home."
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
        removeOverlay()
    }

    private fun launchFromPopup(current: BlockedApp, intent: Intent): Boolean {
        if (!current.popup.isShown || !Settings.canDrawOverlays(this)) return false
        return try {
            startActivity(intent)
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun removeOverlay() {
        val current = block ?: return
        block = null
        try {
            windows.removeViewImmediate(current.popup)
        } catch (_: IllegalArgumentException) {
            // Android already detached the window.
        }
    }

    private fun notification(notice: RestrictionNotice): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(FocusRestrictions.CHANNEL, "Focus restrictions", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(this, 2502, Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, FocusRestrictions.CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Focus restrictions")
            .setContentText(when {
                notice.manual -> "Manual app restrictions are on"
                notice.inWindow -> "Scheduled app restrictions are on"
                notice.timerDeadline != 0L -> "Selected apps are restricted during this session"
                notice.armed && notice.limits -> "Daily app limits on · schedule waiting"
                notice.armed -> "Waiting for the next Focus schedule"
                notice.limits -> "Daily app limits are on"
                else -> "Starting Focus restrictions"
            })
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .apply {
                if (notice.timerDeadline != 0L) {
                    val session = notice.timerDeadline
                    val end = PendingIntent.getService(this@FocusRestrictionService, 2503,
                        Intent(this@FocusRestrictionService, FocusRestrictionService::class.java)
                            .setAction(END).setData(android.net.Uri.parse("arc-focus://session/$session"))
                            .putExtra(DEADLINE, session), PendingIntent.FLAG_IMMUTABLE)
                    addAction(Notification.Action.Builder(null, "End session", end).build())
                }
                if (notice.manual || notice.armed || notice.limits) {
                    val stop = PendingIntent.getService(this@FocusRestrictionService, 2504,
                        Intent(this@FocusRestrictionService, FocusRestrictionService::class.java)
                            .setAction(STOP_PLAN), PendingIntent.FLAG_IMMUTABLE)
                    addAction(Notification.Action.Builder(null, "Stop mode", stop).build())
                }
            }
            .apply {
                if (Build.VERSION.SDK_INT >= 31) {
                    setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                }
            }
            .build()
    }

    private fun fail(message: String) {
        failure = message
        removeOverlay()
        if (isCurrent(deadline)) timer.reportRestrictions(message)
        if (plans.state.value.enabled) plans.stopAll(message)
        stopSelf(activeStartId)
    }

    override fun onDestroy() {
        scope.cancel()
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (isCurrent(deadline)) timer.reportRestrictions(failure ?: "Restrictions stopped. Pause and resume to retry.")
        if (plans.state.value.enabled) plans.stopAll("Focus Mode stopped. Open ARC to turn it on again.")
        super.onDestroy()
    }

    private data class RestrictionNotice(
        val timerDeadline: Long,
        val manual: Boolean,
        val armed: Boolean,
        val inWindow: Boolean,
        val limits: Boolean
    )

    private data class BlockedApp(
        val packageName: String,
        val homePackage: String?,
        val popup: FocusBlockPopup,
        var triedHome: Boolean = false,
        var confirmBy: Long = 0L,
        var leftForeground: Boolean = false,
        var dismissAfterHome: Boolean = false
    )

    private data class ForegroundApp(val packageName: String, val activity: String?)

    companion object {
        const val START_PLAN = "com.arc.app.focus.START_PLAN"
        private const val STOP_PLAN = "com.arc.app.focus.STOP_PLAN"
        const val DEADLINE = "focus_deadline"
        private const val END = "com.arc.app.focus.END"
        private const val NOTIFICATION_ID = 2502
        private const val HOME_CONFIRM_MS = 1_600L
        private const val POLL_MS = 350L
        private const val WAITING_POLL_MS = 1_000L
        private const val INITIAL_LOOKBACK_MS = 60 * 60_000L
        private const val EVENT_OVERLAP_MS = 3_000L
    }
}
