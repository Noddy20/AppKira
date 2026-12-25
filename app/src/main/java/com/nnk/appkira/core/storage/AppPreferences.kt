package com.nnk.appkira.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AutoForceStopDelay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface AppPreferences {
    suspend fun getShowSpecialAppsPref(): Set<String>

    suspend fun setShowSpecialAppsPref(specialApps: Set<String>)

    /** Modes chosen by the user, by package name. Apps without a choice are not included. */
    suspend fun getAppForceStopModePrefs(): Map<String, String>

    suspend fun setAppForceStopModePref(
        appPackageName: String,
        mode: String,
    )

    suspend fun getAutoForceStopDelayInMillis(): Long

    suspend fun setAutoForceStopDelay(delayInMillis: Long)

    /** Mode of the user installed apps for which no mode was chosen. */
    suspend fun getDefaultStopModePref(): String

    suspend fun setDefaultStopModePref(mode: String)

    suspend fun getStopOnScreenOffPref(): Boolean

    suspend fun setStopOnScreenOffPref(isEnabled: Boolean)

    suspend fun getManualStopPref(): Boolean

    suspend fun setManualStopPref(isManual: Boolean)

    suspend fun getAppSortOrderPref(): String?

    suspend fun setAppSortOrderPref(sortOrder: String)

    suspend fun getAppIntroShownStatus(): Boolean

    suspend fun setAppIntroShownStatus()

    companion object {
        fun getInstance(preferences: DataStore<Preferences>): AppPreferences = AppPreferencesImpl(preferences)
    }
}

private class AppPreferencesImpl(
    private val preferences: DataStore<Preferences>,
) : AppPreferences {
    override suspend fun getShowSpecialAppsPref(): Set<String> =
        preferences.data
            .map { prefs ->
                prefs[KEY_SHOW_SPECIAL_APPS_PREF] ?: emptySet()
            }.first()

    override suspend fun setShowSpecialAppsPref(specialApps: Set<String>) {
        preferences.edit { prefs ->
            prefs[KEY_SHOW_SPECIAL_APPS_PREF] = specialApps
        }
    }

    override suspend fun getAppForceStopModePrefs(): Map<String, String> =
        preferences.data
            .first()
            .asMap()
            .entries
            .filter { it.key.name.endsWith(APP_FORCE_STOP_MODE_SUFFIX) }
            .associate { it.key.name.removeSuffix(APP_FORCE_STOP_MODE_SUFFIX) to it.value.toString() }

    override suspend fun setAppForceStopModePref(
        appPackageName: String,
        mode: String,
    ) {
        preferences.edit { prefs ->
            prefs[keyAppForceStopModePref(appPackageName)] = mode
        }
    }

    override suspend fun getAutoForceStopDelayInMillis(): Long =
        preferences.data
            .map { prefs ->
                prefs[KEY_AUTO_FORCE_STOP_DELAY_PREF] ?: AutoForceStopDelay.THREE_DAYS.delayInMillis
            }.first()

    override suspend fun setAutoForceStopDelay(delayInMillis: Long) {
        preferences.edit { prefs ->
            prefs[KEY_AUTO_FORCE_STOP_DELAY_PREF] = delayInMillis
        }
    }

    override suspend fun getDefaultStopModePref(): String =
        preferences.data
            .map { prefs ->
                prefs[KEY_DEFAULT_STOP_MODE_PREF] ?: AppForceStopMode.WhenInActive.modeName
            }.first()

    override suspend fun setDefaultStopModePref(mode: String) {
        preferences.edit { prefs ->
            prefs[KEY_DEFAULT_STOP_MODE_PREF] = mode
        }
    }

    override suspend fun getStopOnScreenOffPref(): Boolean =
        preferences.data
            .map { prefs ->
                prefs[KEY_STOP_ON_SCREEN_OFF_PREF] ?: false
            }.first()

    override suspend fun setStopOnScreenOffPref(isEnabled: Boolean) {
        preferences.edit { prefs ->
            prefs[KEY_STOP_ON_SCREEN_OFF_PREF] = isEnabled
        }
    }

    override suspend fun getManualStopPref(): Boolean =
        preferences.data
            .map { prefs ->
                prefs[KEY_MANUAL_STOP_PREF] ?: false
            }.first()

    override suspend fun setManualStopPref(isManual: Boolean) {
        preferences.edit { prefs ->
            prefs[KEY_MANUAL_STOP_PREF] = isManual
        }
    }

    override suspend fun getAppSortOrderPref(): String? =
        preferences.data
            .map { prefs ->
                prefs[KEY_APP_SORT_ORDER_PREF]
            }.first()

    override suspend fun setAppSortOrderPref(sortOrder: String) {
        preferences.edit { prefs ->
            prefs[KEY_APP_SORT_ORDER_PREF] = sortOrder
        }
    }

    override suspend fun getAppIntroShownStatus(): Boolean =
        preferences.data
            .map { prefs ->
                prefs[KEY_APP_INTRO_SHOWN_PREF] ?: false
            }.first()

    override suspend fun setAppIntroShownStatus() {
        preferences.edit { prefs ->
            prefs[KEY_APP_INTRO_SHOWN_PREF] = true
        }
    }

    companion object {
        private val KEY_SHOW_SPECIAL_APPS_PREF = stringSetPreferencesKey("show_special_apps_pref")
        private val KEY_AUTO_FORCE_STOP_DELAY_PREF = longPreferencesKey("auto_force_stop_delay_pref")
        private val KEY_APP_INTRO_SHOWN_PREF = booleanPreferencesKey("app_intro_shown_pref")
        private val KEY_DEFAULT_STOP_MODE_PREF = stringPreferencesKey("default_stop_mode_pref")
        private val KEY_STOP_ON_SCREEN_OFF_PREF = booleanPreferencesKey("stop_on_screen_off_pref")
        private val KEY_MANUAL_STOP_PREF = booleanPreferencesKey("manual_stop_pref")
        private val KEY_APP_SORT_ORDER_PREF = stringPreferencesKey("app_sort_order_pref")

        private const val APP_FORCE_STOP_MODE_SUFFIX = "-app_force_stop_mode_pref"

        private fun keyAppForceStopModePref(packageName: String) = stringPreferencesKey("$packageName$APP_FORCE_STOP_MODE_SUFFIX")
    }
}
