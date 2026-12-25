package com.nnk.appkira

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.nnk.appkira.core.storage.AppPreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppPreferencesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `apps are stopped when inactive by default`() =
        runBlocking {
            val preferences =
                AppPreferences.getInstance(
                    PreferenceDataStoreFactory.create { folder.root.resolve("default.preferences_pb") },
                )

            assertEquals("WhenInActive", preferences.getDefaultStopModePref())
        }

    @Test
    fun `stop modes are returned by package name, without other preferences`() =
        runBlocking {
            val preferences =
                AppPreferences.getInstance(
                    PreferenceDataStoreFactory.create { folder.root.resolve("test.preferences_pb") },
                )
            preferences.setAppForceStopModePref("com.a", "Always")
            preferences.setAppForceStopModePref("com.b", "Never")
            preferences.setAppForceStopModePref("com.a", "WhenInActive")
            preferences.setDefaultStopModePref("Always")

            assertEquals(mapOf("com.a" to "WhenInActive", "com.b" to "Never"), preferences.getAppForceStopModePrefs())
        }
}
