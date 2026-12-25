package com.nnk.appkira.presentation.features.home.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nnk.appkira.R
import com.nnk.appkira.core.ext.copyContentToClipboard
import com.nnk.appkira.core.ext.toast
import com.nnk.appkira.core.system.AppExternalNavigator
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AppInformationModel
import com.nnk.appkira.domain.model.AppSortOrder
import com.nnk.appkira.presentation.designsystem.dimen.AppDimen
import com.nnk.appkira.presentation.features.home.screens.home.model.HomeScreenUiState
import com.nnk.appkira.presentation.features.home.screens.home.viewmodel.HomeScreenViewModel
import com.nnk.appkira.presentation.features.home.screens.home.widgets.AppInfoItem
import com.nnk.appkira.presentation.features.stop.StopAppsActivity

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val viewModel = hiltViewModel<HomeScreenViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    // Apps may have been started, stopped or uninstalled while this screen was not visible
    LifecycleResumeEffect(viewModel) {
        viewModel.loadApps()
        onPauseOrDispose { }
    }

    when (val uiState = state) {
        is HomeScreenUiState.Loading -> {
            LoadingUi()
        }

        is HomeScreenUiState.Error -> {
            ErrorUi(uiState.error) {
                viewModel.loadApps()
            }
        }

        is HomeScreenUiState.Success -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Column {
                    SearchAndSortBar(
                        searchQuery = uiState.searchQuery,
                        sortOrder = uiState.sortOrder,
                        onSearch = viewModel::search,
                        onSortOrderChange = viewModel::setSortOrder,
                    )
                    AppList(
                        uiState = uiState,
                        isRefreshing = isRefreshing,
                        onRefresh = { viewModel.loadApps(isUserRefresh = true) },
                        onStopModeChange = viewModel::setStopMode,
                    )
                }
                if (uiState.pendingApps.isNotEmpty()) {
                    ExtendedFloatingActionButton(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(AppDimen.Dimen4X),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { context.startActivity(StopAppsActivity.getIntent(context)) },
                    ) {
                        Text(
                            text =
                                pluralStringResource(
                                    R.plurals.stop_apps_button,
                                    uiState.pendingApps.size,
                                    uiState.pendingApps.size,
                                ),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchAndSortBar(
    searchQuery: String,
    sortOrder: AppSortOrder,
    onSearch: (String) -> Unit,
    onSortOrderChange: (AppSortOrder) -> Unit,
) {
    var isSortMenuShown by remember { mutableStateOf(false) }
    // The text field needs its own state, else fast typing can lose characters
    var text by remember { mutableStateOf(searchQuery) }
    val onTextChange = { newText: String ->
        text = newText
        onSearch(newText)
    }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = AppDimen.Dimen4X, end = AppDimen.DimenX, bottom = AppDimen.Dimen2X),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            modifier = Modifier.weight(1f),
            value = text,
            onValueChange = onTextChange,
            singleLine = true,
            shape = RoundedCornerShape(AppDimen.Dimen7X),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                ),
            placeholder = { Text(text = stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (text.isNotEmpty()) {
                    IconButton(onClick = { onTextChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.clear_search),
                        )
                    }
                }
            },
        )
        Box {
            IconButton(onClick = { isSortMenuShown = true }) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_sort),
                    contentDescription = stringResource(R.string.sort_apps),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            DropdownMenu(
                expanded = isSortMenuShown,
                onDismissRequest = { isSortMenuShown = false },
            ) {
                AppSortOrder.entries.forEach { order ->
                    val titleRes =
                        when (order) {
                            AppSortOrder.NAME -> R.string.sort_by_name
                            AppSortOrder.STOP_STATUS -> R.string.sort_by_status
                            AppSortOrder.LAST_USED -> R.string.sort_by_last_used
                            AppSortOrder.APP_TYPE -> R.string.sort_by_type
                        }
                    DropdownMenuItem(
                        text = { Text(text = stringResource(titleRes)) },
                        trailingIcon = {
                            if (order == sortOrder) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.selected),
                                )
                            }
                        },
                        onClick = {
                            isSortMenuShown = false
                            onSortOrderChange(order)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingUi() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier,
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = AppDimen.DimenX,
        )
    }
}

