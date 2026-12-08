<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/1507a234-d950-4c24-a487-0a1c7006704d

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Remove this line from the app's `build.gradle.kts` file: `signingConfig = signingConfigs.getByName("debugConfig")`
6. Run the app on an emulator or physical device
7. If you have already published your app in AI Studio, please [request upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.


## Rilis bertanda tangan sendiri (disarankan)
1. `keytool -genkeypair -keystore taqti-release.jks -storetype PKCS12 -alias upload -keyalg RSA -keysize 2048 -validity 10950`
2. Simpan jks dan sandinya di tempat aman (hilang = tidak bisa memperbarui aplikasi).
3. GitHub: Settings > Secrets and variables > Actions > Secrets: `RELEASE_KEYSTORE_B64` (`base64 -w0 taqti-release.jks`), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`.
4. Build berikutnya otomatis memakai kunci itu. Pasang ulang sekali (tanda tangan berbeda).

## Tautan akun Google (opsional)
1. Google Cloud Console > APIs & Services > Credentials (proyek apa pun) > Create credentials > OAuth client ID.
2. Buat klien **Android**: package `com.aistudio.taqti.kmpzqx` + SHA-1 kunci yang menandatangani APK.
3. Buat klien **Web application**; salin Client ID-nya.
4. GitHub: Settings > Secrets and variables > Actions > **Variables**: `GOOGLE_WEB_CLIENT_ID` = Client ID Web tadi. Build berikutnya mengaktifkan tombol di Pengaturan.
