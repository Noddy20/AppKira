package com.nnk.appkira.core.system

import android.app.AppOpsManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.nnk.appkira.core.logger.Logger
import com.nnk.appkira.presentation.service.AppStopService

interface PermissionManager {
    fun isUsageStatePermissionGranted(): Boolean

    fun launchUsageAccessSettings()

    fun isAutoStopServiceEnabled(): Boolean

    fun launchAccessibilitySettings()

    companion object {
        fun getInstance(context: Context): PermissionManager = PermissionManagerImpl(context)
    }
}

private class PermissionManagerImpl(
    private val context: Context,
) : PermissionManager {
    override fun isUsageStatePermissionGranted(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode =
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName,
            )

        return if (mode == AppOpsManager.MODE_DEFAULT) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.PACKAGE_USAGE_STATS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    override fun launchUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        try {
            context.startActivity(Intent(intent).setData(Uri.fromParts("package", context.packageName, null)))
        } catch (e: ActivityNotFoundException) {
            Logger.e("No usage access screen for a single app, launching the list", e)
            context.startActivity(intent)
        }
    }

    override fun isAutoStopServiceEnabled(): Boolean {
        val enabledServices =
            Settings.Secure
                .getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty()
        val service = ComponentName(context, AppStopService::class.java)
        return enabledServices.split(':').any { ComponentName.unflattenFromString(it) == service }
    }

    override fun launchAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }
}
