# Langkah manual yang hanya bisa dikerjakan pemilik repo

Urutan disarankan. Estimasi total: sekitar 30 menit. Tanda ⚠ = penting sebelum langkah lain.

## 0. ⚠ Repo ini PUBLIK, bersihkan dulu riwayatnya
`git log` masih memuat `google-services.json` (API key Firebase + ID klien OAuth), `firebase_applet_config.xml`, dan `debug.keystore` (sandi `android`). Karena repo publik, semuanya bisa dibaca siapa pun.
1. Di PC/Termux: `pip install git-filter-repo`, lalu klon baru (`git clone https://github.com/hikaratech/TAQTI-k TAQTI-k-bersih`).
2. Jalankan:
   ```bash
   git filter-repo --invert-paths --path google-services.json --path app/google-services.json \
     --path app/src/main/res/values/firebase_applet_config.xml --path firebase.json --path firebase-blueprint.json
   git remote add origin https://github.com/hikaratech/TAQTI-k.git
   git push --force origin --all && git push --force origin --tags
   ```
   (Jangan hapus `debug.keystore` dari riwayat dulu; lihat langkah 3.)
3. Google Cloud Console (proyek `gen-lang-client-0997029326`) > APIs & Services > Credentials: buka API key Firebase lama, pilih **Restrict key** (Android apps + package + SHA-1) atau **Delete** bila proyek lama tidak dipakai.
4. Klon lama di perangkat lain harus di-clone ulang.

## 1. Kunci rilis sendiri (mengganti debug.keystore)
Berkas `TAQTI-release-key.jks` dan sandinya sudah diberikan di chat (alias `upload`).
1. Di PC/Termux: `base64 -w0 TAQTI-release-key.jks` (di HP tanpa base64, pakai Termux: `pkg install coreutils`).
2. GitHub > repo TAQTI-k > Settings > Secrets and variables > Actions > **Secrets** > New repository secret. Buat tiga:
   - `RELEASE_KEYSTORE_B64` = hasil base64 tadi
   - `RELEASE_STORE_PASSWORD` = sandi keystore
   - `RELEASE_KEY_PASSWORD` = sandi yang sama
3. Actions > Build APK > Run workflow. Log harus menulis "Memakai kunci rilis dari Secrets".
4. Hapus aplikasi TAQTI' lama dari HP lalu pasang APK baru (tanda tangan berbeda, tidak bisa menimpa).
5. Setelah yakin, hapus kunci lama dari pelacakan: `git rm --cached debug.keystore && git commit -m "Lepas debug.keystore" && git push`.
6. Simpan jks + sandi di dua tempat (manajer sandi dan penyimpanan cadangan). Hilang = aplikasi tidak bisa diperbarui lagi.
Sidik jari kunci rilis: SHA-1 `6A:D7:60:59:68:73:09:10:B1:1C:3E:98:4C:2A:92:10:62:E3:57:42`; SHA-256 `F6:43:42:58:17:FC:61:AA:36:CF:8B:FD:7B:8F:EE:8E:AE:B2:3A:AE:87:8C:D7:F9:1D:4A:3E:D0:C9:A6:1A:22`.
(Kunci debug lama: SHA-1 `83:48:7E:AA:FB:27:72:29:B7:DA:9F:BD:DC:1E:43:43:B4:1C:55:C8`.)

## 2. Tautan akun Google
1. console.cloud.google.com > pilih proyek (boleh `gen-lang-client-0997029326`).
2. APIs & Services > **OAuth consent screen**: isi nama aplikasi, email dukungan; User type External; tambahkan email Anda di **Test users** (selama status Testing, hanya akun ini yang bisa masuk).
3. Credentials > Create credentials > OAuth client ID > **Android**: Package name `com.aistudio.taqti.kmpzqx`, SHA-1 = sidik jari kunci yang menandatangani APK (kunci rilis dari langkah 1; buat satu klien per kunci bila dua-duanya dipakai).
4. Credentials > Create credentials > OAuth client ID > **Web application**; salin Client ID (berakhiran `.apps.googleusercontent.com`). Klien Web di proyek lama (`331466464169-po1jh5jdc09k9grn1dhuavv6hd4r0g91.apps.googleusercontent.com`) bisa dipakai kalau proyeknya milik Anda.
5. GitHub > Settings > Secrets and variables > Actions > **Variables** > New variable: `GOOGLE_WEB_CLIENT_ID` = Client ID Web.
6. Jalankan ulang workflow Build APK, pasang, lalu Pengaturan > Akun Google > Tautkan. Perlu akun Google terdaftar di HP dan Google Play services.
Catatan: ini hanya identitas tampilan; Generator tetap memakai kunci API Gemini.

## 3. Kunci API Gemini (untuk Generator)
1. Di aplikasi: Pengaturan > Generator syiʿr > **Dapatkan kunci**, masuk dengan akun Google di AI Studio, Create API key.
2. Salin kunci (diawali `AIza`), kembali ke aplikasi, ketuk **Tempel dari papan klip**. Kunci disimpan terenkripsi dan diuji otomatis.
3. Opsional: di Google Cloud Console batasi kunci itu ke "Generative Language API".

## 4. Play Protect dan verifikasi pengembang
Peringatan tidak bisa dihilangkan dari kode; ini langkah yang benar-benar mengurangi/menghilangkannya:
1. Pasang APK yang ditandatangani kunci rilis (langkah 1); jangan pakai kunci debug.
2. Android Developer Console (developer.android.com/developer-verification): daftar, verifikasi identitas, **daftarkan package `com.aistudio.taqti.kmpzqx` dengan SHA-256 kunci rilis**. Untuk hobi/pribadi pilih jalur distribusi terbatas (jumlah perangkat dibatasi). Aturan dan batas bisa berubah, baca halaman resminya.
3. Di HP saat memasang: Play Protect > "Tetap instal"; untuk tidak diganggu berulang: Play Store > profil > Play Protect > Pengaturan > matikan "Pindai aplikasi dengan Play Protect" hanya jika Anda memahami risikonya (tidak disarankan sebagai solusi permanen).
4. Opsional: ajukan peninjauan lewat Play Console bila Anda memiliki akun pengembang.

## 5. Pembaruan dalam aplikasi
Pemeriksa membaca rilis tanpa login, jadi repo harus **publik** (sekarang sudah) dan setiap build membuat rilis `build-N`. Setelah mengetuk Unduh pembaruan, buka daftar Unduhan lalu ketuk `TAQTI-update.apk` > Pasang. Jika Android meminta izin "pasang dari sumber ini", izinkan untuk Berkas/Unduhan.

## 6. Dependensi dan pemindaian
1. GitHub > Settings > Code security: aktifkan **Dependabot alerts** dan **Dependabot security updates** (`.github/dependabot.yml` sudah ada).
2. Rapikan `gradle/libs.versions.toml`: hapus entri yang tidak dipakai (okhttp, retrofit, room, camera, firebase, moshi, coil, dll.).
3. Pindai lokal: `./gradlew :app:dependencies` lalu `osv-scanner --lockfile=...` (atau Settings > Code security > Code scanning).
4. Opsional: aktifkan R8 (`isMinifyEnabled = true`) dengan aturan di `SECURITY_AUDIT.md` butir 10, lalu uji semua fitur di HP.

## 7. Latih ulang model harakat (jika ingin)
Data Al-Diwan tidak bisa diakses dari lingkungan saya. Kirim dataset syair berharakat (txt/csv), lalu model dilatih ulang lewat `ai-train/`.
