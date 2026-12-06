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
        versionCode = 46
        versionName = "1.44"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Ditandatangani debug key agar langsung bisa dipasang
            // (bukan untuk Play Store). Ganti ke upload key bila
            // rilis resmi ke Play Store nanti.
            signingConfig = signingConfigs.getByName("debug")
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
