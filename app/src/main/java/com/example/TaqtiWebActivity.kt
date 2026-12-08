package com.example

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Layar utama TAQTI': antarmuka web (assets/taqti/index.html) di dalam WebView.
 * Semuanya berjalan di perangkat, termasuk model harakat. Satu-satunya akses jaringan adalah
 * fitur Periksa pembaruan (GitHub Releases), lewat window.TaqtiNative.
 */
class TaqtiWebActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private val updater by lazy { UpdateManager(applicationContext) }
    private var insTop = 0f
    private var insBottom = 0f
    private var insLeft = 0f
    private var insRight = 0f
    @Volatile private var llmConn: HttpURLConnection? = null
    @Volatile private var llmCancelled = false

    private fun isNight(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /** Keadaan sistem untuk halaman: mode malam perangkat dan tinggi bar sistem (dalam piksel CSS). */
    private fun sysJson(): JSONObject = JSONObject()
        .put("night", isNight())
        .put("top", insTop.toDouble())
        .put("bottom", insBottom.toDouble())
        .put("left", insLeft.toDouble())
        .put("right", insRight.toDouble())

    private fun pushSys() {
        val js = "window.__taqtiSys&&window.__taqtiSys(${sysJson()})"
        runOnUiThread { if (!isDestroyed) webView.evaluateJavascript(js, null) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        pushSys()
    }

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
            val d = resources.displayMetrics.density
            insTop = bars.top / d
            insBottom = bars.bottom / d
            insLeft = bars.left / d
            insRight = bars.right / d
            pushSys()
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
        fun sys(): String = sysJson().toString()

        /** Warna ikon bar status dan bar navigasi mengikuti tema aplikasi: tema gelap berikon putih, tema terang berikon hitam. */
        @JavascriptInterface
        fun setBars(dark: Boolean) {
            runOnUiThread {
                val c = WindowCompat.getInsetsController(window, window.decorView)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
        }

        @JavascriptInterface
        fun openUrl(url: String): Boolean {
            val ok = url.startsWith("https://aistudio.google.com/") || url.startsWith("https://github.com/hikaratech/")
            if (!ok) return false
            return try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (e: Exception) {
                false
            }
        }

        @JavascriptInterface
        fun clip(): String = try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this@TaqtiWebActivity)?.toString()?.trim()?.take(600) ?: ""
        } catch (e: Exception) {
            ""
        }

        private fun gemErr(status: Int, message: String): JSONObject =
            JSONObject().put("ok", false).put("status", status).put("message", message)

        private fun errMessage(c: HttpURLConnection): String = try {
            val t = (c.errorStream ?: return "").bufferedReader().use { it.readText() }
            JSONObject(t).optJSONObject("error")?.optString("message") ?: t.take(200)
        } catch (e: Exception) {
            ""
        }

        /** Panggilan Gemini lewat native: tanpa batasan CORS dan tidak bergantung pada WebView. req = JSON {key, model, prompt}. */
        @JavascriptInterface
        fun llmGemini(id: String, req: String) {
            if (offline) { emit(id, "result", offlineResult()); return }
            llmCancelled = false
            Thread {
                val out: JSONObject = try {
                    val j = JSONObject(req)
                    val key = j.getString("key").trim()
                    val model = j.optString("model").ifBlank { "gemini-flash-latest" }
                    if (!Regex("^[A-Za-z0-9._-]{2,80}$").matches(model)) {
                        gemErr(0, "Nama model tidak valid.")
                    } else {
                        val body = JSONObject()
                            .put("contents", JSONArray().put(JSONObject().put("role", "user")
                                .put("parts", JSONArray().put(JSONObject().put("text", j.getString("prompt"))))))
                            .put("generationConfig", JSONObject().put("temperature", 0.9).put("maxOutputTokens", 8192))
                        val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                            .openConnection() as HttpURLConnection
                        llmConn = c
                        c.requestMethod = "POST"
                        c.connectTimeout = 20_000
                        c.readTimeout = 150_000
                        c.doOutput = true
                        c.setRequestProperty("Content-Type", "application/json")
                        c.setRequestProperty("x-goog-api-key", key)
                        c.outputStream.use { it.write(body.toString().toByteArray()) }
                        val st = c.responseCode
                        if (st !in 200..299) {
                            gemErr(st, errMessage(c))
                        } else {
                            val r = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                            val cand = r.optJSONArray("candidates")?.optJSONObject(0)
                            val parts = cand?.optJSONObject("content")?.optJSONArray("parts")
                            val sb = StringBuilder()
                            if (parts != null) for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text"))
                            if (sb.isBlank()) {
                                val why = r.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
                                    .ifBlank { cand?.optString("finishReason").orEmpty() }
                                gemErr(-1, why)
                            } else JSONObject().put("ok", true).put("text", sb.toString())
                        }
                    }
                } catch (e: java.net.UnknownHostException) {
                    gemErr(-2, "Tidak ada koneksi internet.")
                } catch (e: java.net.SocketTimeoutException) {
                    gemErr(-2, "Waktu permintaan habis.")
                } catch (e: Exception) {
                    if (llmCancelled) gemErr(-3, "Dibatalkan.") else gemErr(-2, e.message ?: e.javaClass.simpleName)
                } finally {
                    llmConn = null
                }
                emit(id, "result", out)
            }.start()
        }

        /** Daftar model Gemini yang mendukung generateContent, dipakai bila nama model bawaan tidak ditemukan. */
        @JavascriptInterface
        fun llmModels(id: String, key: String) {
            if (offline) { emit(id, "result", offlineResult()); return }
            Thread {
                val out: JSONObject = try {
                    val c = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
                        .openConnection() as HttpURLConnection
                    c.connectTimeout = 15_000
                    c.readTimeout = 30_000
                    c.setRequestProperty("x-goog-api-key", key.trim())
                    val st = c.responseCode
                    if (st !in 200..299) gemErr(st, errMessage(c)) else {
                        val arr = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optJSONArray("models")
                        val names = JSONArray()
                        if (arr != null) for (i in 0 until arr.length()) {
                            val m = arr.getJSONObject(i)
                            val methods = m.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                            if (methods.contains("generateContent")) names.put(m.optString("name").removePrefix("models/"))
                        }
                        JSONObject().put("ok", true).put("models", names)
                    }
                } catch (e: Exception) {
                    gemErr(-2, e.message ?: e.javaClass.simpleName)
                }
                emit(id, "result", out)
            }.start()
        }

        @JavascriptInterface
        fun llmCancel() {
            llmCancelled = true
            val c = llmConn
            llmConn = null
            try { c?.disconnect() } catch (e: Exception) {}
        }

        @JavascriptInterface
        fun setMode(online: Boolean) {
            offline = !online
            if (offline) { updater.cancelled = true; llmCancel() }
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
