package com.nnk.appkira.domain.model

/** What AppKira will do with an app, declared in the order used when sorting by status. */
enum class AppStopStatus {
    PENDING_STOP,
    USED_RECENTLY,
    KEEP_RUNNING,
    STOPPED,
    ;

    companion object {
        fun resolve(
            stopMode: AppForceStopMode,
            isRunning: Boolean,
            isUsedRecently: Boolean,
        ): AppStopStatus =
            when {
                isRunning.not() -> STOPPED
                stopMode == AppForceStopMode.Always -> PENDING_STOP
                stopMode == AppForceStopMode.Never -> KEEP_RUNNING
                isUsedRecently -> USED_RECENTLY
                else -> PENDING_STOP
            }
    }
}
