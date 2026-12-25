package com.nnk.appkira.domain.usecase

import com.nnk.appkira.core.logger.Logger
import com.nnk.appkira.data.features.home.AppInformationProvider
import com.nnk.appkira.domain.model.AppInformationModel

interface GetDeviceAppsUseCase {
    suspend operator fun invoke(): Result<List<AppInformationModel>>

    companion object Companion {
        fun getInstance(appInformationProvider: AppInformationProvider): GetDeviceAppsUseCase =
            GetDeviceAppsUseCaseImpl(
                appInformationProvider = appInformationProvider,
            )
    }
}

private class GetDeviceAppsUseCaseImpl(
    private val appInformationProvider: AppInformationProvider,
) : GetDeviceAppsUseCase {
    override suspend fun invoke(): Result<List<AppInformationModel>> =
        appInformationProvider.getAppsStopInfo().map { apps ->
            Logger.d("Fetched ${apps.size} installed apps")
            apps.map { app ->
                AppInformationModel(
                    packageName = app.packageName,
                    name = appInformationProvider.getAppLabel(app.packageName) ?: app.packageName,
                    icon = appInformationProvider.getAppIcon(app.packageName),
                    isRunning = app.isRunning,
                    isUsedRecently = app.isUsedRecently,
                    lastTimeUsed = app.lastTimeUsed,
                    isSystemApp = app.isSystemApp,
                    stopMode = app.stopMode,
                )
            }
        }
}
