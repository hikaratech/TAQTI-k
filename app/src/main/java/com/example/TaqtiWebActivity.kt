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
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewAssetLoader
import com.example.ai.HarakatAiRepository
import com.example.ai.configureAppCheck
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Layar utama TAQTI': antarmuka web (assets/taqti/index.html) di dalam WebView.
 * Harakat AI dijalankan di sini lewat Gemini (Firebase AI Logic) dan dijawab ke halaman
 * melalui window.TaqtiNative.
 */
class TaqtiWebActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private val repository = HarakatAiRepository()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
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

    private fun reply(id: String, ok: Boolean, payloadJson: String) {
        val js = "window.__taqtiAiResult(${JSONObject.quote(id)},$ok,$payloadJson)"
        runOnUiThread { if (!isDestroyed) webView.evaluateJavascript(js, null) }
    }

    private fun error(code: String, message: String): String =
        JSONObject().put("code", code).put("message", message).toString()

    private fun classify(e: Throwable): Pair<String, String> {
        val m = (e.message ?: "").lowercase()
        return when {
            "app check" in m || "appcheck" in m || "403" in m ->
                "appcheck" to "App Check menolak permintaan. Daftarkan token debug di Firebase Console."
            "quota" in m || "429" in m || "resource_exhausted" in m || "rate limit" in m ->
                "rate_limited" to "Kuota atau batas permintaan AI tercapai. Coba lagi nanti."
            "timeout" in m || "waktu permintaan" in m || "deadline" in m ->
                "upstream_error" to "Waktu permintaan AI habis. Periksa koneksi lalu coba lagi."
            "unable to resolve host" in m || "network" in m || "unavailable" in m ->
                "upstream_error" to "Tidak bisa menghubungi AI. Periksa koneksi internet."
            else -> "upstream_error" to "Harakat AI gagal. Coba lagi."
        }
    }

    private fun buildPrompt(lines: List<String>): String = """
        Tambahkan harakat (tasykil) lengkap dan benar pada setiap baris teks Arab di bawah ini, sesuai kaidah Nahwu dan Sharaf.

        Aturan:
        1. Ubah hanya harakat. Jangan menambah, menghapus, mengganti, atau menukar huruf maupun kata. Pertahankan spasi dan tanda pemisah seperti * persis seperti input.
        2. Ikuti tata bahasa kalimat: i'rab akhir kata yang benar (termasuk kata terakhir tiap baris, dalam bentuk penuh tanpa waqaf, dengan tanwin bila kata nakirah), wazan fi'il yang benar, dan idhafah serta kesesuaian sifat dan maushuf yang benar. JANGAN menyesuaikan harakat dengan wazan atau bahar syair.
        3. Beri fathah, dhammah, atau kasrah pada setiap huruf berharakat. Beri sukun pada setiap huruf mati, kecuali huruf mad (alif setelah fathah, wau setelah dhammah, ya setelah kasrah) yang dibiarkan tanpa tanda. Beri syaddah beserta harakatnya pada huruf rangkap. Tulis tanwin seperti biasa.
        4. Untuk alif lam ta'rif: jangan beri tanda pada hamzah washal, beri sukun pada lam sebelum huruf qamariyah, dan beri syaddah pada huruf syamsiyah setelah alif lam tanpa sukun pada lam.
        5. Pertahankan harakat yang sudah ada jika benar, dan perbaiki hanya jika jelas salah.

        Jawab dengan vocalizedText berisi baris-baris berharakat, tepat satu baris untuk setiap baris input, dengan urutan sama, dipisah baris baru. Isi note dengan satu kalimat singkat berbahasa Indonesia.

        Input (satu baris per baris):
        ${lines.joinToString("\n")}
    """.trimIndent()

    inner class Bridge {
        @JavascriptInterface
        fun harakat(id: String, linesJson: String) {
            val lines = try {
                val arr = JSONArray(linesJson)
                List(arr.length()) { arr.getString(it) }
            } catch (e: Exception) {
                reply(id, false, error("invalid_request", "Input tidak valid."))
                return
            }
            if (lines.isEmpty()) {
                reply(id, false, error("invalid_request", "Teks kosong."))
                return
            }
            lifecycleScope.launch {
                val result = repository.addHarakat(
                    rawArabicText = lines.joinToString("\n"),
                    promptOverride = buildPrompt(lines)
                )
                result.onSuccess { r ->
                    val out = r.vocalizedText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                    if (out.size == lines.size) {
                        reply(id, true, JSONArray(out).toString())
                    } else {
                        reply(id, false, error("invalid_json", "AI mengembalikan jumlah baris yang berbeda. Coba lagi."))
                    }
                }
                result.onFailure { e ->
                    val (code, msg) = classify(e)
                    reply(id, false, error(code, msg))
                }
            }
        }
    }
}
