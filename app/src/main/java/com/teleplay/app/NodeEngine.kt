package com.teleplay.app

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.os.Build
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream

object NodeEngine {
    @Volatile
    private var started = false

    @Volatile
    var lastError: String? = null
        private set

    external fun startNodeWithArguments(
        arguments: Array<String>,
        dataDir: String,
        cacheDir: String,
        nodeModulesDir: String
    ): Int

    private fun appendTrace(dataDir: File, msg: String) {
        try {
            File(dataDir, "node-boot.log").appendText("[KOTLIN] $msg\n")
        } catch (_: Exception) {
        }
    }

    private fun loadNativeLibraries() {
        try {
            System.loadLibrary("c++_shared")
        } catch (_: UnsatisfiedLinkError) {
        }
        System.loadLibrary("node")
        System.loadLibrary("native-lib")
    }

    fun ensureStarted(context: Context) {
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
            lastError = null

            val appContext = context.applicationContext
            val nodeDir = File(appContext.filesDir, "nodejs-project")
            val dataDir = File(appContext.filesDir, "teleplay-data")
            val cacheDir = appContext.cacheDir
            if (!dataDir.exists()) dataDir.mkdirs()

            // Fresh boot log on each engine process launch
            try {
                File(dataDir, "node-boot.log").writeText(
                    "=== TelePlay Engine Boot ===\n" +
                        "Device: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                        "Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n" +
                        "ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}\n"
                )
            } catch (_: Exception) {
            }

            val runnable = Runnable {
                try {
                    appendTrace(dataDir, "Loading native libraries...")
                    loadNativeLibraries()
                    appendTrace(dataDir, "Native libraries loaded.")

                    if (wasApkUpdated(appContext, nodeDir)) {
                        appendTrace(dataDir, "Extracting nodejs-project assets...")
                        if (nodeDir.exists()) {
                            nodeDir.deleteRecursively()
                        }
                        copyAssetFolder(appContext.assets, "nodejs-project", nodeDir)
                        saveUpdateStamp(appContext)
                        appendTrace(dataDir, "Assets extracted.")
                    }

                    val entryFile = File(nodeDir, "boot.js").absolutePath
                    val modulesDir = File(nodeDir, "node_modules").absolutePath
                    appendTrace(dataDir, "Invoking node::Start($entryFile)...")

                    val exitCode = startNodeWithArguments(
                        arrayOf(
                            "node",
                            entryFile,
                            "--android",
                            "--data-dir=${dataDir.absolutePath}"
                        ),
                        dataDir.absolutePath,
                        cacheDir.absolutePath,
                        modulesDir
                    )
                    lastError = "Node engine exited with code $exitCode"
                    appendTrace(dataDir, lastError!!)
                } catch (t: Throwable) {
                    val msg = "${t::class.java.simpleName}: ${t.message ?: "unknown"}"
                    lastError = msg
                    appendTrace(dataDir, "EXCEPTION: $msg")
                }
            }

            Thread(null, runnable, "TelePlayNodeThread", 8L * 1024L * 1024L).start()
        }
    }

    private fun currentApkStamp(context: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "${code}_${info.lastUpdateTime}"
        } catch (_: Exception) {
            "1_0"
        }
    }

    private fun wasApkUpdated(context: Context, nodeDir: File): Boolean {
        val entry = File(nodeDir, "boot.js")
        if (!entry.exists()) return true
        val prefs = context.getSharedPreferences("TELEPLAY_PREFS", Context.MODE_PRIVATE)
        val saved = prefs.getString("APK_STAMP", "") ?: ""
        return saved != currentApkStamp(context)
    }

    private fun saveUpdateStamp(context: Context) {
        val prefs = context.getSharedPreferences("TELEPLAY_PREFS", Context.MODE_PRIVATE)
        prefs.edit().putString("APK_STAMP", currentApkStamp(context)).apply()
    }

    private fun copyAssetFolder(assetManager: AssetManager, fromPath: String, toDir: File) {
        val entries = assetManager.list(fromPath)
        if (entries == null || entries.isEmpty()) {
            copyAssetFile(assetManager, fromPath, toDir)
            return
        }
        if (!toDir.exists()) toDir.mkdirs()
        for (name in entries) {
            copyAssetFolder(assetManager, "$fromPath/$name", File(toDir, name))
        }
    }

    private fun copyAssetFile(assetManager: AssetManager, fromPath: String, destFile: File) {
        destFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        try {
            BufferedInputStream(assetManager.open(fromPath), 16 * 1024).use { input ->
                BufferedOutputStream(FileOutputStream(destFile), 16 * 1024).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
        } catch (_: Exception) {
        }
    }
}
