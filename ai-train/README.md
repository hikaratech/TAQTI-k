# Model harakat bawaan

Model BiGRU kecil (2 lapis, 128 unit, sekitar 438 ribu parameter) yang memberi harakat per huruf.
Dilatih dari korpus hadis berharakat (paket npm `hadith-collections`) dan Al-Qur'an (Tanzil Uthmani, lewat `pyquran`).
Dijalankan langsung di dalam aplikasi lewat `web-src/tashkeel.js`, tanpa API dan tanpa internet.

Urutan: `prep.py` (siapkan data), `train.py <langkah> 128` (latih, bisa dilanjutkan dari `state.pkl`),
`export.py model_params.npz model.bin` (float16), lalu `web-src/build_apk_web.py` menyalin `model.bin` ke `app/src/main/assets/taqti/`.
`evalpoetry.js` mengukur akurasi pada syair contoh yang tidak ikut dilatih.
