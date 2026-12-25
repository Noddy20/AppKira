package com.nnk.appkira.presentation.features.home.screens.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nnk.appkira.core.coroutines.DispatchersProvider
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.core.system.PermissionManager
import com.nnk.appkira.data.features.home.SpecialApp
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AutoForceStopDelay
import com.nnk.appkira.domain.usecase.GetSpecialAppsTypesUseCase
import com.nnk.appkira.domain.usecase.SaveSpecialAppsTypesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val getSpecialAppsTypes: GetSpecialAppsTypesUseCase,
        private val saveSpecialAppsTypes: SaveSpecialAppsTypesUseCase,
        private val appPreferences: AppPreferences,
        private val permissionManager: PermissionManager,
        private val dispatchersProvider: DispatchersProvider,
    ) : ViewModel() {
        private var _specialApps: Map<SpecialApp, Boolean> = emptyMap()

        private val _state = MutableStateFlow(SettingsUiState())
        val state = _state.asStateFlow()

        fun loadSettings() {
            viewModelScope.launch {
                _state.value =
                    SettingsUiState(
                        inactiveStopDelay = AutoForceStopDelay.getByMillis(appPreferences.getAutoForceStopDelayInMillis()),
                        defaultStopMode = AppForceStopMode.getModeByName(appPreferences.getDefaultStopModePref()),
                        isAutoStopEnabled = permissionManager.isAutoStopServiceEnabled(),
                        isStopOnScreenOffEnabled = appPreferences.getStopOnScreenOffPref(),
                    )
            }
        }

        fun setInactiveStopDelay(delay: AutoForceStopDelay) {
            _state.update { it.copy(inactiveStopDelay = delay) }
            viewModelScope.launch { appPreferences.setAutoForceStopDelay(delay.delayInMillis) }
        }

        fun setDefaultStopMode(stopMode: AppForceStopMode) {
            _state.update { it.copy(defaultStopMode = stopMode) }
            viewModelScope.launch { appPreferences.setDefaultStopModePref(stopMode.modeName) }
        }

        fun setStopOnScreenOff(isEnabled: Boolean) {
            _state.update { it.copy(isStopOnScreenOffEnabled = isEnabled) }
            viewModelScope.launch { appPreferences.setStopOnScreenOffPref(isEnabled) }
        }

        fun launchAccessibilitySettings() = permissionManager.launchAccessibilitySettings()

        suspend fun getSpecialApps(): Map<SpecialApp, Boolean> {
            if (_specialApps.isEmpty()) {
                _specialApps =
                    withContext(dispatchersProvider.io) {
                        getSpecialAppsTypes()
                    }
            }
            return _specialApps
        }

        fun saveSpecialApps(apps: Map<SpecialApp, Boolean>) {
            viewModelScope.launch(dispatchersProvider.io) {
                _specialApps = apps
                val selectedApps = apps.filter { it.value }.keys
                saveSpecialAppsTypes(selectedApps)
            }
        }
    }

data class SettingsUiState(
    val inactiveStopDelay: AutoForceStopDelay = AutoForceStopDelay.THREE_DAYS,
    val defaultStopMode: AppForceStopMode = AppForceStopMode.WhenInActive,
    val isAutoStopEnabled: Boolean = false,
    val isStopOnScreenOffEnabled: Boolean = false,
)
