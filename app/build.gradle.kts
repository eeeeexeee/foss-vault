import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun resolveConfig(key: String): String {
    val fromEnv = System.getenv(key)?.trim().orEmpty()
    if (fromEnv.isNotEmpty()) return fromEnv
    val fromProp = (project.findProperty(key) as? String)?.trim().orEmpty()
    if (fromProp.isNotEmpty()) return fromProp
    return localProps.getProperty(key)?.trim().orEmpty()
}

fun escapeBuildConfig(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "dev.fossvault.app"
    compileSdk = 35

    val ciVersionCode = (project.findProperty("versionCode") as? String)?.toIntOrNull() ?: 1
    val ciVersionName = (project.findProperty("versionName") as? String)?.takeIf { it.isNotBlank() } ?: "2.4.0"

    defaultConfig {
        applicationId = "dev.fossvault.app"
        minSdk = 26
        targetSdk = 35
        versionCode = ciVersionCode
        versionName = ciVersionName

        // Cloud Sync Firebase config injected via env vars / GitHub Secrets / local.properties (never hardcoded in source)
        buildConfigField("String", "FIREBASE_PROJECT_ID", escapeBuildConfig(resolveConfig("FIREBASE_PROJECT_ID")))
        buildConfigField("String", "FIREBASE_API_KEY", escapeBuildConfig(resolveConfig("FIREBASE_API_KEY")))
        buildConfigField("String", "FIREBASE_AUTH_DOMAIN", escapeBuildConfig(resolveConfig("FIREBASE_AUTH_DOMAIN")))
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", escapeBuildConfig(resolveConfig("FIREBASE_STORAGE_BUCKET")))
        buildConfigField("String", "FIREBASE_MESSAGING_SENDER_ID", escapeBuildConfig(resolveConfig("FIREBASE_MESSAGING_SENDER_ID")))
        buildConfigField("String", "FIREBASE_APP_ID", escapeBuildConfig(resolveConfig("FIREBASE_APP_ID")))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        getByName("debug") {
            val persistentKeystore = rootProject.file("debug.keystore")
            if (persistentKeystore.exists()) {
                storeFile = persistentKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Compose UI & Material 3
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Room local DB (offline-first)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Networking & JSON Serialization
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")

    // Firebase Auth & Firestore (initialized programmatically via BuildConfig; offline persistence enabled)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Image loading (with local disk & memory caching configured in FossVaultApp)
    implementation("io.coil-kt:coil-compose:2.7.0")
}
