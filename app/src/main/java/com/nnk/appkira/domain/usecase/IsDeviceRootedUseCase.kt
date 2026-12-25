package com.nnk.appkira.domain.usecase

import eu.chainfire.libsuperuser.Shell

interface IsDeviceRootedUseCase {
    /** Blocks on the first call (it may show the root permission prompt), do not call it from the main thread. */
    suspend operator fun invoke(): Boolean

    companion object {
        fun getInstance(): IsDeviceRootedUseCase = IsDeviceRootedUseCaseImpl()
    }
}

private class IsDeviceRootedUseCaseImpl : IsDeviceRootedUseCase {
    // Checked once per process, starting a su shell is slow
    private val isRooted by lazy { Shell.SU.available() }

    override suspend fun invoke(): Boolean = isRooted
}
