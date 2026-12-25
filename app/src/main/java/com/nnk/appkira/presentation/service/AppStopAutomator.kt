package com.nnk.appkira.presentation.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityNodeInfo
import com.nnk.appkira.core.logger.Logger
import com.nnk.appkira.core.system.AppExternalNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class AppStopResult {
    STOPPED,
    FAILED,

    /** The settings are not in front anymore, most likely because the user left. */
    INTERRUPTED,
}

/**
 * Presses "Force stop" and then "OK" on the system's app info screen.
 *
 * It only ever touches windows of the settings app, and an app only counts as stopped when the
 * system says so, not when the buttons were pressed.
 */
class AppStopAutomator(
    private val service: AccessibilityService,
) {
    private val packageManager = service.packageManager

    /** Call this right after launching the app info screen of [packageName]. */
    suspend fun stopApp(packageName: String): AppStopResult =
        withContext(Dispatchers.Default) {
            val settingsPackage =
                AppExternalNavigator
                    .getAppSettingsIntent(packageName)
                    .resolveActivity(packageManager)
                    ?.packageName ?: return@withContext AppStopResult.FAILED
            val appLabel = getAppLabel(packageName)
            val forceStopLabels = getSettingsLabels(settingsPackage, "force_stop")

            val forceStopButton =
                poll(SCREEN_TIMEOUT_MILLIS) {
                    // The label tells this screen from the one of the previous app, which may still be visible
                    settingsRoot(settingsPackage)
                        ?.takeIf { root -> appLabel.isBlank() || root.find { it.hasText(listOf(appLabel)) } != null }
                        ?.findButton(FORCE_STOP_BUTTON_IDS, forceStopLabels)
                } ?: return@withContext failure(packageName, settingsPackage, "no enabled force stop button")
            val appInfoWindowId = forceStopButton.windowId
            forceStopButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)

            val okLabels =
                getSettingsLabels(settingsPackage, "dlg_ok", "okay") + service.getString(android.R.string.ok)
            val okButton =
                poll(SCREEN_TIMEOUT_MILLIS) {
                    settingsRoot(settingsPackage)?.let { root ->
                        root.findButton(OK_BUTTON_IDS, okLabels)
                            // Some devices repeat "Force stop" instead of "OK" in the dialog
                            ?: root
                                .takeIf { it.windowId != appInfoWindowId }
                                ?.findButton(emptyList(), forceStopLabels)
                    }
                } ?: return@withContext failure(packageName, settingsPackage, "no confirmation button")
            okButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)

            poll(STOP_TIMEOUT_MILLIS) { AppStopResult.STOPPED.takeIf { isStopped(packageName) } }
                ?: failure(packageName, settingsPackage, "still running after confirming")
        }

    fun isStopped(packageName: String): Boolean =
        try {
            packageManager.getApplicationInfo(packageName, 0).flags and ApplicationInfo.FLAG_STOPPED != 0
        } catch (_: PackageManager.NameNotFoundException) {
            true // Uninstalled in the meantime
        }

    private fun failure(
        packageName: String,
        settingsPackage: String,
        reason: String,
    ): AppStopResult {
        val result =
            when {
                isStopped(packageName) -> AppStopResult.STOPPED
                settingsRoot(settingsPackage) == null -> AppStopResult.INTERRUPTED
                else -> AppStopResult.FAILED
            }
        Logger.i("$packageName: $reason, result $result")
        return result
    }

    private fun settingsRoot(settingsPackage: String): AccessibilityNodeInfo? =
        service.rootInActiveWindow?.takeIf { it.packageName == settingsPackage }

    private fun getAppLabel(packageName: String): String =
        try {
            packageManager
                .getApplicationInfo(packageName, 0)
                .loadLabel(packageManager)
                .toString()
                .trim()
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        }

    /** The button texts depend on the device language, so they are read from the settings app itself. */
    @SuppressLint("DiscouragedApi")
    private fun getSettingsLabels(
        settingsPackage: String,
        vararg names: String,
    ): List<String> =
        try {
            val resources = packageManager.getResourcesForApplication(settingsPackage)
            names
                .map { resources.getIdentifier(it, "string", settingsPackage) }
                .filter { it != 0 }
                .map { resources.getString(it) }
        } catch (e: PackageManager.NameNotFoundException) {
            Logger.e("Settings app not found", e)
            emptyList()
        }

    /** Finds an enabled button by its text or, if there is none, by its view id. */
    private fun AccessibilityNodeInfo.findButton(
        viewIds: List<String>,
        labels: List<String>,
    ): AccessibilityNodeInfo? =
        find { it.hasText(labels) && it.clickableSelfOrParent()?.isEnabled == true }?.clickableSelfOrParent()
            ?: find { it.viewIdResourceName?.substringAfter('/') in viewIds && it.isClickable && it.isEnabled }

    private fun AccessibilityNodeInfo.find(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (predicate(this)) return this
        for (i in 0 until childCount) {
            getChild(i)?.find(predicate)?.let { return it }
        }
        return null
    }

    private fun AccessibilityNodeInfo.hasText(texts: List<String>): Boolean =
        texts.any { expected ->
            text?.toString()?.trim().equals(expected, ignoreCase = true) ||
                contentDescription?.toString()?.trim().equals(expected, ignoreCase = true)
        }

    private fun AccessibilityNodeInfo.clickableSelfOrParent(): AccessibilityNodeInfo? =
        generateSequence(this) { it.parent }.take(MAX_BUTTON_DEPTH).firstOrNull { it.isClickable }

    private suspend fun <T : Any> poll(
        timeoutMillis: Long,
        block: () -> T?,
    ): T? =
        withTimeoutOrNull(timeoutMillis) {
            var result = block()
            while (result == null) {
                delay(POLL_INTERVAL_MILLIS)
                result = block()
            }
            result
        }

    companion object {
        private const val SCREEN_TIMEOUT_MILLIS = 4000L
        private const val STOP_TIMEOUT_MILLIS = 3000L
        private const val POLL_INTERVAL_MILLIS = 50L
        private const val MAX_BUTTON_DEPTH = 3

        private val FORCE_STOP_BUTTON_IDS = listOf("force_stop_button")
        private val OK_BUTTON_IDS = listOf("button1")
    }
}
