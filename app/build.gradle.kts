import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// This app's own key, from the gitignored local.properties, so it never lives in tracked source.
val openRouterKey: String = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}.getProperty("openrouter.key")
    ?: throw GradleException("Set openrouter.key in ink-ai/local.properties before building Ink AI")

android {
    namespace = "com.kongeskog.inkai"
    compileSdk = 35
    buildToolsVersion = "34.0.0"
    defaultConfig {
        applicationId = "com.kongeskog.inkai"
        minSdk = 31
        targetSdk = 31 // the Kompakt runs Android 12
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "OPENROUTER_API_KEY", "\"$openRouterKey\"")
    }
    // The release key stays out of the repository: its location and passwords come from keystore.properties
    // (see keystore.properties.example). Without that file, release builds are signed with the debug key.
    val keystore = Properties().apply {
        rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }
    signingConfigs {
        create("local") {
            if (keystore.isEmpty) {
                initWith(getByName("debug"))
            } else {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            // R8 matters here: unminified Compose is noticeably slow on this hardware.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("local")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint { disable += "ExpiredTargetSdkVersion" }
}

dependencies {
    implementation("com.mudita:MMD:1.0.2")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material:material-icons-extended:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
