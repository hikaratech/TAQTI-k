# Audit keamanan TAQTI'

Cakupan: aplikasi Android (Kotlin + WebView), antarmuka web di `web-src/`, workflow CI, dan isi riwayat git.
Fakta dasar: TAQTI' **tidak punya server dan tidak punya database**. Semua data (riwayat, pengaturan) ada di perangkat. Satu-satunya lalu lintas jaringan: GitHub Releases (pembaruan), Gemini (Generator), dan Credential Manager (tautan akun Google).

## Kategori yang tidak berlaku (tidak ada backend)

SQL/NoSQL injection, parameterized query, RLS, RBAC, IDOR, CSRF, autentikasi/otorisasi sisi server, rate limiting endpoint login/tulis, header HTTP (CSP server, CORS, X-Frame-Options, HSTS), debug mode server: **tidak ada permukaan serangannya** karena tidak ada kueri, sesi, atau endpoint milik proyek ini. Padanan yang relevan di sisi klien sudah dikerjakan di bawah (CSP pada halaman, blokir jaringan WebView, throttle Gemini, validasi input).
Jika suatu hari ada backend, aturan baku: kueri berparameter, validasi sesi/token dan peran di server pada setiap rute privat, RLS aktif pada tabel sensitif, rate limit pada login dan tulis, dan ID token Google **diverifikasi di server** (dengan nonce).

## Temuan, urut tingkat risiko

### Kritis
Tidak ada temuan.

### Tinggi
1. **Kunci penandatanganan ada di repo.** `debug.keystore` (sandi `android`, tertulis di `app/build.gradle.kts`) ikut ter-commit. Siapa pun yang punya akses repo bisa membuat APK yang diterima Android sebagai pembaruan TAQTI'.
   Perbaikan (workflow sudah mendukung): buat keystore rilis sendiri, simpan sebagai GitHub Secrets `RELEASE_KEYSTORE_B64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`; setelah build memakai kunci itu, `git rm --cached debug.keystore`. `.gitignore` kini memblokir `*.jks`, `*.keystore`, `.env`, `google-services.json`. **Status: menunggu Secrets diisi** (akses ke Secrets diblokir dari lingkungan kerja saya). Konsekuensi: kunci baru berarti aplikasi lama harus dihapus dan dipasang ulang sekali.
2. **Kunci API Gemini disimpan polos di localStorage dan ikut backup** (`allowBackup=true`). **Diperbaiki:** kunci disimpan lewat `SecureStore` (AES-256-GCM, kunci di Android Keystore), tidak pernah dikirim ke JavaScript setelah disimpan (native yang menambahkannya ke header `x-goog-api-key`), `allowBackup=false` dan aturan backup/transfer mengecualikan semuanya. Kunci lama di localStorage dimigrasi otomatis lalu dihapus.
3. **Pemasang mandiri (`REQUEST_INSTALL_PACKAGES` + FileProvider).** Izin ini memperluas permukaan serangan dan jadi ciri aplikasi "dropper" bagi Play Protect. **Diperbaiki:** izin dan FileProvider dihapus; APK diunduh lewat DownloadManager sistem dan dipasang oleh pemasang sistem. URL unduhan tetap dibatasi ke `github.com/hikaratech/TAQTI-k/releases/download/`, tag harus `build-N`, berkas diperiksa berawalan `PK`.

