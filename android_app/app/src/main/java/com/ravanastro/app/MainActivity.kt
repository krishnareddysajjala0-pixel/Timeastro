package com.ravanastro.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val LOCATION_PERMISSION_REQUEST_CODE = 1001
    private val HOME_URL = "http://127.0.0.1:5000?app=1"
    private var isServerLoaded = false
    private var lastGoodServerUrl = HOME_URL
    private var clearHistoryOnNextPage = false
    private var consecutiveErrorCount = 0
    private val isBootstrappingServer = AtomicBoolean(false)
    private var backCallback: OnBackPressedCallback? = null

    companion object {
        init {
            try {
                System.loadLibrary("swisseph")
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun printPage() {
            runOnUiThread {
                try {
                    val printManager = getSystemService(PRINT_SERVICE) as PrintManager
                    val jobName = "RavanAstro_Kundali"
                    val printAdapter = webView.createPrintDocumentAdapter(jobName)
                    val printAttributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager.print(jobName, printAdapter, printAttributes)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        @JavascriptInterface
        fun sharePdfData(base64Data: String, fileName: String) {
            runOnUiThread {
                try {
                    val cleanBase64 = if (base64Data.contains(",")) {
                        base64Data.substringAfter(",")
                    } else {
                        base64Data
                    }
                    val pdfBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                    val pdfFile = File(cacheDir, if (fileName.isEmpty()) "RavanAstro_Kundali.pdf" else fileName)
                    pdfFile.writeBytes(pdfBytes)

                    val uri = FileProvider.getUriForFile(
                        this@MainActivity,
                        "${packageName}.fileprovider",
                        pdfFile
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share Kundali PDF..."))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        @JavascriptInterface
        fun sharePdf() {
            printPage()
        }

        @JavascriptInterface
        fun retryConnection() {
            runOnUiThread {
                consecutiveErrorCount = 0
                showLoadingHtml()
                ensureServerAndLoad(lastGoodServerUrl, loadWhenAlreadyUp = true)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Wrap WebView inside a FrameLayout so system bar / cutout / IME insets
        // shrink the container bounds cleanly (WebView ignores View.setPadding directly).
        val rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Create WebView UI immediately with dark background so launch renders cleanly
        webView = WebView(this)
        webView.setBackgroundColor(Color.parseColor("#121212"))
        rootContainer.addView(
            webView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        setContentView(rootContainer)

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { v, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(rootContainer)

        // Configure WebView settings for full app capabilities and smooth Back caching
        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.setGeolocationEnabled(true)
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = false
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        // Identify Android App in User-Agent
        settings.userAgentString = settings.userAgentString + " RavanAstroApp/Android"

        webView.addJavascriptInterface(WebAppInterface(), "AndroidPrint")

        webView.webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                callback?.invoke(origin, true, false)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val targetUri = request?.url ?: return false
                val scheme = targetUri.scheme?.lowercase() ?: ""
                val host = targetUri.host?.lowercase() ?: ""
                if ((scheme == "http" || scheme == "https") && host != "127.0.0.1" && host != "localhost") {
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                        true
                    } catch (e: Exception) {
                        e.printStackTrace()
                        false
                    }
                }
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url != null && url.startsWith("http://127.0.0.1:5000")) {
                    consecutiveErrorCount = 0
                    if (!url.contains("/go-to-birth-chart")) {
                        lastGoodServerUrl = url
                    }
                    if (clearHistoryOnNextPage) {
                        view?.clearHistory()
                        clearHistoryOnNextPage = false
                    }
                    // Ensure any stale loading overlay never stays stuck across navigation/resume
                    view?.evaluateJavascript(
                        "(function(){var o=document.getElementById('loading-overlay');if(o)o.style.display='none';var l=document.getElementById('loading');if(l)l.style.display='none';})();",
                        null
                    )
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                val failingUrl = request?.url?.toString() ?: ""
                if (request?.isForMainFrame == true && isServerLoaded && failingUrl.startsWith("http://127.0.0.1:5000")) {
                    consecutiveErrorCount++
                    if (consecutiveErrorCount > 2) {
                        showErrorHtml()
                    } else {
                        view?.postDelayed({
                            if (!isFinishing && !isDestroyed) {
                                ensureServerAndLoad(failingUrl, loadWhenAlreadyUp = true)
                            }
                        }, 350)
                    }
                }
            }
        }

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!::webView.isInitialized) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    return
                }
                val history = webView.copyBackForwardList()
                var stepsBack = -1
                var i = history.currentIndex - 1
                while (i >= 0) {
                    val itemUrl = history.getItemAtIndex(i)?.url ?: ""
                    val isTrap = itemUrl.isEmpty() ||
                        itemUrl.startsWith("about:") ||
                        itemUrl.startsWith("data:") ||
                        itemUrl.contains("/go-to-birth-chart")
                    if (!isTrap) {
                        stepsBack = i - history.currentIndex
                        break
                    }
                    i--
                }
                if (i >= 0 && webView.canGoBackOrForward(stepsBack)) {
                    webView.goBackOrForward(stepsBack)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        }
        backCallback = callback
        onBackPressedDispatcher.addCallback(this, callback)

        // Show immediate loading screen without blocking UI thread on Python startup
        showLoadingHtml()

        // Request runtime location permissions
        requestLocationPermission()

        // Start embedded Python + Flask in background, poll quickly, and load home
        clearHistoryOnNextPage = true
        ensureServerAndLoad(HOME_URL, loadWhenAlreadyUp = true)
    }

    private fun showLoadingHtml() {
        val loadingHtml = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        background-color: #121212;
                        color: #ffffff;
                        font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        justify-content: center;
                        height: 100vh;
                        margin: 0;
                    }
                    .spinner {
                        border: 4px solid rgba(255,255,255,0.1);
                        width: 48px;
                        height: 48px;
                        border-radius: 50%;
                        border-left-color: #ff9800;
                        animation: spin 1s linear infinite;
                        margin-bottom: 20px;
                    }
                    @keyframes spin {
                        0% { transform: rotate(0deg); }
                        100% { transform: rotate(360deg); }
                    }
                    h2 { font-weight: 500; font-size: 20px; margin: 0; }
                </style>
            </head>
            <body>
                <div class="spinner"></div>
                <h2>Loading Astro Dwadasa...</h2>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(null, loadingHtml, "text/html", "UTF-8", null)
    }

    private fun showErrorHtml() {
        val errorHtml = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        background-color: #121212;
                        color: #ffffff;
                        font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        justify-content: center;
                        height: 100vh;
                        margin: 0;
                        padding: 20px;
                        text-align: center;
                    }
                    h2 { font-weight: 600; font-size: 22px; color: #ff5252; margin-bottom: 10px; }
                    p { color: #cccccc; font-size: 15px; margin-bottom: 24px; line-height: 1.4; }
                    .btn {
                        background-color: #ff9800;
                        color: #000000;
                        font-weight: 600;
                        padding: 12px 28px;
                        border-radius: 24px;
                        text-decoration: none;
                        font-size: 16px;
                    }
                </style>
            </head>
            <body>
                <h2>Server Connection Error</h2>
                <p>Unable to connect to the internal server. Please tap retry to try connecting again.</p>
                <a href="javascript:void(0)" onclick="if(window.AndroidPrint && AndroidPrint.retryConnection){AndroidPrint.retryConnection();}else{window.location.href='http://127.0.0.1:5000?app=1';}" class="btn">Retry</a>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(null, errorHtml, "text/html", "UTF-8", null)
    }

    private fun requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        }
    }

    override fun onPause() {
        super.onPause()
        if (::webView.isInitialized) {
            webView.onPause()
        }
    }

    override fun onResume() {
        super.onResume()
        backCallback?.isEnabled = true
        if (::webView.isInitialized) {
            webView.onResume()
            webView.resumeTimers()
            if (isServerLoaded) {
                webView.evaluateJavascript(
                    "(function(){var o=document.getElementById('loading-overlay');if(o)o.style.display='none';var l=document.getElementById('loading');if(l)l.style.display='none';})();",
                    null
                )
                ensureServerAndLoad(lastGoodServerUrl, loadWhenAlreadyUp = false)
            }
        }
    }

    private fun isHealthEndpointUp(): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("http://127.0.0.1:5000/health")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 400
                readTimeout = 400
                requestMethod = "GET"
                useCaches = false
            }
            conn.responseCode == 200
        } catch (e: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun ensureServerAndLoad(targetUrl: String, loadWhenAlreadyUp: Boolean) {
        if (!isBootstrappingServer.compareAndSet(false, true)) {
            return
        }
        Thread {
            var connected = false
            try {
                if (isHealthEndpointUp()) {
                    connected = true
                    if (!loadWhenAlreadyUp) {
                        return@Thread
                    }
                } else {
                    if (!Python.isStarted()) {
                        Python.start(AndroidPlatform(applicationContext))
                    }
                    val pyModule = Python.getInstance().getModule("server_launcher")
                    Thread {
                        try {
                            pyModule.callAttr("start_server")
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }.start()

                    val deadlineMs = System.currentTimeMillis() + 25_000L
                    while (!connected && System.currentTimeMillis() < deadlineMs) {
                        if (isHealthEndpointUp()) {
                            connected = true
                        } else {
                            Thread.sleep(50)
                        }
                    }
                }

                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (connected) {
                        isServerLoaded = true
                        val currentUrl = webView.url ?: ""
                        if (loadWhenAlreadyUp || currentUrl.isEmpty() || currentUrl.startsWith("about:") || currentUrl.startsWith("data:")) {
                            webView.loadUrl(targetUrl)
                        }
                    } else {
                        showErrorHtml()
                    }
                }
            } finally {
                isBootstrappingServer.set(false)
            }
        }.start()
    }
}
