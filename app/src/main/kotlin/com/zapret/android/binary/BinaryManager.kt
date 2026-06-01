package com.zapret.android.binary

import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BinaryManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val filesDir: File get() = context.filesDir
    val nfqwsFile: File get() = File(context.filesDir, "nfqws")
    val tpwsFile: File get() = File(context.filesDir, "tpws")
    val listsDir: File get() = File(context.filesDir, "lists")
    val fakeDir: File get() = File(context.filesDir, "fake")

    fun extractAll() {
        val abi = detectAbi()
        extractBinary("binaries/$abi/nfqws", nfqwsFile)
        nfqwsFile.setExecutable(true, false)
        // tpws may be absent in some builds — fall back to nfqws binary
        val tpwsAsset = "binaries/$abi/tpws"
        extractBinary(if (assetExists(tpwsAsset)) tpwsAsset else "binaries/$abi/nfqws", tpwsFile)
        tpwsFile.setExecutable(true, false)

        listsDir.mkdirs()
        fakeDir.mkdirs()

        context.assets.list("lists")?.forEach { name ->
            val dest = File(listsDir, name)
            if (!dest.exists()) extractAsset("lists/$name", dest)
        }
        context.assets.list("fake")?.forEach { name ->
            val dest = File(fakeDir, name)
            if (!dest.exists()) extractAsset("fake/$name", dest)
        }
    }

    fun updateLists() {
        context.assets.list("lists")?.forEach { name ->
            extractAsset("lists/$name", File(listsDir, name))
        }
    }

    fun isExtracted(): Boolean = nfqwsFile.exists() && nfqwsFile.canExecute()
            && tpwsFile.exists() && tpwsFile.canExecute()

    fun currentAbi(): String = detectAbi()

    private fun detectAbi(): String {
        val supported = Build.SUPPORTED_ABIS
        return when {
            supported.contains("arm64-v8a") -> "arm64-v8a"
            supported.contains("armeabi-v7a") -> "armeabi-v7a"
            supported.contains("x86_64") -> "x86_64"
            supported.contains("x86") -> "x86"
            else -> "arm64-v8a"
        }
    }

    private fun assetExists(path: String): Boolean = try {
        context.assets.open(path).close(); true
    } catch (e: Exception) { false }

    private fun extractBinary(assetPath: String, dest: File) {
        context.assets.open(assetPath).use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private fun extractAsset(assetPath: String, dest: File) {
        context.assets.open(assetPath).use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
    }
}
