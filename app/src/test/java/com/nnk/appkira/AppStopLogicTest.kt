package com.nnk.appkira

import android.graphics.drawable.Drawable
import com.nnk.appkira.data.features.home.AppInformationProvider
import com.nnk.appkira.domain.model.AppForceStopMode
import com.nnk.appkira.domain.model.AppInformationModel
import com.nnk.appkira.domain.model.AppSortOrder
import com.nnk.appkira.domain.model.AppStopInfo
import com.nnk.appkira.domain.model.AppStopStatus
import com.nnk.appkira.domain.usecase.GetAppsPendingStopUseCase
import com.nnk.appkira.presentation.features.home.screens.home.model.HomeScreenUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStopLogicTest {
    @Test
    fun `stopped apps are never pending`() {
        listOf(AppForceStopMode.Always, AppForceStopMode.WhenInActive, AppForceStopMode.Never).forEach {
            assertEquals(AppStopStatus.STOPPED, AppStopStatus.resolve(it, isRunning = false, isUsedRecently = false))
        }
    }

    @Test
    fun `running apps follow their mode`() {
        fun status(
            mode: AppForceStopMode,
            isUsedRecently: Boolean,
        ) = AppStopStatus.resolve(mode, isRunning = true, isUsedRecently = isUsedRecently)

        assertEquals(AppStopStatus.PENDING_STOP, status(AppForceStopMode.Always, isUsedRecently = true))
        assertEquals(AppStopStatus.KEEP_RUNNING, status(AppForceStopMode.Never, isUsedRecently = false))
        assertEquals(AppStopStatus.USED_RECENTLY, status(AppForceStopMode.WhenInActive, isUsedRecently = true))
        assertEquals(AppStopStatus.PENDING_STOP, status(AppForceStopMode.WhenInActive, isUsedRecently = false))
    }

    @Test
    fun `pending apps contain only what should be stopped, AppKira last`() =
        runBlocking {
            val provider =
                FakeProvider(
                    Result.success(
                        listOf(
                            stopInfo("own", AppForceStopMode.Always),
                            stopInfo("always", AppForceStopMode.Always),
                            stopInfo("never", AppForceStopMode.Never),
                            stopInfo("inactive", AppForceStopMode.WhenInActive),
                            stopInfo("stopped", AppForceStopMode.Always, isRunning = false),
                        ),
                    ),
                )
            assertEquals(
                listOf("always", "inactive", "own"),
                GetAppsPendingStopUseCase.getInstance(provider, "own")().getOrThrow(),
            )
        }

    @Test
    fun `a loading error is not reported as nothing to stop`() =
        runBlocking {
            val provider = FakeProvider(Result.failure(IllegalStateException()))
            assertTrue(GetAppsPendingStopUseCase.getInstance(provider, "own")().isFailure)
        }

    @Test
    fun `sort orders`() {
        val apps =
            listOf(
                app("b", lastTimeUsed = 1, isSystemApp = true),
                app("a", lastTimeUsed = 3),
                app("C", lastTimeUsed = 2, stopMode = AppForceStopMode.Always),
            )

        fun sorted(order: AppSortOrder) = apps.sortedWith(order.comparator).map { it.name }

        assertEquals(listOf("a", "b", "C"), sorted(AppSortOrder.NAME))
        assertEquals(listOf("C", "a", "b"), sorted(AppSortOrder.STOP_STATUS))
        assertEquals(listOf("b", "C", "a"), sorted(AppSortOrder.LAST_USED))
        assertEquals(listOf("a", "C", "b"), sorted(AppSortOrder.APP_TYPE))
    }

    @Test
    fun `search lists names starting with the query first`() {
        val apps = listOf(app("Google Maps"), app("Maps"), app("Clock"))

        fun search(query: String) = HomeScreenUiState.Success(apps, AppSortOrder.NAME, query).searchResults?.map { it.name }

        assertEquals(listOf("Maps", "Google Maps"), search("maps"))
        assertNull(search(" "))
    }

    private fun stopInfo(
        packageName: String,
        stopMode: AppForceStopMode,
        isRunning: Boolean = true,
    ) = AppStopInfo(
        packageName = packageName,
        isRunning = isRunning,
        isUsedRecently = false,
        lastTimeUsed = 0,
        isSystemApp = false,
        stopMode = stopMode,
    )

    private fun app(
        name: String,
        lastTimeUsed: Long = 0,
        isSystemApp: Boolean = false,
        stopMode: AppForceStopMode = AppForceStopMode.Never,
    ) = AppInformationModel(
        packageName = "com.example.${name.filter { it.isLetter() }}",
        name = name,
        icon = null,
        isRunning = true,
        isUsedRecently = true,
        lastTimeUsed = lastTimeUsed,
        isSystemApp = isSystemApp,
        stopMode = stopMode,
    )

    private class FakeProvider(
        private val result: Result<List<AppStopInfo>>,
    ) : AppInformationProvider {
        override suspend fun getAppsStopInfo() = result

        override suspend fun getAppLabel(packageName: String): String? = null

        override suspend fun getAppIcon(packageName: String): Drawable? = null
    }
}
