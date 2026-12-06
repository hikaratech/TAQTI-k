# Cara mendapatkan APK TAQTI'

## Lewat GitHub (tanpa Android Studio)
1. Buat repositori baru di GitHub (boleh private), lalu unggah seluruh isi folder ini, termasuk folder `.github`.
2. Buka tab **Actions**, pilih **Build APK**, klik **Run workflow**.
3. Setelah selesai (sekitar 10 sampai 20 menit), buka run tersebut dan unduh artifact **TAQTI-debug-apk**. Di dalamnya ada file `.apk`.
4. Salin ke HP, izinkan pemasangan dari sumber tidak dikenal, lalu pasang.

## Lewat Android Studio
1. Open folder ini, tunggu Gradle sync.
2. Buat file `.env` dari `.env.example`.
3. Hapus baris `signingConfig = signingConfigs.getByName("debugConfig")` di `app/build.gradle.kts`, atau buat `debug.keystore` dengan perintah keytool pada `.github/workflows/build-apk.yml`.
4. Menu Build > Build APK(s). Hasil ada di `app/build/outputs/apk/debug/`.

## Catatan
- APK debug ditandatangani dengan kunci debug baru. Login Google lewat Firebase baru berfungsi jika SHA-1 kunci itu didaftarkan di proyek Firebase.
- Fitur harakat AI dan sinkronisasi memakai proyek Firebase milik Anda (`app/google-services.json`).
