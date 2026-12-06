plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Keystore release persisten dibaca dari variabel lingkungan bila ada
// (di-set oleh CI dari GitHub Secrets RELEASE_KEYSTORE dkk). Bila tidak
// ada — mis. di fork/PR eksternal — release APK memakai debug key agar
// build tetap jalan.
val persistentStoreFile = System.getenv("GT30PRO_RELEASE_STORE_FILE")?.takeIf { it.isNotBlank() && java.io.File(it).exists() }

android {
    namespace = "com.gt30pro.launcher"
    compileSdk = 35

    signingConfigs {
        if (persistentStoreFile != null) {
            create("releasePersistent") {
                storeFile = file(persistentStoreFile)
                storeType = if (persistentStoreFile.endsWith(".p12", ignoreCase = true)) "pkcs12" else "jks"
                storePassword = System.getenv("GT30PRO_RELEASE_STORE_PASSWORD")
                    ?: throw GradleException("GT30PRO_RELEASE_STORE_PASSWORD belum diset (CI harus men-set dari secrets)")
                keyAlias = System.getenv("GT30PRO_RELEASE_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "gt30prolauncher"
                keyPassword = System.getenv("GT30PRO_RELEASE_KEY_PASSWORD")?.takeIf { it.isNotBlank() }
                    ?: throw GradleException("GT30PRO_RELEASE_KEY_PASSWORD belum diset (CI harus men-set dari secrets)")
            }
        }
    }

    defaultConfig {
        applicationId = "com.gt30pro.launcher"
        minSdk = 28
        targetSdk = 35
        versionCode = 39
        versionName = "1.37"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Key persisten dari secrets CI bila tersedia; fallback debug
            // (bukan untuk Play Store). Update mulus antar-versi hanya
            // jika ditandatangani key yang SAMA terus-menerus.
            signingConfig = signingConfigs.findByName("releasePersistent")
                ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Intentionally empty: platform Android APIs only, no third-party libraries.
}
