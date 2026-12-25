package com.nnk.appkira.presentation.features.home.screens.settings

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.nnk.appkira.BuildConfig
import com.nnk.appkira.R
import com.nnk.appkira.core.system.AppExternalNavigator
import com.nnk.appkira.data.features.home.SpecialApp
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AutoForceStopDelay
import com.nnk.appkira.presentation.designsystem.dimen.AppDimen
import com.nnk.appkira.presentation.designsystem.theme.AppKiraTheme
import com.nnk.appkira.presentation.designsystem.widgets.AutoStopInfoDialog
import com.nnk.appkira.presentation.features.home.screens.settings.viewmodel.SettingsViewModel
import com.nnk.appkira.presentation.features.home.screens.settings.widgets.AppsListSettingsDialog
import com.nnk.appkira.presentation.features.home.screens.settings.widgets.SingleChoiceDialog
import com.nnk.appkira.presentation.features.intro.IntroActivity
import com.nnk.appkira.presentation.features.stop.StopAppsActivity
import com.nnk.appkira.presentation.service.AppStopService
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = LocalLifecycleOwner.current.lifecycleScope

    val viewModel = hiltViewModel<SettingsViewModel>()

    var isAppsListDialogShown by remember { mutableStateOf(false) }
    var appsList by remember { mutableStateOf(emptyMap<SpecialApp, Boolean>()) }

    val state by viewModel.state.collectAsStateWithLifecycle()
    var isDelayDialogShown by remember { mutableStateOf(false) }
    var isDefaultModeDialogShown by remember { mutableStateOf(false) }
    var isAutoStopDialogShown by remember { mutableStateOf(false) }

    // The accessibility service is switched on and off in the system settings
    LifecycleResumeEffect(viewModel) {
        viewModel.loadSettings()
        onPauseOrDispose { }
    }

    if (isDelayDialogShown) {
        SingleChoiceDialog(
            title = stringResource(R.string.inactive_stop_interval),
            options = AutoForceStopDelay.entries,
            selected = state.inactiveStopDelay,
            optionText = { it.text() },
            onCancel = { isDelayDialogShown = false },
            onSelect = {
                viewModel.setInactiveStopDelay(it)
                isDelayDialogShown = false
            },
        )
    }

    if (isDefaultModeDialogShown) {
        SingleChoiceDialog(
            title = stringResource(R.string.default_stop_mode),
            options = listOf(AppForceStopMode.Always, AppForceStopMode.WhenInActive, AppForceStopMode.Never),
            selected = state.defaultStopMode,
            optionText = { stringResource(it.titleRes) },
            onCancel = { isDefaultModeDialogShown = false },
            onSelect = {
                viewModel.setDefaultStopMode(it)
                isDefaultModeDialogShown = false
            },
        )
    }

    if (isAutoStopDialogShown) {
        AutoStopInfoDialog(
            onCancel = { isAutoStopDialogShown = false },
            onContinue = {
                isAutoStopDialogShown = false
                viewModel.launchAccessibilitySettings()
            },
        )
    }

    LaunchedEffect(isAppsListDialogShown) {
        if (isAppsListDialogShown) {
            scope.launch {
                appsList = viewModel.getSpecialApps()
            }
        } else {
            appsList = emptyMap()
        }
    }

    if (isAppsListDialogShown && appsList.isNotEmpty()) {
        AppsListSettingsDialog(
            appsList = appsList,
            onCancel = {
                isAppsListDialogShown = false
            },
            onSave = {
                viewModel.saveSpecialApps(it)
                isAppsListDialogShown = false
            },
        )
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(AppDimen.DimenX),
    ) {
        HorizontalDivider(
            modifier = Modifier,
            thickness = AppDimen.Dimen1,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        )
        ListItem(
            icon = Icons.AutoMirrored.Default.List,
            title = stringResource(R.string.apps_list),
            subTitle = stringResource(R.string.apps_list_subtitle),
        ) {
            if (isAppsListDialogShown.not()) {
                isAppsListDialogShown = true
            }
        }
        ListItem(
            icon = Icons.Default.Star,
            title = stringResource(R.string.default_stop_mode),
            subTitle = stringResource(R.string.default_stop_mode_subtitle, stringResource(state.defaultStopMode.titleRes)),
        ) {
            isDefaultModeDialogShown = true
        }
        ListItem(
            icon = Icons.Default.DateRange,
            title = stringResource(R.string.inactive_stop_interval),
            subTitle = stringResource(R.string.inactive_stop_interval_subtitle, state.inactiveStopDelay.text()),
        ) {
            isDelayDialogShown = true
        }
        ListItem(
            icon = Icons.Default.Build,
            title = stringResource(R.string.auto_stop),
            subTitle = stringResource(R.string.auto_stop_subtitle),
            isChecked = state.isAutoStopEnabled,
        ) {
            if (state.isAutoStopEnabled) viewModel.launchAccessibilitySettings() else isAutoStopDialogShown = true
        }
        if (AppStopService.isStopOnScreenOffSupported) {
            ListItem(
                icon = Icons.Default.Lock,
                title = stringResource(R.string.stop_on_screen_off),
                subTitle = stringResource(R.string.stop_on_screen_off_subtitle),
                isEnabled = state.isAutoStopEnabled,
                isChecked = state.isStopOnScreenOffEnabled && state.isAutoStopEnabled,
            ) {
                viewModel.setStopOnScreenOff(state.isStopOnScreenOffEnabled.not())
            }
        }
        if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            ListItem(
                icon = Icons.Default.Add,
                title = stringResource(R.string.add_shortcut),
                subTitle = stringResource(R.string.add_shortcut_subtitle),
            ) {
                context.requestStopAppsShortcut()
            }
        }
        ListItem(
            icon = Icons.Default.PlayArrow,
            title = stringResource(R.string.launch_intro_screen),
        ) {
            context.startActivity(IntroActivity.getIntent(context))
            (context as ComponentActivity).finish()
        }
        ListItem(
            icon = Icons.Default.Edit,
            title = stringResource(R.string.report_issue),
            subTitle = stringResource(R.string.report_issue_subtitle),
        ) {
            AppExternalNavigator.launchAppKiraGitRepoIssues(context)
        }

        Text(
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = AppDimen.Dimen8X),
            text =
                stringResource(
                    R.string.app_version_info,
                    stringResource(R.string.app_name),
                    BuildConfig.VERSION_NAME,
                ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun ListItem(
    icon: ImageVector,
    title: String,
    subTitle: String? = null,
    isEnabled: Boolean = true,
    isChecked: Boolean? = null,
    onClick: () -> Unit = { },
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (isChecked == null) {
                        Modifier.clickable(enabled = isEnabled, onClick = onClick)
                    } else {
                        Modifier.toggleable(
                            value = isChecked,
                            enabled = isEnabled,
                            role = Role.Switch,
                            onValueChange = { onClick() },
                        )
                    },
                ).padding(
                    horizontal = AppDimen.Dimen4X,
                    vertical = AppDimen.Dimen4X,
                ).alpha(
                    if (isEnabled) 1.0f else 0.6f,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimen.Dimen4X),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.content_desc_info_list_icon, title),
            tint = MaterialTheme.colorScheme.onBackground,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subTitle != null) {
                Text(
                    modifier = Modifier.padding(top = AppDimen.DimenX),
                    text = subTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                )
            }
        }
        if (isChecked != null) {
            Switch(checked = isChecked, enabled = isEnabled, onCheckedChange = null)
        }
    }
    HorizontalDivider(
        modifier = Modifier,
        thickness = AppDimen.Dimen1,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
    )
}

@Composable
private fun AutoForceStopDelay.text(): String {
    val hours = TimeUnit.MILLISECONDS.toHours(delayInMillis).toInt()
    val days = hours / 24
    return if (days > 0) {
        pluralStringResource(R.plurals.days, days, days)
    } else {
        pluralStringResource(R.plurals.hours, hours, hours)
    }
}

private fun Context.requestStopAppsShortcut() {
    val shortcut =
        ShortcutInfoCompat
            .Builder(this, "stop_apps_pinned")
            .setShortLabel(getString(R.string.shortcut_stop_apps))
            .setLongLabel(getString(R.string.shortcut_stop_apps_long))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_stop))
            .setIntent(StopAppsActivity.getIntent(this))
            .build()
    ShortcutManagerCompat.requestPinShortcut(this, shortcut, null)
}

@Preview
@Composable
private fun PreviewDashboardScreen() {
    AppKiraTheme {
        SettingsScreen()
    }
}