### Sedang
4. **WebView bisa memuat sumber luar dan jembatan `TaqtiNative` terekspos ke semua frame.** **Diperbaiki:** `shouldInterceptRequest` memblokir semua http(s) selain `appassets.androidplatform.net`; CSP `default-src 'none'` pada halaman aplikasi (tanpa `connect-src` ke internet); `mixedContentMode=NEVER_ALLOW`; zoom, jendela ganda, geolokasi, debugging WebView dimatikan; `network_security_config` melarang cleartext; `openUrl` hanya mengizinkan `aistudio.google.com/` dan `github.com/hikaratech/`; `setBg` divalidasi regex.
5. **Riwayat dari localStorage masuk ke `innerHTML`.** Semua nilai sudah lewat `esc()`, tetapi `esc()` tidak melepas tanda `'` dan `aria-pressed="${h.fav}"` tidak di-escape. **Diperbaiki:** `esc()` melepas `'`, `fav` dipaksa `true/false`, `v.key` di-escape.
6. **Berkas konfigurasi Firebase tertinggal di riwayat git** (`google-services.json`: API key Firebase dan ID klien OAuth untuk paket lama `com.aistudio.mizanarud.vqkmtx`; `firebase_applet_config.xml`: site key reCAPTCHA dan ID database). Ini bukan rahasia tingkat sandi, tetapi sebaiknya dibatasi. Perbaikan: di Google Cloud Console batasi API key ke paket+SHA-1 yang dipakai atau hapus bila proyek lama tidak dipakai; bersihkan riwayat:
   ```bash
   git filter-repo --invert-paths --path google-services.json --path app/google-services.json \
     --path app/src/main/res/values/firebase_applet_config.xml --path firebase.json --path firebase-blueprint.json
   git push --force origin main   # semua klon lama harus di-clone ulang
   ```
   Berkasnya sudah tidak ada di pohon kerja dan kini masuk `.gitignore`. **Repo ini publik, jadi riwayat itu terbaca siapa pun: kerjakan langkah di `MANUAL_SETUP.md` bagian 0 lebih dulu.**

### Rendah
7. **Panggilan Gemini tanpa pembatasan.** **Diperbaiki:** satu permintaan sekaligus, jeda minimal 600 ms, prompt maksimal 24.000 karakter, nama model divalidasi regex di JS dan native.
8. **Input tanpa batas panjang.** **Diperbaiki:** `maxLength` 20.000 (analisis) dan 4.000 (generator); analisis tetap dibatasi 40 bait.
9. **Dependensi.** Yang benar-benar dikompilasi: `androidx.activity:activity-ktx 1.10.1`, `androidx.core:core-ktx 1.18.0`, `androidx.webkit:webkit 1.12.1`, `androidx.credentials 1.5.0`, `googleid 1.1.1`; AGP 9.1.1, Kotlin 2.4.21. `gradle/libs.versions.toml` masih memuat banyak entri bekas templat yang tidak dipakai (okhttp 4.10.0, retrofit, room, camera, firebase, dll.). Tidak ikut ke APK, tetapi pemindai bisa menandainya: hapus entri yang tidak dipakai. Saya tidak bisa menjalankan pemindai CVE dari lingkungan ini, jadi **tidak ada klaim "bebas kerentanan"**; `.github/dependabot.yml` ditambahkan agar pembaruan keamanan Gradle dan Actions datang otomatis, dan `./gradlew :app:dependencies` + OSV-Scanner bisa dijalankan lokal.
10. **R8/minify mati** (`isMinifyEnabled=false`). Mengaktifkannya mempersulit rekayasa balik; bila diaktifkan tambahkan:
    ```
    -keepclassmembers class com.example.TaqtiWebActivity$Bridge { @android.webkit.JavascriptInterface <methods>; }
    ```
    Tidak saya aktifkan karena tidak bisa diuji di perangkat dari sini.

## Tautan akun Google
Memakai Credential Manager (Sign in with Google). Hanya `name` dan `email` untuk tampilan yang disimpan; ID token **tidak** disimpan atau dipakai. ID klien dibaca dari `GOOGLE_WEB_CLIENT_ID` (environment/gradle property/Variable Actions), tidak ditulis di kode, dan nilainya dibatasi `[0-9A-Za-z._-]`. Tautan ini adalah identitas saja: Gemini tetap memakai kunci API.

## Standar untuk perubahan berikutnya
Tanpa secret di kode; kueri selalu berparameter (bila ada DB); autentikasi dan otorisasi dicek di server sebelum memproses data; semua input divalidasi; tidak ada pintasan keamanan demi memudahkan uji.
