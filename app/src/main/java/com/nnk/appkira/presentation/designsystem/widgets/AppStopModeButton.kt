package com.nnk.appkira.presentation.designsystem.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.presentation.designsystem.color.AppColors
import com.nnk.appkira.presentation.designsystem.dimen.AppDimen

@Composable
fun AppStopModeButton(
    mode: AppForceStopMode,
    isSelected: Boolean,
    size: Dp = AppDimen.DimenAppStopModeIconSize,
    onClick: (mode: AppForceStopMode) -> Unit,
) {
    val color =
        if (isSelected.not()) {
            MaterialTheme.colorScheme.onBackground
        } else {
            mode.iconTint
        }

    Column {
        Image(
            imageVector = ImageVector.vectorResource(mode.icon),
            contentDescription = stringResource(mode.titleRes),
            modifier =
                Modifier
                    .size(size)
                    .padding(AppDimen.Dimen6)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onClick(mode) },
                    ),
            colorFilter = ColorFilter.tint(color),
        )
    }
}

@Preview
@Composable
private fun PreviewAppStopModeButton() {
    AppStopModeButton(
        AppForceStopMode.WhenInActive,
        isSelected = true,
        onClick = {},
    )
}