@Composable
private fun ErrorUi(
    error: Throwable?,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column {
            Text(
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = AppDimen.Dimen4X),
                textAlign = TextAlign.Center,
                text = stringResource(R.string.error_generic_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Button(
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = AppDimen.Dimen4X),
                onClick = onRetry,
            ) {
                Text(
                    text = stringResource(R.string.try_again),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            TextButton(
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = AppDimen.Dimen4X),
                onClick = {
                    context.copyContentToClipboard(
                        label = resources.getString(R.string.error_log_copied),
                        content = error?.stackTraceToString() ?: "No error available",
                    )
                    AppExternalNavigator.launchAppKiraGitRepoIssues(context)
                },
            ) {
                Text(
                    text = stringResource(R.string.report_error),
                    style =
                        MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.Underline,
                        ),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppList(
    uiState: HomeScreenUiState.Success,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onStopModeChange: (AppInformationModel, AppForceStopMode) -> Unit,
) {
    val pendingTitle = stringResource(R.string.pending_apps, uiState.pendingApps.size)
    val runningTitle = stringResource(R.string.running_apps, uiState.runningApps.size)
    val allTitle = stringResource(R.string.all_apps, uiState.allApps.size)
    val searchTitle = stringResource(R.string.search_results, uiState.searchResults?.size ?: 0)

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(AppDimen.DimenX),
            // Keeps the last item clear of the stop button
            contentPadding = PaddingValues(bottom = AppDimen.DimenListBottomPadding),
        ) {
            if (uiState.searchResults != null) {
                appSection("search", searchTitle, uiState.searchResults, onStopModeChange)
            } else {
                // Shown even when empty: as the first item it keeps the list at the top when apps are added to it
                appSection("pending", pendingTitle, uiState.pendingApps, onStopModeChange)
                appSection("running", runningTitle, uiState.runningApps, onStopModeChange)
                appSection("all", allTitle, uiState.allApps, onStopModeChange)
            }
        }
    }
}

private fun LazyListScope.appSection(
    key: String,
    title: String,
    apps: List<AppInformationModel>,
    onStopModeChange: (AppInformationModel, AppForceStopMode) -> Unit,
) {
    item(key = key) {
        HeaderDivider()
        AppListHeader(text = title)
        HeaderDivider()
    }
    // An app can be in several sections, so the package name alone is not unique
    items(items = apps, key = { "$key:${it.packageName}" }) { item ->
        val context = LocalContext.current
        val resources = LocalResources.current
        AppInfoItem(
            appInfo = item,
            onClick = { appInfo ->
                if (appInfo.isRunning) {
                    context.startActivity(StopAppsActivity.getIntent(context, listOf(appInfo.packageName)))
                } else {
                    context.toast(resources.getString(R.string.already_stopped, appInfo.name))
                }
            },
            onLongClick = { appInfo ->
                AppExternalNavigator.launchAppSettingsScreen(context, appInfo.packageName)
            },
            onStopModeChange = onStopModeChange,
        )
    }
}

@Composable
private fun AppListHeader(text: String) {
    Box(
        modifier =
            Modifier
                .wrapContentWidth(align = Alignment.Start)
                .padding(
                    horizontal = AppDimen.Dimen4X,
                    vertical = AppDimen.Dimen2X,
                ).background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(AppDimen.Dimen4X),
                ),
    ) {
        Text(
            text = text,
            modifier =
                Modifier.padding(
                    horizontal = AppDimen.Dimen3X,
                    vertical = AppDimen.Dimen2X,
                ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun HeaderDivider() {
    HorizontalDivider(
        thickness = AppDimen.Dimen1,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
    )
}
