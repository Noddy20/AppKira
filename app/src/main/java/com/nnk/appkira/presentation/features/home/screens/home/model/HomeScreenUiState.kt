package com.nnk.appkira.presentation.features.home.screens.home.model

import com.nnk.appkira.domain.model.AppInformationModel
import com.nnk.appkira.domain.model.AppSortOrder
import com.nnk.appkira.domain.model.AppStopStatus

sealed interface HomeScreenUiState {
    object Loading : HomeScreenUiState

    data class Success(
        val allApps: List<AppInformationModel>,
        val sortOrder: AppSortOrder,
        val searchQuery: String,
    ) : HomeScreenUiState {
        val pendingApps = allApps.filter { it.stopStatus == AppStopStatus.PENDING_STOP }
        val runningApps = allApps.filter { it.isRunning }

        /** Apps matching the search, those starting with the query first. Null when not searching. */
        val searchResults: List<AppInformationModel>? =
            searchQuery.trim().takeIf { it.isNotEmpty() }?.let { query ->
                allApps
                    .filter { it.name.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
                    .sortedByDescending { it.name.startsWith(query, ignoreCase = true) }
            }
    }

    data class Error(
        val error: Throwable?,
    ) : HomeScreenUiState
}
