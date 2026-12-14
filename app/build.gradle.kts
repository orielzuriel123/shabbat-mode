plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.shabbatmode.watch"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.shabbatmode.watch"
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.10.1")

    // Jetpack Compose for Wear OS (Material 3 + Foundation)
    implementation("androidx.wear.compose:compose-material3:1.7.2")
    implementation("androidx.wear.compose:compose-foundation:1.7.2")
    implementation("androidx.wear.compose:compose-navigation:1.7.2")
    implementation("androidx.wear.compose:compose-ui-tooling:1.7.2")

    // Wear OS core library (AmbientLifecycleObserver for Always-On Display)
    implementation("androidx.wear:wear:1.4.0")

    // KosherJava Zmanim & Jewish Calendar (offline)
    implementation("com.kosherjava:zmanim:3.1.0")

    // Location (used ONLY on demand before Shabbat)
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Local preferences storage
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
