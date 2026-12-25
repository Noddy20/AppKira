package com.nnk.appkira.domain.usecase

import com.nnk.appkira.data.features.home.AppInformationProvider
import com.nnk.appkira.domain.model.AppStopStatus

interface GetAppsPendingStopUseCase {
    /** Package names of the apps to stop now. AppKira itself, if included, is always the last one. */
    suspend operator fun invoke(): Result<List<String>>

    companion object {
        fun getInstance(
            appInformationProvider: AppInformationProvider,
            ownPackageName: String,
        ): GetAppsPendingStopUseCase =
            GetAppsPendingStopUseCaseImpl(
                appInformationProvider = appInformationProvider,
                ownPackageName = ownPackageName,
            )
    }
}

private class GetAppsPendingStopUseCaseImpl(
    private val appInformationProvider: AppInformationProvider,
    private val ownPackageName: String,
) : GetAppsPendingStopUseCase {
    override suspend fun invoke(): Result<List<String>> =
        appInformationProvider.getAppsStopInfo().map { apps ->
            apps
                .filter { it.stopStatus == AppStopStatus.PENDING_STOP }
                .map { it.packageName }
                .sortedBy { it == ownPackageName }
        }
}
