package com.teleplay.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var splashOverlay: LinearLayout
    private lateinit var splashStatus: TextView
    private lateinit var splashProgress: ProgressBar
    private lateinit var splashCopyBtn: Button
    private lateinit var splashErrorScroll: ScrollView
    private lateinit var splashError: TextView
    private lateinit var fullscreenContainer: FrameLayout

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    @Volatile
    private var engineBound = false

    @Volatile
    private var engineFailed = false

    @Volatile
    private var pageLoaded = false

    private val engineConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            engineBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            if (!pageLoaded) {
                handleEngineCrash("Engine service disconnected unexpectedly.")
            }
        }

        override fun onBindingDied(name: ComponentName?) {
            if (!pageLoaded) {
                handleEngineCrash("Engine process (:engine) terminated during startup.")
            }
        }
    }

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = filePathCallback ?: return@registerForActivityResult
            filePathCallback = null

            if (result.resultCode != Activity.RESULT_OK || result.data == null) {
                callback.onReceiveValue(null)
                return@registerForActivityResult
            }

            val data = result.data!!
            val uris = mutableListOf<Uri>()
            val clip = data.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { uris.add(it) }
                }
            } else {
                data.data?.let { uris.add(it) }
            }
            callback.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webview)
        splashOverlay = findViewById(R.id.splash_overlay)
        splashStatus = findViewById(R.id.splash_status)
        splashProgress = findViewById(R.id.splash_progress)
        splashCopyBtn = findViewById(R.id.splash_copy_btn)
        splashErrorScroll = findViewById(R.id.splash_error_scroll)
        splashError = findViewById(R.id.splash_error)
        fullscreenContainer = findViewById(R.id.fullscreen_container)

        splashCopyBtn.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("TelePlay Diagnostics", splashError.text))
            Toast.makeText(this, "Copied error details!", Toast.LENGTH_SHORT).show()
        }

        configureWebView()
        setupBackNavigation()
        startAndWaitForEngine()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val host = uri.host ?: ""
                if (host == "127.0.0.1" || host == "localhost") {
                    return false
                }
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (_: Exception) {
                    false
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                pageLoaded = true
                webView.visibility = View.VISIBLE
                splashOverlay.visibility = View.GONE
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback

                val allowMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                val acceptTypes = fileChooserParams?.acceptTypes ?: emptyArray()
                val wantsImage = acceptTypes.any { it.contains("image", ignoreCase = true) }

                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = if (wantsImage) "image/*" else "*/*"
                    if (allowMultiple) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                return try {
                    fileChooserLauncher.launch(Intent.createChooser(intent, "Select file"))
                    true
                } catch (_: Exception) {
                    this@MainActivity.filePathCallback = null
                    false
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                fullscreenContainer.addView(view)
                fullscreenContainer.visibility = View.VISIBLE
                webView.visibility = View.GONE
                setSystemBarsHidden(true)
            }

            override fun onHideCustomView() {
                hideCustomVideoView()
            }
        }
    }

    private fun hideCustomVideoView() {
        val view = customView ?: return
        fullscreenContainer.removeView(view)
        fullscreenContainer.visibility = View.GONE
        webView.visibility = View.VISIBLE
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        setSystemBarsHidden(false)
    }

    private fun setSystemBarsHidden(hidden: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (hidden) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun showStartupError(message: String) {
        engineFailed = true
        runOnUiThread {
            splashProgress.visibility = View.GONE
            splashStatus.text = "TelePlay Engine Error"
            splashError.text = message
            splashCopyBtn.visibility = View.VISIBLE
            splashErrorScroll.visibility = View.VISIBLE
        }
    }

    private fun readBootLog(): String {
        val logFile = File(applicationContext.filesDir, "teleplay-data/node-boot.log")
        return try {
            if (logFile.exists()) logFile.readText().takeLast(6000) else "(node-boot.log not found)"
        } catch (e: Exception) {
            "(unable to read log: ${e.message})"
        }
    }

    private fun readExitReasons(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return ""
        return try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val reasons = am.getHistoricalProcessExitReasons(packageName, 0, 5)
            buildString {
                for (info in reasons) {
                    val reasonName = when (info.reason) {
                        ApplicationExitInfo.REASON_CRASH -> "CRASH_JAVA"
                        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
                        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
                        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
                        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
                        else -> "REASON_${info.reason}"
                    }
                    appendLine("Process: ${info.processName} | $reasonName | status=${info.status} | desc=${info.description}")
                    try {
                        val trace = info.traceInputStream?.bufferedReader()?.readText()?.take(1800)
                        if (!trace.isNullOrBlank()) {
                            appendLine("--- Tombstone / Trace ---")
                            appendLine(trace)
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun handleEngineCrash(summary: String) {
        if (engineFailed || pageLoaded) return
        engineFailed = true
        Thread {
            try { Thread.sleep(350) } catch (_: InterruptedException) {}
            val details = buildString {
                appendLine(summary)
                appendLine()
                appendLine("=== Boot Log ===")
                appendLine(readBootLog())
                val exitInfo = readExitReasons()
                if (exitInfo.isNotBlank()) {
                    appendLine()
                    appendLine("=== Android Process Exit Info ===")
                    appendLine(exitInfo)
                }
            }
            showStartupError(details)
        }.start()
    }

    private fun startAndWaitForEngine() {
        val intent = Intent(this, NodeService::class.java)
        bindService(intent, engineConnection, Context.BIND_AUTO_CREATE)

        Thread {
            val deadline = System.currentTimeMillis() + 45_000L
            while (System.currentTimeMillis() < deadline && !engineFailed && !pageLoaded) {
                try {
                    val logText = readBootLog()
                    val lastLine = logText.lines().lastOrNull { it.isNotBlank() }
                    if (!lastLine.isNullOrBlank() && lastLine.startsWith("[")) {
                        runOnUiThread {
                            if (!engineFailed && !pageLoaded) splashStatus.text = lastLine
                        }
                    }

                    val conn = (URL("http://127.0.0.1:3000/api/health").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 500
                        readTimeout = 500
                        requestMethod = "GET"
                    }
                    val code = conn.responseCode
                    val body = conn.inputStream.bufferedReader().readText()
                    conn.disconnect()
                    if (code == 200) {
                        val json = JSONObject(body)
                        if (json.optBoolean("ok", false)) {
                            runOnUiThread {
                                if (!pageLoaded) webView.loadUrl("http://127.0.0.1:3000/")
                            }
                            return@Thread
                        }
                        val bootErr = json.optString("bootError", "")
                        if (bootErr.isNotBlank()) {
                            showStartupError("Node JS Startup Error:\n\n$bootErr\n\n=== Boot Log ===\n${readBootLog()}")
                            return@Thread
                        }
                    }
                } catch (_: Exception) {
                    // Server still starting
                }
                try {
                    Thread.sleep(200)
                } catch (_: InterruptedException) {
                    return@Thread
                }
            }
            if (!engineFailed && !pageLoaded) {
                handleEngineCrash("Timed out waiting for TelePlay local server.")
            }
        }.start()
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    hideCustomVideoView()
                    return
                }
                if (!pageLoaded) {
                    moveTaskToBack(true)
                    return
                }
                webView.evaluateJavascript(
                    "(function(){return (window.__teleHandleBack && window.__teleHandleBack()) ? 'handled' : 'exit';})()"
                ) { result ->
                    if (result != "\"handled\"") {
                        moveTaskToBack(true)
                    }
                }
            }
        })
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun saveTextFile(filename: String, content: String): String {
            val safeName = filename.replace(Regex("[\\\\/:*?\"<>|]+"), "_")
                .let { if (it.endsWith(".txt", ignoreCase = true)) it else "$it.txt" }

            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/TelePlay")
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("MediaStore insert failed")
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Unable to open output stream")
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Saved to Downloads/TelePlay/$safeName", Toast.LENGTH_LONG).show()
                    }
                    "Downloads/TelePlay/$safeName"
                } else {
                    val baseDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                    val outDir = File(baseDir, "TelePlay").apply { mkdirs() }
                    val outFile = File(outDir, safeName)
                    outFile.writeText(content, Charsets.UTF_8)
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Saved to ${outFile.absolutePath}", Toast.LENGTH_LONG).show()
                    }
                    outFile.absolutePath
                }
            } catch (e: Exception) {
                ""
            }
        }

        @JavascriptInterface
        fun setKeepScreenOn(enable: Boolean) {
            runOnUiThread {
                if (enable) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }
    }

    override fun onDestroy() {
        if (engineBound) {
            try { unbindService(engineConnection) } catch (_: Exception) {}
            engineBound = false
        }
        webView.destroy()
        super.onDestroy()
    }
}
