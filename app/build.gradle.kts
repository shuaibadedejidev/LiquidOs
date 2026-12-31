plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.liquidos"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.liquidos"
        minSdk = 33 // the edge-bending glass needs Android 13 or newer
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.1"
    }
    // Same key on every build, so a new APK installs over the old one
    signingConfigs {
        create("own") {
            storeFile = file("liquidos.p12"); storeType = "pkcs12"
            storePassword = "android"; keyAlias = "liquidos"; keyPassword = "android"
        }
    }
    buildTypes { release { signingConfig = signingConfigs.getByName("own") } }
    buildFeatures { compose = true }
    lint { checkReleaseBuilds = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
}
