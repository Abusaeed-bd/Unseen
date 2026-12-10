plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.abusaeedbd.unseen"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.abusaeedbd.unseen"
        minSdk = 29 // Android 10: needed to see which app made each request
        targetSdk = 35
        versionCode = 18
        versionName = "0.7.0"
    }

    // Release signing comes from environment variables (GitHub Secrets on the release
    // workflow), so the key never lives in the repository.
    val releaseKeystore = System.getenv("UNSEEN_KEYSTORE")
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("UNSEEN_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UNSEEN_KEY_ALIAS")
                keyPassword = System.getenv("UNSEEN_KEY_PASSWORD")
            }
        }
    }

    // Two editions from one code base:
    //  full: GitHub Releases / F-Droid, everything including ad blocking.
    //  play: for Google Play, whose rules don't allow blocking other apps' ads. Trackers,
    //        scam protection and every safety tool stay; ad blocking is left out.
    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
            isDefault = true
            buildConfigField("boolean", "AD_BLOCKING", "true")
        }
        create("play") {
            dimension = "edition"
            versionNameSuffix = "-play"
            buildConfigField("boolean", "AD_BLOCKING", "false")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (releaseKeystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // Frosted-glass blur behind the tab bar (Apache-2.0). 1.1.1 matches Compose 1.7 + Kotlin 2.0.21.
    implementation("dev.chrisbanes.haze:haze:1.1.1")
    // QR scanning for "Check a link" (Apache-2.0); only the camera preview, no network.
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    testImplementation("junit:junit:4.13.2")
}
