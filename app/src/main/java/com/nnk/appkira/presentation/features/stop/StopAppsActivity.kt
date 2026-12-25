package com.nnk.appkira.presentation.features.stop

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.nnk.appkira.R
import com.nnk.appkira.core.coroutines.DispatchersProvider
import com.nnk.appkira.core.ext.toast
import com.nnk.appkira.core.logger.Logger
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.core.system.AppExternalNavigator
import com.nnk.appkira.core.system.PermissionManager
import com.nnk.appkira.domain.usecase.GetAppsPendingStopUseCase
import com.nnk.appkira.domain.usecase.IsDeviceRootedUseCase
import com.nnk.appkira.domain.usecase.StopAppsWithRootUseCase
import com.nnk.appkira.presentation.designsystem.theme.AppKiraTheme
import com.nnk.appkira.presentation.service.AppStopResult
import com.nnk.appkira.presentation.service.AppStopService
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Stops apps, using the best way available: root, then [AppStopService], then the user, who presses
 * the buttons on the app info screens this activity opens one after the other.
 *
 * It is transparent and lives in a task of its own, below the app info screens.
 */
@AndroidEntryPoint
class StopAppsActivity : ComponentActivity() {
    @Inject
    lateinit var appPreferences: AppPreferences

    @Inject
    lateinit var dispatchersProvider: DispatchersProvider

    @Inject
    lateinit var isDeviceRooted: IsDeviceRootedUseCase

    @Inject
    lateinit var getAppsPendingStop: Lazy<GetAppsPendingStopUseCase>

    @Inject
    lateinit var stopAppsWithRoot: Lazy<StopAppsWithRootUseCase>

    @Inject
    lateinit var permissionManager: Lazy<PermissionManager>

    private var stopJob: Job? = null
    private var isDialogShown by mutableStateOf(false)

    /** Completed when the user comes back from an app info screen. */
    private var userReturned: CompletableDeferred<Unit>? = null

    private val isScreenOff get() = intent.getBooleanExtra(EXTRA_IS_SCREEN_OFF, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            // The process was killed while stopping, do not start again unexpectedly
            close()
            return
        }
        current = this
        setContent {
            AppKiraTheme {
                if (isDialogShown) {
                    ChooseStopWayDialog(
                        onAutomatic = {
                            permissionManager.get().launchAccessibilitySettings()
                            close()
                        },
                        onManual = {
                            isDialogShown = false
                            start(isManualConfirmed = true)
                        },
                        onDismiss = ::close,
                    )
                }
            }
        }
        if (isScreenOff) wakeUp()
        start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isDialogShown = false
        start()
    }

    override fun onRestart() {
        super.onRestart()
        val returned = userReturned
        if (returned != null) {
            returned.complete(Unit)
        } else if (stopJob?.isActive == true) {
            // Nobody but the user closes the app info screens during an automatic stop
            close()
        }
    }

    override fun onDestroy() {
        if (current === this) current = null
        super.onDestroy()
    }

    private fun start(isManualConfirmed: Boolean = false) {
        stopJob?.cancel()
        stopJob =
            lifecycleScope.launch {
                if (isManualConfirmed) appPreferences.setManualStopPref(true)
                stopApps()
            }
    }

    private suspend fun stopApps() {
        val packageNames =
            intent.getStringArrayListExtra(EXTRA_PACKAGE_NAMES)
                ?: withContext(dispatchersProvider.io) { getAppsPendingStop.get()() }.getOrElse {
                    toast(getString(R.string.error_generic_message))
                    close()
                    return
                }
        if (packageNames.isEmpty()) {
            toast(getString(R.string.nothing_to_stop))
            close()
            return
        }

        val isStoppedWithRoot =
            withContext(dispatchersProvider.io) {
                isDeviceRooted() && stopAppsWithRoot.get()(packageNames)
            }
        val service = AppStopService.instance
        when {
            isStoppedWithRoot -> {
                showResult(packageNames.size, packageNames.size)
            }

            service != null -> {
                if (stopAutomatically(service, packageNames).not()) {
                    close()
                    return
                }
            }

            appPreferences.getManualStopPref() -> {
                stopManually(packageNames)
            }

            else -> {
                isDialogShown = true
                return
            }
        }
        close()
        // Only after closing: this activity turns the screen on
        if (isScreenOff) AppStopService.instance?.lockScreen()
    }

    /** @return false if the user left before all apps were handled */
    private suspend fun stopAutomatically(
        service: AppStopService,
        packageNames: List<String>,
    ): Boolean {
        if (packageNames.size > 1 && isScreenOff.not()) toast(getString(R.string.stop_cancel_hint))
        var stoppedCount = 0
        for (name in packageNames) {
            val result =
                when {
                    service.automator.isStopped(name) -> AppStopResult.STOPPED
                    launchAppInfo(name) -> service.automator.stopApp(name)
                    else -> AppStopResult.FAILED
                }
            if (result == AppStopResult.STOPPED) stoppedCount++
            if (result == AppStopResult.INTERRUPTED) return false
        }
        showResult(stoppedCount, packageNames.size)
        return true
    }

    private suspend fun stopManually(packageNames: List<String>) {
        for (name in packageNames) {
            val returned = CompletableDeferred<Unit>()
            userReturned = returned
            if (launchAppInfo(name)) returned.await()
        }
        userReturned = null
    }

    private fun launchAppInfo(packageName: String): Boolean =
        try {
            startActivity(
                AppExternalNavigator
                    .getAppSettingsIntent(packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
            true
        } catch (e: Exception) {
            Logger.e("Error launching app info of $packageName", e)
            false
        }

    private fun showResult(
        stoppedCount: Int,
        totalCount: Int,
    ) {
        if (isScreenOff.not()) {
            toast(resources.getQuantityString(R.plurals.stopped_apps, totalCount, stoppedCount, totalCount))
        }
    }

    /** Also closes the app info screens, they are in the task of this activity. */
    private fun close() = finishAndRemoveTask()

    private fun wakeUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setTurnScreenOn(true)
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            )
        }
        // Only a lock screen without PIN or the like gets here, see AppStopService
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).requestDismissKeyguard(this, null)
        }
    }

    companion object {
        private const val EXTRA_PACKAGE_NAMES = "package_names"
        private const val EXTRA_IS_SCREEN_OFF = "is_screen_off"

        @SuppressLint("StaticFieldLeak") // Cleared in onDestroy
        private var current: StopAppsActivity? = null

        /** @param packageNames the apps to stop, or null for all apps that are pending stop */
        fun getIntent(
            context: Context,
            packageNames: List<String>? = null,
            isScreenOff: Boolean = false,
        ): Intent =
            Intent(context, StopAppsActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .putExtra(EXTRA_IS_SCREEN_OFF, isScreenOff)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .apply {
                    if (packageNames != null) putStringArrayListExtra(EXTRA_PACKAGE_NAMES, ArrayList(packageNames))
                }

        /** @return whether there was anything to cancel */
        fun cancelCurrent(): Boolean {
            val activity = current?.takeIf { it.stopJob?.isActive == true } ?: return false
            activity.stopJob?.cancel()
            activity.close()
            return true
        }
    }
}

@Composable
private fun ChooseStopWayDialog(
    onAutomatic: () -> Unit,
    onManual: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.auto_stop_dialog_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.auto_stop_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onAutomatic) {
                Text(
                    text = stringResource(R.string.auto_stop_dialog_enable),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onManual) {
                Text(
                    text = stringResource(R.string.auto_stop_dialog_manual),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        },
    )
}
