package com.nnk.appkira.domain.di

import android.content.Context
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.data.features.home.AppInformationProvider
import com.nnk.appkira.domain.usecase.GetAppsPendingStopUseCase
import com.nnk.appkira.domain.usecase.GetDeviceAppsUseCase
import com.nnk.appkira.domain.usecase.GetSpecialAppsTypesUseCase
import com.nnk.appkira.domain.usecase.IsDeviceRootedUseCase
import com.nnk.appkira.domain.usecase.SaveSpecialAppsTypesUseCase
import com.nnk.appkira.domain.usecase.StopAppsWithRootUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// SingletonComponent because AppStopService needs these too, not only the activities
@Module
@InstallIn(SingletonComponent::class)
object HomeDomainModule {
    @Provides
    fun providesGetInstalledAppsUseCase(appInformationProvider: AppInformationProvider) =
        GetDeviceAppsUseCase.getInstance(appInformationProvider)

    @Provides
    fun providesGetAppsPendingStopUseCase(
        @ApplicationContext context: Context,
        appInformationProvider: AppInformationProvider,
    ) = GetAppsPendingStopUseCase.getInstance(
        appInformationProvider = appInformationProvider,
        ownPackageName = context.packageName,
    )

    @Provides
    @Singleton
    fun providesIsDeviceRootedUseCase() = IsDeviceRootedUseCase.getInstance()

    @Provides
    fun providesStopAppsWithRootUseCase() = StopAppsWithRootUseCase.getInstance()

    @Provides
    fun providesGetSpecialAppsTypesUseCase(appPreferences: AppPreferences) =
        GetSpecialAppsTypesUseCase.getInstance(
            appPreferences = appPreferences,
        )

    @Provides
    fun providesSaveSpecialAppsTypesUseCase(appPreferences: AppPreferences) =
        SaveSpecialAppsTypesUseCase.getInstance(
            appPreferences = appPreferences,
        )
}
