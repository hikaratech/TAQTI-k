package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Periksa pembaruan dan pasang APK terbaru langsung dari dalam aplikasi.
 * Sumber rilis: GitHub Releases repositori [REPO] (tag `build-N`, N sama dengan versionCode).
 */
class UpdateManager(private val ctx: Context) {

    companion object {
        const val REPO = "hikaratech/TAQTI-k"
        private const val DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"
        private const val APK_NAME = "TAQTI-update.apk"
    }

    @Volatile
    var cancelled = false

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
            val n = Regex("(\\d+)$").find(tag)?.value?.toIntOrNull()
                ?: return fail("bad_tag", "Nama rilis tidak dikenali: $tag")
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
                .put("name", j.optString("name"))
                .put("notes", j.optString("body"))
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

    private fun apkFile(): File = File(File(ctx.cacheDir, "updates"), APK_NAME)

    fun hasDownloaded(): Boolean = apkFile().let { it.exists() && it.length() > 1_000_000 }

    /** Unduh APK ke cache aplikasi. Dipanggil dari thread latar. */
    fun download(url: String, onProgress: (Long, Long) -> Unit): JSONObject {
        if (!url.startsWith(DOWNLOAD_PREFIX)) return fail("bad_url", "Alamat unduhan tidak diizinkan.")
        cancelled = false
        val dir = File(ctx.cacheDir, "updates")
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val tmp = File(dir, "$APK_NAME.part")
        try {
            val c = open(url, "application/octet-stream")
            val status = c.responseCode
            if (status !in 200..299) return fail("http_$status", "Unduhan gagal: server menjawab $status.")
            val total = c.contentLengthLong
            var done = 0L
            var last = 0L
            c.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (cancelled) {
                            tmp.delete()
                            return fail("cancelled", "Unduhan dibatalkan.")
                        }
                        val r = input.read(buf)
                        if (r < 0) break
                        output.write(buf, 0, r)
                        done += r
                        val now = System.currentTimeMillis()
                        if (now - last > 120) {
                            last = now
                            onProgress(done, total)
                        }
                    }
                }
            }
            onProgress(done, total)
            if (total > 0 && done != total) {
                tmp.delete()
                return fail("incomplete", "Unduhan terputus sebelum selesai. Coba lagi.")
            }
            val head = ByteArray(2)
            tmp.inputStream().use { it.read(head) }
            if (head[0] != 'P'.code.toByte() || head[1] != 'K'.code.toByte()) {
                tmp.delete()
                return fail("bad_file", "Berkas yang diunduh bukan APK yang valid.")
            }
            val out = apkFile()
            if (!tmp.renameTo(out)) {
                tmp.copyTo(out, overwrite = true)
                tmp.delete()
            }
            return JSONObject().put("ok", true).put("size", out.length())
        } catch (e: java.net.UnknownHostException) {
            tmp.delete()
            return fail("offline", "Tidak ada koneksi internet.")
        } catch (e: Exception) {
            tmp.delete()
            return fail("error", "Unduhan gagal: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    /** Buka pemasang paket Android untuk APK yang sudah diunduh. Harus dipanggil dari thread utama. */
    fun install(): JSONObject {
        val f = apkFile()
        if (!f.exists()) return fail("missing", "Berkas pembaruan belum diunduh.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ctx.packageManager.canRequestPackageInstalls()) {
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            return fail(
                "need_permission",
                "Izinkan TAQTI' memasang aplikasi di layar yang terbuka, lalu kembali dan ketuk Pasang lagi."
            )
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return JSONObject().put("ok", true)
    }
}
