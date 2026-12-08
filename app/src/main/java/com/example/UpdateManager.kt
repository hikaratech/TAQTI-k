package com.example

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Periksa pembaruan, lalu unduh APK terbaru lewat DownloadManager milik sistem.
 * Aplikasi ini sengaja TIDAK meminta izin memasang paket: setelah unduhan selesai, pengguna mengetuk
 * notifikasi unduhan (atau berkas di Unduhan) dan pemasang sistem yang mengurusnya. Ini lebih aman dan
 * tidak memicu heuristik "pemasang aplikasi lain" di Play Protect.
 * Sumber rilis: GitHub Releases repositori [REPO] (tag `build-N`, N sama dengan versionCode).
 */
class UpdateManager(private val ctx: Context) {

    companion object {
        const val REPO = "hikaratech/TAQTI-k"
        private const val DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"
        private const val APK_NAME = "TAQTI-update.apk"
        private const val APK_MIME = "application/vnd.android.package-archive"
    }

    @Volatile
    var cancelled = false

    private val dm get() = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val prefs get() = ctx.getSharedPreferences("upd", Context.MODE_PRIVATE)

    fun current(): JSONObject = JSONObject()
        .put("code", BuildConfig.VERSION_CODE)
        .put("name", BuildConfig.VERSION_NAME)

    private fun fail(code: String, message: String): JSONObject =
        JSONObject().put("ok", false).put("code", code).put("message", message)

    private fun open(url: String, accept: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("Accept", accept)
        c.setRequestProperty("User-Agent", "TAQTI-updater/${BuildConfig.VERSION_NAME}")
        return c
    }

    /** Cek rilis terbaru. Dipanggil dari thread latar. */
    fun check(): JSONObject {
        try {
            val c = open("https://api.github.com/repos/$REPO/releases/latest", "application/vnd.github+json")
            val status = c.responseCode
            if (status == 404) {
                return fail(
                    "not_found",
                    "Rilis tidak bisa dibaca. Pastikan repositori TAQTI-k bersifat publik dan sudah punya rilis."
                )
            }
            if (status == 403 || status == 429) {
                return fail("rate_limited", "Batas permintaan GitHub tercapai. Coba lagi beberapa menit lagi.")
            }
            if (status !in 200..299) return fail("http_$status", "Server rilis menjawab $status.")
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val tag = j.optString("tag_name")
            val n = Regex("^build-(\\d{1,9})$").find(tag)?.groupValues?.get(1)?.toIntOrNull()
                ?: return fail("bad_tag", "Nama rilis tidak dikenali.")
            var url = ""
            var size = 0L
            val assets = j.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk")) {
                        url = a.optString("browser_download_url")
                        size = a.optLong("size")
                        break
                    }
                }
            }
            if (url.isEmpty() || !url.startsWith(DOWNLOAD_PREFIX)) {
                return fail("no_apk", "Rilis terbaru tidak memuat berkas APK.")
            }
            val latest = JSONObject()
                .put("code", n)
                .put("tag", tag)
                .put("name", j.optString("name").take(80))
                .put("notes", j.optString("body").take(600))
                .put("published", j.optString("published_at"))
                .put("url", url)
                .put("size", size)
            return JSONObject()
                .put("ok", true)
                .put("current", current())
                .put("latest", latest)
                .put("newer", n > BuildConfig.VERSION_CODE)
        } catch (e: java.net.UnknownHostException) {
            return fail("offline", "Tidak ada koneksi internet.")
        } catch (e: java.net.SocketTimeoutException) {
            return fail("timeout", "Waktu permintaan habis. Coba lagi.")
        } catch (e: Exception) {
            return fail("error", "Gagal memeriksa pembaruan: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun statusOf(id: Long): Int {
        dm.query(DownloadManager.Query().setFilterById(id)).use { c ->
            if (c.moveToFirst()) return c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        }
        return -1
    }

    fun hasDownloaded(): Boolean {
        val id = prefs.getLong("dl", -1)
        return id >= 0 && statusOf(id) == DownloadManager.STATUS_SUCCESSFUL
    }

    private fun isApk(id: Long): Boolean = try {
        ParcelFileDescriptor.AutoCloseInputStream(dm.openDownloadedFile(id)).use { s ->
            s.read() == 'P'.code && s.read() == 'K'.code
        }
    } catch (e: Exception) {
        false
    }

    /** Unduh APK lewat DownloadManager sistem. Dipanggil dari thread latar. */
    fun download(url: String, onProgress: (Long, Long) -> Unit): JSONObject {
        if (!url.startsWith(DOWNLOAD_PREFIX)) return fail("bad_url", "Alamat unduhan tidak diizinkan.")
        cancelled = false
        val old = prefs.getLong("dl", -1)
        if (old >= 0) try { dm.remove(old) } catch (e: Exception) {}
        prefs.edit().remove("dl").apply()
        val id = try {
            dm.enqueue(
                DownloadManager.Request(Uri.parse(url))
                    .setTitle("TAQTI' pembaruan")
                    .setDescription("Ketuk untuk memasang")
                    .setMimeType(APK_MIME)
                    .addRequestHeader("User-Agent", "TAQTI-updater/${BuildConfig.VERSION_NAME}")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, APK_NAME)
            )
        } catch (e: Exception) {
            return fail("error", "Unduhan tidak bisa dimulai: ${e.message ?: e.javaClass.simpleName}")
        }
        prefs.edit().putLong("dl", id).apply()
        while (true) {
            if (cancelled) {
                try { dm.remove(id) } catch (e: Exception) {}
                prefs.edit().remove("dl").apply()
                return fail("cancelled", "Unduhan dibatalkan.")
            }
            dm.query(DownloadManager.Query().setFilterById(id)).use { c ->
                if (!c.moveToFirst()) return fail("error", "Unduhan dibatalkan dari luar aplikasi.")
                val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                onProgress(done, total)
                when (st) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        if (!isApk(id)) {
                            try { dm.remove(id) } catch (e: Exception) {}
                            prefs.edit().remove("dl").apply()
                            return fail("bad_file", "Berkas yang diunduh bukan APK yang valid.")
                        }
                        return JSONObject().put("ok", true).put("size", done)
                    }
                    DownloadManager.STATUS_FAILED -> {
                        val why = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        prefs.edit().remove("dl").apply()
                        return fail(
                            "error",
                            if (why == DownloadManager.ERROR_INSUFFICIENT_SPACE) "Ruang penyimpanan tidak cukup."
                            else "Unduhan gagal (kode $why). Periksa koneksi lalu coba lagi."
                        )
                    }
                }
            }
            Thread.sleep(250)
        }
    }

    /** Buka daftar Unduhan sistem; dari sana pengguna mengetuk APK untuk memasang. Harus dari thread utama. */
    fun install(): JSONObject {
        if (!hasDownloaded()) return fail("missing", "Berkas pembaruan belum diunduh.")
        ctx.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return JSONObject().put("ok", true)
    }
}
