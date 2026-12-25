package com.nnk.appkira.presentation.features.home.screens.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nnk.appkira.core.coroutines.DispatchersProvider
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AppInformationModel
import com.nnk.appkira.domain.model.AppSortOrder
import com.nnk.appkira.domain.usecase.GetDeviceAppsUseCase
import com.nnk.appkira.presentation.features.home.screens.home.model.HomeScreenUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class HomeScreenViewModel
    @Inject
    constructor(
        private val getDeviceAppsUseCase: GetDeviceAppsUseCase,
        private val appPreferences: AppPreferences,
        private val dispatchersProvider: DispatchersProvider,
    ) : ViewModel() {
        private val _state = MutableStateFlow<HomeScreenUiState>(HomeScreenUiState.Loading)
        val state = _state.asStateFlow()

        private val _isRefreshing = MutableStateFlow(false)
        val isRefreshing = _isRefreshing.asStateFlow()

        private var loadJob: Job? = null

        /** Loads the apps. A list that is already shown stays visible until the new one is ready. */
        fun loadApps(isUserRefresh: Boolean = false) {
            loadJob?.cancel()
            _isRefreshing.value = isUserRefresh
            if (_state.value is HomeScreenUiState.Error) _state.value = HomeScreenUiState.Loading
            loadJob =
                viewModelScope.launch {
                    val sortOrder = AppSortOrder.getByName(appPreferences.getAppSortOrderPref())
                    val newState =
                        withContext(dispatchersProvider.io) {
                            getDeviceAppsUseCase().map { it.sortedWith(sortOrder.comparator) }
                        }.fold(
                            onSuccess = { HomeScreenUiState.Success(it, sortOrder, currentSearchQuery()) },
                            onFailure = { HomeScreenUiState.Error(error = it) },
                        )
                    _state.value = newState
                    _isRefreshing.value = false
                }
        }

        fun search(query: String) = updateSuccess { it.copy(searchQuery = query) }

        fun setSortOrder(sortOrder: AppSortOrder) {
            updateSuccess { it.copy(allApps = it.allApps.sortedWith(sortOrder.comparator), sortOrder = sortOrder) }
            viewModelScope.launch { appPreferences.setAppSortOrderPref(sortOrder.name) }
        }

        fun setStopMode(
            app: AppInformationModel,
            stopMode: AppForceStopMode,
        ) {
            // A load that is still running may have read the old mode, it is started again below
            val isLoading = loadJob?.isActive == true
            updateSuccess { state ->
                state.copy(
                    allApps =
                        state.allApps.map {
                            if (it.packageName == app.packageName) it.copy(stopMode = stopMode) else it
                        },
                )
            }
            viewModelScope.launch {
                appPreferences.setAppForceStopModePref(app.packageName, stopMode.modeName)
                if (isLoading) loadApps(isUserRefresh = _isRefreshing.value)
            }
        }

        private fun currentSearchQuery() = (_state.value as? HomeScreenUiState.Success)?.searchQuery.orEmpty()

        private fun updateSuccess(transform: (HomeScreenUiState.Success) -> HomeScreenUiState.Success) {
            _state.update { if (it is HomeScreenUiState.Success) transform(it) else it }
        }
    }
