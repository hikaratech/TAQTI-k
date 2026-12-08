package com.example

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject

/**
 * Layar utama TAQTI': antarmuka web (assets/taqti/index.html) di dalam WebView.
 * Semuanya berjalan di perangkat, termasuk model harakat. Satu-satunya akses jaringan adalah
 * fitur Periksa pembaruan (GitHub Releases), lewat window.TaqtiNative.
 */
class TaqtiWebActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private val updater by lazy { UpdateManager(applicationContext) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean = request.url.host != WebViewAssetLoader.DEFAULT_DOMAIN
            }
            addJavascriptInterface(Bridge(), "TaqtiNative")
        }
        setContentView(webView)

        ViewCompat.setOnApplyWindowInsetsListener(webView) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })

        if (savedInstanceState == null) {
            webView.loadUrl("https://${WebViewAssetLoader.DEFAULT_DOMAIN}/assets/taqti/index.html")
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        webView.removeJavascriptInterface("TaqtiNative")
        webView.destroy()
        super.onDestroy()
    }

    private fun emit(id: String, event: String, payload: JSONObject) {
        val js = "window.__taqtiUpd&&window.__taqtiUpd(${JSONObject.quote(id)},${JSONObject.quote(event)},$payload)"
        runOnUiThread { if (!isDestroyed) webView.evaluateJavascript(js, null) }
    }

    /** Jembatan JavaScript: hanya info versi dan pembaruan aplikasi. Harakat dikerjakan model di dalam halaman. */
    inner class Bridge {
        /** Mode offline dari Pengaturan: semua akses jaringan dari sisi aplikasi ditolak. */
        @Volatile private var offline = false

        private fun offlineResult(): JSONObject =
            JSONObject().put("ok", false).put("code", "offline").put("message", "Mode offline aktif. Pindah ke mode online di Pengaturan.")

        @JavascriptInterface
        fun setMode(online: Boolean) {
            offline = !online
            if (offline) updater.cancelled = true
        }

        @JavascriptInterface
        fun appInfo(): String = updater.current().put("update", true).toString()

        @JavascriptInterface
        fun updCheck(id: String) {
            if (offline) { emit(id, "result", offlineResult()); return }
            Thread { emit(id, "result", updater.check()) }.start()
        }

        @JavascriptInterface
        fun updDownload(id: String, url: String) {
            if (offline) { emit(id, "result", offlineResult()); return }
            Thread {
                val r = updater.download(url) { done, total ->
                    emit(id, "progress", JSONObject().put("done", done).put("total", total))
                }
                emit(id, "result", r)
            }.start()
        }

        @JavascriptInterface
        fun updHas(): Boolean = updater.hasDownloaded()

        @JavascriptInterface
        fun updInstall(id: String) {
            runOnUiThread {
                val r = try {
                    updater.install()
                } catch (e: Exception) {
                    JSONObject().put("ok", false).put("code", "error")
                        .put("message", "Tidak bisa membuka pemasang: ${e.message ?: e.javaClass.simpleName}")
                }
                emit(id, "result", r)
            }
        }

        @JavascriptInterface
        fun updCancel() {
            updater.cancelled = true
        }
    }
}
