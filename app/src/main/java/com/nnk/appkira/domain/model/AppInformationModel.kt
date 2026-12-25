package com.nnk.appkira.domain.model

import android.graphics.drawable.Drawable

data class AppInformationModel(
    val packageName: String,
    val name: String,
    val icon: Drawable?,
    val isRunning: Boolean,
    val isUsedRecently: Boolean,
    val lastTimeUsed: Long,
    val isSystemApp: Boolean,
    val stopMode: AppForceStopMode,
) {
    val stopStatus: AppStopStatus
        get() = AppStopStatus.resolve(stopMode, isRunning, isUsedRecently)
}

/** The part of [AppInformationModel] that is cheap to load, enough to decide which apps to stop. */
data class AppStopInfo(
    val packageName: String,
    val isRunning: Boolean,
    val isUsedRecently: Boolean,
    val lastTimeUsed: Long,
    val isSystemApp: Boolean,
    val stopMode: AppForceStopMode,
) {
    val stopStatus: AppStopStatus
        get() = AppStopStatus.resolve(stopMode, isRunning, isUsedRecently)
}
