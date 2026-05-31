package com.zapret.android.root

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RootShell @Inject constructor() {

    data class Result(
        val success: Boolean,
        val out: List<String>,
        val err: List<String>
    )

    suspend fun exec(vararg commands: String): Result = withContext(Dispatchers.IO) {
        val result = Shell.cmd(*commands).exec()
        Result(result.isSuccess, result.out, result.err)
    }

    suspend fun isRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            Shell.getShell().isRoot
        } catch (e: Exception) {
            false
        }
    }
}
