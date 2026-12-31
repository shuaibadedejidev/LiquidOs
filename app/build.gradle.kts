plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.liquidos"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.liquidos"
        minSdk = 30
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.3"
    }
    // Same key on every build, so a new APK installs over the old one
    signingConfigs {
        create("own") {
            storeFile = file("liquidos.p12"); storeType = "pkcs12"
            storePassword = "android"; keyAlias = "liquidos"; keyPassword = "android"
        }
    }
    buildTypes { release { signingConfig = signingConfigs.getByName("own") } }
    lint { checkReleaseBuilds = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
