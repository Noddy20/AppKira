package com.nnk.appkira.presentation.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.nnk.appkira.core.logger.Logger
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.domain.usecase.GetAppsPendingStopUseCase
import com.nnk.appkira.presentation.features.stop.StopAppsActivity
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * While enabled, [StopAppsActivity] uses it to press the buttons in the system settings.
 * It also starts stopping apps when the screen turns off, if the user wants that.
 */
@SuppressLint("AccessibilityPolicy")
@AndroidEntryPoint
class AppStopService : AccessibilityService() {
    @Inject
    lateinit var appPreferences: AppPreferences

    // Only needed when stopping on screen off is enabled
    @Inject
    lateinit var getAppsPendingStop: Lazy<GetAppsPendingStopUseCase>

    val automator by lazy(LazyThreadSafetyMode.NONE) { AppStopAutomator(this) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isReceiverRegistered = false
    private var lastScreenOffStop: Long? = null

    private val screenOffReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                if (intent.action != Intent.ACTION_SCREEN_OFF) return
                // The power button aborts a running stop
                if (StopAppsActivity.cancelCurrent()) return
                scope.launch { stopAppsOnScreenOff() }
            }
        }

    override fun onServiceConnected() {
        instance = this
        if (isReceiverRegistered.not()) {
            ContextCompat.registerReceiver(
                this,
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            isReceiverRegistered = true
        }
        scope.launch { appPreferences.setManualStopPref(false) }
    }

    // The automator reads the screen itself, only while it is stopping an app
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        scope.cancel()
        super.onDestroy()
    }

    fun lockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }
    }

    private fun disconnect() {
        if (instance === this) instance = null
        if (isReceiverRegistered) {
            unregisterReceiver(screenOffReceiver)
            isReceiverRegistered = false
        }
    }

    private suspend fun stopAppsOnScreenOff() {
        if (isStopOnScreenOffSupported.not() || appPreferences.getStopOnScreenOffPref().not()) return
        val now = SystemClock.elapsedRealtime()
        if (lastScreenOffStop?.let { now - it < SCREEN_OFF_STOP_INTERVAL_MILLIS } == true) return

        val packageNames =
            withContext(Dispatchers.IO) { getAppsPendingStop.get()() }
                .getOrDefault(emptyList())
                // Stopping AppKira would disable this service
                .filter { it != packageName }
        if (packageNames.isEmpty()) return

        // The settings can not be opened on top of a secure lock screen
        val keyguardManager = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        if (keyguardManager.isKeyguardLocked && keyguardManager.isKeyguardSecure) {
            Logger.i("Device is already locked, not stopping apps")
            return
        }

        lastScreenOffStop = now
        startActivity(StopAppsActivity.getIntent(this, packageNames, isScreenOff = true))
    }

    companion object {
        private const val SCREEN_OFF_STOP_INTERVAL_MILLIS = 60 * 1000L

        // Before Android 9 there is no way to turn the screen off again
        val isStopOnScreenOffSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

        /** The service while it is enabled and connected, else null. Only use it on the main thread. */
        @SuppressLint("StaticFieldLeak") // Cleared as soon as the service is disconnected
        var instance: AppStopService? = null
            private set
    }
}
