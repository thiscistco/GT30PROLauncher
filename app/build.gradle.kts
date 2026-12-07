plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gt30pro.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gt30pro.launcher"
        minSdk = 28
        targetSdk = 35
        versionCode = 107
        versionName = "1.105"
    }

    // Kunci rilis tetap dari secret repo (LAUNCHER_KEYSTORE_B64 dkk) bila tersedia,
    // agar update bisa langsung dipasang di atas versi lama. Bila tidak ada (fork/CI lain),
    // fallback ke debug key seperti biasa.
    val keystorePath = System.getenv("LAUNCHER_KEYSTORE_PATH")
    if (!keystorePath.isNullOrBlank()) {
        signingConfigs {
            create("launcher") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("LAUNCHER_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LAUNCHER_KEY_ALIAS")
                keyPassword = System.getenv("LAUNCHER_KEY_PASSWORD")
                storeType = "JKS"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Ditandatangani kunci tetap repo bila LAUNCHER_KEYSTORE_* disediakan CI;
            // kalau tidak, fallback ke debug key (bukan untuk Play Store).
            signingConfig = if (!keystorePath.isNullOrBlank()) signingConfigs.getByName("launcher") else signingConfigs.getByName("debug")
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
