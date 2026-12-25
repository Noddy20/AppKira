package com.nnk.appkira.data.features.home

import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import com.nnk.appkira.BuildConfig
import com.nnk.appkira.core.logger.Logger
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.core.system.PermissionManager
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AppStopInfo
import java.util.concurrent.TimeUnit

interface AppInformationProvider {
    suspend fun getAppsStopInfo(): Result<List<AppStopInfo>>

    suspend fun getAppLabel(packageName: String): String?

    suspend fun getAppIcon(packageName: String): Drawable?

    companion object {
        fun getInstance(
            appPreferences: AppPreferences,
            permissionManager: PermissionManager,
            usageStatsManager: UsageStatsManager,
            packageManager: PackageManager,
        ): AppInformationProvider =
            AppInformationProviderImpl(
                appPreferences = appPreferences,
                permissionManager = permissionManager,
                usageStatsManager = usageStatsManager,
                packageManager = packageManager,
            )
    }
}

private class AppInformationProviderImpl(
    private val appPreferences: AppPreferences,
    private val permissionManager: PermissionManager,
    private val usageStatsManager: UsageStatsManager,
    private val packageManager: PackageManager,
) : AppInformationProvider {
    override suspend fun getAppsStopInfo(): Result<List<AppStopInfo>> =
        try {
            val stopModes = appPreferences.getAppForceStopModePrefs()
            val defaultStopMode = appPreferences.getDefaultStopModePref()
            val inactiveDelay = appPreferences.getAutoForceStopDelayInMillis()
            val now = System.currentTimeMillis()
            val lastTimesUsed = getLastTimesUsed(now)

            val apps =
                getInstalledApps().mapNotNull { info ->
                    val appInfo = info.applicationInfo ?: return@mapNotNull null
                    val packageName = info.packageName
                    val isSystemApp = appInfo.isSystemApp()
                    val lastTimeUsed = lastTimesUsed?.get(packageName) ?: 0L
                    // System apps are never stopped unless the user chose so for that very app
                    val fallbackMode = if (isSystemApp) AppForceStopMode.Never.modeName else defaultStopMode
                    AppStopInfo(
                        packageName = packageName,
                        isRunning = appInfo.flags.isFlagSet(ApplicationInfo.FLAG_STOPPED).not(),
                        isUsedRecently =
                            packageName == BuildConfig.APPLICATION_ID ||
                                // Without usage data nothing can be called inactive, so nothing gets stopped by mistake
                                lastTimesUsed == null ||
                                now - maxOf(lastTimeUsed, info.firstInstallTime) <= inactiveDelay,
                        lastTimeUsed = lastTimeUsed,
                        isSystemApp = isSystemApp,
                        stopMode = AppForceStopMode.getModeByName(stopModes[packageName] ?: fallbackMode),
                    )
                }
            Result.success(apps)
        } catch (e: Exception) {
            Logger.e("Error getting apps", e)
            Result.failure(e)
        }

    override suspend fun getAppLabel(packageName: String): String? =
        try {
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            Logger.e("Error getting app label for $packageName", e)
            null
        }

    override suspend fun getAppIcon(packageName: String): Drawable? =
        try {
            packageManager.getApplicationIcon(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            Logger.e("Error getting app icon for $packageName", e)
            null
        }

    private suspend fun getInstalledApps(): List<PackageInfo> {
        val specialAppsToShow = appPreferences.getShowSpecialAppsPref()
        val launcherPackageName = getLauncherAppPackageName()

        val showLauncherApp = specialAppsToShow.contains(SpecialApp.LAUNCHER.name)
        val showAppKira = specialAppsToShow.contains(SpecialApp.APPKIRA.name)
        val showSystemApps = specialAppsToShow.contains(SpecialApp.SYSTEM_APPS.name)

        fun shouldShowSpecialApps(info: PackageInfo): Boolean {
            // The launcher is usually a system app, its own option decides whether it is shown
            if (info.packageName == launcherPackageName) return showLauncherApp
            if (info.packageName == BuildConfig.APPLICATION_ID) return showAppKira
            if (!showSystemApps && (info.applicationInfo?.isSystemApp() ?: false)) return false
            return true
        }

        return packageManager.getInstalledPackages(0).filter(::shouldShowSpecialApps)
    }

    /** Last time each app was used, or null if this is unknown. */
    private fun getLastTimesUsed(now: Long): Map<String, Long>? {
        if (permissionManager.isUsageStatePermissionGranted().not()) return null
        return try {
            usageStatsManager
                .queryAndAggregateUsageStats(now - USAGE_STATS_RANGE_MILLIS, now)
                .orEmpty()
                .mapValues { it.value.lastTimeUsed }
                .ifEmpty { null }
        } catch (e: Exception) {
            Logger.e("Error getting usage stats", e)
            null
        }
    }

    private fun getLauncherAppPackageName(): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

        return packageManager
            .resolveActivity(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY,
            )?.activityInfo
            ?.packageName
    }

    private fun ApplicationInfo.isSystemApp(): Boolean = flags.isFlagSet(ApplicationInfo.FLAG_SYSTEM)

    private fun Int.isFlagSet(value: Int): Boolean = (this and value) == value

    companion object {
        private val USAGE_STATS_RANGE_MILLIS = TimeUnit.DAYS.toMillis(365)
    }
}

enum class SpecialApp {
    LAUNCHER,
    APPKIRA,
    SYSTEM_APPS,
}
