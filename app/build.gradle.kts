plugins {
    id("com.android.application")
}

android {
    namespace = "com.retrooyun.baslatici"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.retrooyun.baslatici"
        minSdk = 24
        targetSdk = 36
        versionCode = 9
        versionName = "0.13"
        ndk { abiFilters += listOf("arm64-v8a") }
        // Kisisel deneme APK'si icin: -PproAcik=true ile derlenirse Pro satin almadan acik olur.
        // Play'e giden AAB hicbir zaman bununla derlenmez.
        // AdMob (deugsfidr hesabi, Retro Oyun). -PreklamTest=true ile Google test kimlikleri kullanilir.
        val reklamTest = (project.findProperty("reklamTest") ?: "false").toString() == "true"
        manifestPlaceholders["admobUygulama"] = if (reklamTest) "ca-app-pub-3940256099942544~3347511713" else "ca-app-pub-7686923702203972~7807050127"
        buildConfigField("String", "REKLAM_BANNER", if (reklamTest) "\"ca-app-pub-3940256099942544/9214589741\"" else "\"ca-app-pub-7686923702203972/1220305520\"")
        buildConfigField("String", "REKLAM_ODULLU", if (reklamTest) "\"ca-app-pub-3940256099942544/5224354917\"" else "\"ca-app-pub-7686923702203972/9470476420\"")
        buildConfigField("String", "REKLAM_ACILIS", if (reklamTest) "\"ca-app-pub-3940256099942544/9257395921\"" else "\"ca-app-pub-7686923702203972/9786279964\"")
        buildConfigField("boolean", "PRO_ACIK", (project.findProperty("proAcik") ?: "false").toString())
    }
    buildFeatures { buildConfig = true }

    // Oyun motorlari (.so) uygulama klasorune acilip dlopen ile yuklendigi icin eski paketleme sart.
    packaging {
        jniLibs { useLegacyPackaging = true }
    }

    // NOT: Bu depodaki ci/test-key.p12 sadece DENEME anahtaridir. Play Store icin kendi anahtarini kullan.
    signingConfigs {
        create("retro") {
            storeFile = file(System.getenv("RETRO_KS_PATH") ?: "retro.jks")
            storePassword = System.getenv("RETRO_KS_PASS") ?: ""
            keyAlias = "retro"
            keyPassword = System.getenv("RETRO_KS_PASS") ?: ""
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("retro") }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("retro")
        }
    }
    // WAD dosyalari zaten sikisik degil ama oyun verisi oldugu icin aapt'in dokunmamasi daha guvenli
    androidResources {
        noCompress += listOf("wad")
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.android.billingclient:billing:8.0.0")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
}
