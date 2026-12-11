package com.arc.app.ui.focus

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import com.arc.app.system.usage.AndroidUsageSource

internal class FocusRestrictions(private val context: Context) {
    private val prefs = context.getSharedPreferences("arc_focus_restrictions", Context.MODE_PRIVATE)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val usage = AndroidUsageSource(context)

    var selected: Set<String>
        get() = prefs.getStringSet("packages", emptySet()).orEmpty().toSet()
        set(value) { prefs.edit().putStringSet("packages", value.toSet()).apply() }

    fun missingPermissions(): List<String> = buildList {
        if (!usage.hasAccess()) add("Usage access")
        if (!Settings.canDrawOverlays(context)) add("Display over other apps")
        if (!notifications.areNotificationsEnabled() ||
            notifications.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
        ) add("Restriction notifications")
    }

    fun apps(): List<RestrictionApp> {
        val packages = context.packageManager
        val protected = protectedPackages()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packages.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName !in protected && !isSystem(it) }
            .map {
                RestrictionApp(it.packageName, it.loadLabel(packages).toString(), it.loadIcon(packages))
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun canCover(packageName: String): Boolean {
        if (packageName in protectedPackages()) return false
        val info = try {
            context.packageManager.getApplicationInfo(packageName, 0)
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            return false
        }
        return !isSystem(info)
    }

    private fun isSystem(info: ApplicationInfo): Boolean =
        info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

    private fun protectedPackages(): Set<String> = buildSet {
        add(context.packageName)
        context.getSystemService(TelecomManager::class.java).defaultDialerPackage?.let { add(it) }
        android.provider.Telephony.Sms.getDefaultSmsPackage(context)?.let { add(it) }
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')?.let { add(it) }
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.queryIntentActivities(home, 0).forEach { add(it.activityInfo.packageName) }
        if (Build.VERSION.SDK_INT >= 29) {
            val emergency = Intent("android.telephony.action.EMERGENCY_ASSISTANCE")
            context.packageManager.queryIntentActivities(emergency, 0).forEach { add(it.activityInfo.packageName) }
        }
    }

    companion object {
        const val CHANNEL = "focus_restrictions_v1"
    }
}

internal data class RestrictionApp(val packageName: String, val name: String, val icon: Drawable)
