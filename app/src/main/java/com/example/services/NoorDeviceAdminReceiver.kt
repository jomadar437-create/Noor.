package com.example.services

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.AppUsageEntry
import com.example.data.InstalledAppInfo
import java.util.Calendar

class NoorDeviceAdminReceiver : DeviceAdminReceiver()

data class SystemPermissionsSnapshot(
    val usageStatsGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationsGranted: Boolean = true,
    val dndPolicyGranted: Boolean = false,
    val deviceAdminActive: Boolean = false,
    val deviceOwnerActive: Boolean = false,
    val vpnActive: Boolean = false
)

object SystemPermissionHelper {

    fun checkAll(context: Context): SystemPermissionsSnapshot {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val adminComponent = ComponentName(context, NoorDeviceAdminReceiver::class.java)
        val notifMgr = context.getSystemService(NotificationManager::class.java)

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            notifMgr?.areNotificationsEnabled() ?: true
        }

        val dndGranted = notifMgr?.isNotificationPolicyAccessGranted ?: false
        val adminActive = try { dpm?.isAdminActive(adminComponent) == true } catch (_: Exception) { false }
        val ownerActive = try { dpm?.isDeviceOwnerApp(context.packageName) == true } catch (_: Exception) { false }

        return SystemPermissionsSnapshot(
            usageStatsGranted = hasUsageStatsPermission(context),
            accessibilityEnabled = isAccessibilityEnabled(context) || NoorProtectionRuntime.accessibilityConnected.value,
            notificationsGranted = notificationsGranted,
            dndPolicyGranted = dndGranted,
            deviceAdminActive = adminActive,
            deviceOwnerActive = ownerActive,
            vpnActive = NoorProtectionRuntime.vpnActive.value
        )
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        return try {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val expected = ComponentName(context, NoorAccessibilityService::class.java).flattenToString()
            enabledServices.split(":").any { it.equals(expected, ignoreCase = true) }
        } catch (_: Exception) {
            false
        }
    }

    fun queryTodayUsage(context: Context): Pair<Int, List<AppUsageEntry>> {
        if (!hasUsageStatsPermission(context)) return 0 to emptyList()
        return try {
            val usm = context.getSystemService(UsageStatsManager::class.java) ?: return 0 to emptyList()
            val pm = context.packageManager
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end).orEmpty()
            val merged = mutableMapOf<String, Long>()
            for (s in stats) {
                if (s.totalTimeInForeground > 0L && s.packageName != context.packageName) {
                    merged[s.packageName] = (merged[s.packageName] ?: 0L) + s.totalTimeInForeground
                }
            }
            val entries = merged.entries
                .sortedByDescending { it.value }
                .take(15)
                .map { (pkg, ms) ->
                    val label = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (_: Exception) {
                        pkg.substringAfterLast(".")
                    }
                    AppUsageEntry(pkg, label, (ms / 60_000L).toInt())
                }
                .filter { it.minutesToday > 0 }
            val totalMin = (merged.values.sum() / 60_000L).toInt()
            totalMin to entries
        } catch (_: Exception) {
            0 to emptyList()
        }
    }

    fun queryLauncherApps(context: Context): List<InstalledAppInfo> {
        return try {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    InstalledAppInfo(pkg, label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun openUsageStatsSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun openAccessibilitySettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openDndSettings(context: Context) {
        safeStart(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }

    fun requestDeviceAdmin(context: Context) {
        val component = ComponentName(context, NoorDeviceAdminReceiver::class.java)
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "NOOR optional protection lock and tamper defense.")
        }
        safeStart(context, intent)
    }

    fun openExternalUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openDialer(context: Context, number: String) {
        val clean = number.filter { it.isDigit() || it in setOf('+', '*', '#') }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeStart(context, intent)
    }

    private fun safeStart(context: Context, intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }
    }
}
