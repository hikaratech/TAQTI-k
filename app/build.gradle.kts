plugins {
  alias(libs.plugins.android.application)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.taqti.kmpzqx"
    minSdk = 24
    targetSdk = 36
    // Di CI, nomor build GitHub Actions menjadi versionCode sehingga tiap build lebih baru dari sebelumnya
    // (dipakai fitur Periksa pembaruan). Di mesin lokal tetap 1.
    val ciRun = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
    versionCode = ciRun ?: 1
    versionName = if (ciRun != null) "1.$ciRun" else "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // ID klien OAuth (tipe Web) untuk tautan akun Google. Dibaca dari environment variable atau
    // gradle.properties, tidak pernah ditulis di kode. Kosong = fitur tautan akun mati.
    val googleWebClientId = (System.getenv("GOOGLE_WEB_CLIENT_ID") ?: (project.findProperty("GOOGLE_WEB_CLIENT_ID") as String?) ?: "").trim()
    require(Regex("[0-9A-Za-z._-]*").matches(googleWebClientId)) { "GOOGLE_WEB_CLIENT_ID berisi karakter tidak valid" }
    buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      // Memakai kunci rilis dari GitHub Secrets bila tersedia; jika tidak, kunci yang sama dengan build
      // sebelumnya agar pembaruan di atas aplikasi yang sudah terpasang tetap bisa.
      signingConfig = if (System.getenv("STORE_PASSWORD") != null) signingConfigs.getByName("release")
        else signingConfigs.getByName("debugConfig")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    buildConfig = true
  }
  lint {
    checkReleaseBuilds = false
    abortOnError = false
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

dependencies {
  implementation("androidx.activity:activity-ktx:1.10.1")
  implementation(libs.androidx.core.ktx)
  implementation("androidx.webkit:webkit:1.12.1")
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  testImplementation(libs.junit)
}
