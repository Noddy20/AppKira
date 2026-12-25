package com.nnk.appkira.data.features.di

import android.app.usage.UsageStatsManager
import android.content.Context
import com.nnk.appkira.core.storage.AppPreferences
import com.nnk.appkira.core.system.PermissionManager
import com.nnk.appkira.data.features.home.AppInformationProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HomeDataModule {
    @Provides
    @Singleton
    fun providesAppInformationProvider(
        @ApplicationContext context: Context,
        appPreferences: AppPreferences,
        permissionManager: PermissionManager,
    ): AppInformationProvider =
        AppInformationProvider.getInstance(
            appPreferences = appPreferences,
            permissionManager = permissionManager,
            usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager,
            packageManager = context.packageManager,
        )
}
