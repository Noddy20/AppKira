package com.nnk.appkira.presentation.features.intro.screens.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nnk.appkira.R
import com.nnk.appkira.core.ext.toast
import com.nnk.appkira.core.system.PermissionManager
import com.nnk.appkira.presentation.designsystem.dimen.AppDimen
import com.nnk.appkira.presentation.designsystem.dimen.FontSize
import com.nnk.appkira.presentation.designsystem.theme.AppKiraTheme
import com.nnk.appkira.presentation.designsystem.widgets.AutoStopInfoDialog

@Composable
fun PermissionScreen(permissionManager: PermissionManager) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    var isUsagePermissionGranted by remember { mutableStateOf(permissionManager.isUsageStatePermissionGranted()) }

    var isAutoStopEnabled by remember { mutableStateOf(permissionManager.isAutoStopServiceEnabled()) }
    var isAutoStopDialogShown by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) {
            isUsagePermissionGranted = permissionManager.isUsageStatePermissionGranted()
            isAutoStopEnabled = permissionManager.isAutoStopServiceEnabled()
        }
    }

    if (isAutoStopDialogShown) {
        AutoStopInfoDialog(
            onCancel = { isAutoStopDialogShown = false },
            onContinue = {
                isAutoStopDialogShown = false
                permissionManager.launchAccessibilitySettings()
            },
        )
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize(),
    ) {
        Text(
            modifier = Modifier.padding(horizontal = AppDimen.Dimen4X),
            text = stringResource(R.string.permission),
            style =
                MaterialTheme.typography.titleLarge.copy(
                    fontSize = FontSize.TitleModesScreen,
                ),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            modifier = Modifier.padding(horizontal = AppDimen.Dimen4X),
            text = stringResource(R.string.permission_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        HorizontalDivider(
            modifier = Modifier.padding(top = AppDimen.Dimen10X),
            thickness = AppDimen.Dimen1,
            color = MaterialTheme.colorScheme.onSurface,
        )

        PermissionButton(
            text = stringResource(R.string.permission_usage_access),
            isChecked = isUsagePermissionGranted,
        ) {
            if (isUsagePermissionGranted) {
                context.toast(resources.getString(R.string.permission_already_granted))
            } else {
                permissionManager.launchUsageAccessSettings()
            }
        }
        PermissionButton(
            text = stringResource(R.string.permission_auto_stop),
            isChecked = isAutoStopEnabled,
        ) {
            if (isAutoStopEnabled) {
                context.toast(resources.getString(R.string.permission_already_granted))
            } else {
                isAutoStopDialogShown = true
            }
        }
    }
}

@Composable
private fun PermissionButton(
    text: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppDimen.Dimen4X,
                    vertical = AppDimen.Dimen4X,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Switch(
            modifier = Modifier,
            checked = isChecked,
            onCheckedChange = onCheckedChange,
        )
    }
    HorizontalDivider(
        thickness = AppDimen.Dimen1,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Preview
@Composable
fun PreviewPermissionScreen() {
    AppKiraTheme {
        PermissionScreen(
            permissionManager = PermissionManager.getInstance(LocalContext.current),
        )
    }
}
