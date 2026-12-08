package com.example

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.webkit.WebViewAssetLoader
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Layar utama TAQTI': antarmuka web (assets/taqti/index.html) di dalam WebView.
 * Analisis dan model harakat berjalan di perangkat. Akses jaringan hanya untuk: Periksa pembaruan
 * (GitHub Releases), Generator syiʿr (Gemini), dan tautan akun Google; semuanya lewat jembatan TaqtiNative.
 * WebView sendiri tidak boleh memuat apa pun selain berkas aplikasi.
 */
class TaqtiWebActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var shell: FrameLayout
    private val updater by lazy { UpdateManager(applicationContext) }
    private var kb = false
    @Volatile private var llmConn: HttpURLConnection? = null
    @Volatile private var llmCancelled = false
    private val llmBusy = AtomicBoolean(false)
    @Volatile private var llmLast = 0L

    private fun isNight(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /**
     * Keadaan sistem untuk halaman. Ruang bar sistem dan papan ketik diurus native (padding pada wadah),
     * jadi inset yang dilaporkan ke halaman selalu 0; halaman hanya perlu tahu mode malam dan papan ketik.
     */
    private fun sysJson(): JSONObject = JSONObject()
        .put("night", isNight())
        .put("kb", kb)
        .put("top", 0).put("bottom", 0).put("left", 0).put("right", 0)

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
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        WebView.setWebContentsDebuggingEnabled(false)
        webView = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            overScrollMode = android.view.View.OVER_SCROLL_NEVER
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            settings.textZoom = 100
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setGeolocationEnabled(false)
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    val u = request.url
                    val web = u.scheme == "http" || u.scheme == "https"
                    if (web && (u.scheme != "https" || u.host != WebViewAssetLoader.DEFAULT_DOMAIN)) {
                        // Halaman tidak punya alasan memuat apa pun dari internet.
                        return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                    }
                    return assetLoader.shouldInterceptRequest(u)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean = request.url.host != WebViewAssetLoader.DEFAULT_DOMAIN

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    runOnUiThread { recreate() }
                    return true
                }
            }
            addJavascriptInterface(Bridge(), "TaqtiNative")
        }

        // Wadah ber-padding: bar status, bar navigasi (tombol atau gestur), potongan layar dan papan ketik
        // tidak pernah menutupi isi, dan warna latarnya mengikuti tema aplikasi.
        shell = FrameLayout(this).apply {
            setBackgroundColor(if (isNight()) 0xFF011B2F.toInt() else 0xFFF3F5F7.toInt())
            addView(webView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        setContentView(shell)
        ViewCompat.setOnApplyWindowInsetsListener(shell) { v, insets ->
            val m = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(m.left, m.top, m.right, m.bottom)
            val now = insets.isVisible(WindowInsetsCompat.Type.ime())
            if (now != kb) { kb = now; pushSys() }
            WindowInsetsCompat.CONSUMED
        }

        // Back: tutup lembar pilihan, lalu kembali ke tab Taqti', lalu keluar dari aplikasi.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript(
                    "(function(){try{return window.__taqtiBack?!!window.__taqtiBack():false}catch(e){return false}})()"
                ) { r -> if (r != "true") finish() }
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

        /** Warna latar wadah (di belakang bar sistem) mengikuti tema, format #RRGGBB. */
        @JavascriptInterface
        fun setBg(hex: String) {
            if (!Regex("^#[0-9a-fA-F]{6}$").matches(hex)) return
            runOnUiThread { shell.setBackgroundColor(Color.parseColor(hex)) }
        }

        /** Kunci API Gemini disimpan terenkripsi di Android Keystore, tidak pernah di localStorage. */
        @JavascriptInterface
        fun keyState(): String {
            val k = SecureStore.get(applicationContext, "gemini")
            return JSONObject().put("has", !k.isNullOrEmpty()).put("tail", k?.takeLast(4) ?: "").toString()
        }

        @JavascriptInterface
        fun keySet(k: String): Boolean {
            val t = k.trim()
            if (!Regex("^AIza[0-9A-Za-z_\\-]{30,60}$").matches(t)) return false
            return SecureStore.put(applicationContext, "gemini", t)
        }

        @JavascriptInterface
        fun keyClear() = SecureStore.remove(applicationContext, "gemini")

        // ---- tautan akun Google (Credential Manager). Hanya identitas tampilan; tidak ada token yang disimpan. ----
        private val linkPrefs get() = applicationContext.getSharedPreferences("glink", Context.MODE_PRIVATE)

        @JavascriptInterface
        fun gStatus(): String = JSONObject()
            .put("configured", BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank())
            .put("linked", linkPrefs.getString("email", null) != null)
            .put("name", linkPrefs.getString("name", "") ?: "")
            .put("email", linkPrefs.getString("email", "") ?: "")
            .toString()

        @JavascriptInterface
        fun gSignIn(id: String) {
            if (offline) { emit(id, "result", offlineResult()); return }
            if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
                emit(id, "result", JSONObject().put("ok", false).put("code", "not_configured")
                    .put("message", "Tautan akun Google belum dikonfigurasi pada build ini."))
                return
            }
            runOnUiThread {
                try {
                    val nonce = ByteArray(16).also { SecureRandom().nextBytes(it) }
                        .let { Base64.encodeToString(it, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING) }
                    val opt = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).setNonce(nonce).build()
                    val req = GetCredentialRequest.Builder().addCredentialOption(opt).build()
                    CredentialManager.create(this@TaqtiWebActivity).getCredentialAsync(
                        this@TaqtiWebActivity, req, null, mainExecutor,
                        object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                            override fun onResult(result: GetCredentialResponse) {
                                val c = result.credential
                                if (c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                    try {
                                        val g = GoogleIdTokenCredential.createFrom(c.data)
                                        linkPrefs.edit().putString("email", g.id).putString("name", g.displayName ?: "").apply()
                                        emit(id, "result", JSONObject().put("ok", true).put("name", g.displayName ?: "").put("email", g.id))
                                    } catch (e: Exception) {
                                        emit(id, "result", JSONObject().put("ok", false).put("message", "Respons akun Google tidak dikenali."))
                                    }
                                } else {
                                    emit(id, "result", JSONObject().put("ok", false).put("message", "Jenis kredensial tidak didukung."))
                                }
                            }

                            override fun onError(e: GetCredentialException) {
                                val msg = when (e) {
                                    is GetCredentialCancellationException -> "Dibatalkan."
                                    is NoCredentialException -> "Tidak ada akun Google di perangkat ini. Tambahkan akun di Pengaturan perangkat lalu coba lagi."
                                    else -> "Gagal menautkan akun Google: ${e.message ?: e.javaClass.simpleName}"
                                }
                                emit(id, "result", JSONObject().put("ok", false).put("message", msg))
                            }
                        }
                    )
                } catch (e: Exception) {
                    emit(id, "result", JSONObject().put("ok", false).put("message", "Gagal menautkan akun Google: ${e.message ?: e.javaClass.simpleName}"))
                }
            }
        }

        @JavascriptInterface
        fun gSignOut(id: String) {
            linkPrefs.edit().clear().apply()
            runOnUiThread {
                try {
                    CredentialManager.create(this@TaqtiWebActivity).clearCredentialStateAsync(
                        ClearCredentialStateRequest(), null, mainExecutor,
                        object : CredentialManagerCallback<Void?, ClearCredentialException> {
                            override fun onResult(result: Void?) {}
                            override fun onError(e: ClearCredentialException) {}
                        }
                    )
                } catch (e: Exception) {}
                emit(id, "result", JSONObject().put("ok", true))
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
            val now = System.currentTimeMillis()
            if (now - llmLast < 600 || !llmBusy.compareAndSet(false, true)) {
                emit(id, "result", gemErr(-2, "Permintaan sebelumnya masih berjalan. Tunggu sebentar."))
                return
            }
            llmLast = now
            llmCancelled = false
            Thread {
                val out: JSONObject = try {
                    val j = JSONObject(req)
                    val key = SecureStore.get(applicationContext, "gemini").orEmpty()
                    if (key.isEmpty()) throw IllegalStateException("Kunci API Gemini belum diisi.")
                    val prompt = j.getString("prompt")
                    if (prompt.length > 24_000) throw IllegalArgumentException("Teks terlalu panjang.")
                    val model = j.optString("model").ifBlank { "gemini-flash-latest" }
                    if (!Regex("^[A-Za-z0-9._-]{2,80}$").matches(model)) {
                        gemErr(0, "Nama model tidak valid.")
                    } else {
                        val body = JSONObject()
                            .put("contents", JSONArray().put(JSONObject().put("role", "user")
                                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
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
                    llmBusy.set(false)
                }
                emit(id, "result", out)
            }.start()
        }

        /** Daftar model Gemini yang mendukung generateContent, dipakai bila nama model bawaan tidak ditemukan. */
        @JavascriptInterface
        fun llmModels(id: String) {
            if (offline) { emit(id, "result", offlineResult()); return }
            Thread {
                val out: JSONObject = try {
                    val key = SecureStore.get(applicationContext, "gemini").orEmpty()
                    if (key.isEmpty()) throw IllegalStateException("Kunci API Gemini belum diisi.")
                    val c = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
                        .openConnection() as HttpURLConnection
                    c.connectTimeout = 15_000
                    c.readTimeout = 30_000
                    c.setRequestProperty("x-goog-api-key", key)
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
