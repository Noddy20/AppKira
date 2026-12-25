package com.nnk.appkira.domain.usecase

import com.nnk.appkira.core.logger.Logger
import eu.chainfire.libsuperuser.Shell

interface StopAppsWithRootUseCase {
    /** Blocks on the root shell, do not call it from the main thread. */
    suspend operator fun invoke(packageNames: List<String>): Boolean

    companion object {
        fun getInstance(): StopAppsWithRootUseCase = StopAppsWithRootUseCaseImpl()
    }
}

private class StopAppsWithRootUseCaseImpl : StopAppsWithRootUseCase {
    override suspend fun invoke(packageNames: List<String>): Boolean =
        try {
            val shell = Shell.Pool.SU.get()
            try {
                // Not all(): one failing app should not prevent the others from being stopped
                packageNames
                    .map { packageName ->
                        shell.run("am set-inactive $packageName true")
                        shell.run("am force-stop $packageName") == 0
                    }.all { it }
            } finally {
                shell.close()
            }
        } catch (e: Shell.ShellDiedException) {
            Logger.e("Root access issue! Maybe no root access available.", e)
            false
        }
}
