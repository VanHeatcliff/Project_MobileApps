plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.example.mobileapp"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.mobileapp"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // Base URL backend Ktor. Default 127.0.0.1 + adb reverse otomatis (jalan di HP fisik & Emulator di Wi-Fi mana pun).
        val apiBaseUrl = project.findProperty("API_BASE_URL")?.toString() ?: "http://127.0.0.1:8080/"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")

        // Web Client ID OAuth 2.0 dari Google Cloud Console (harus SAMA dengan GOOGLE_CLIENT_ID di backend/.env).
        val googleWebClientId = project.findProperty("GOOGLE_WEB_CLIENT_ID")?.toString() ?: ""
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")

        // Gemini API key TIDAK disimpan di Android — lihat backend/.env (GEMINI_API_KEY).
        val llmApiKey = project.findProperty("LLM_API_KEY")?.toString() ?: ""
        buildConfigField("String", "LLM_API_KEY", "\"$llmApiKey\"")
        buildConfigField("String", "LLM_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.graphics.path)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.mlkit.text.recognition)

    implementation(libs.coil.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.google.id)

    testImplementation(libs.junit)
}

// Otomatis jalankan `adb reverse tcp:8080 tcp:8080` untuk semua device/emulator yang tersambung
// setiap kali tombol Run (assembleDebug / installDebug) dijalankan di Android Studio.
val setupAdbReverse by tasks.registering {
    doLast {
        val adbFile = File(android.sdkDirectory, "platform-tools/adb" + if (System.getProperty("os.name").lowercase().contains("win")) ".exe" else "")
        if (!adbFile.exists()) return@doLast
        runCatching {
            val proc = ProcessBuilder(adbFile.absolutePath, "devices").redirectErrorStream(true).start()
            val lines = proc.inputStream.bufferedReader().readLines()
            proc.waitFor()
            lines.drop(1).map { it.trim() }.filter { it.endsWith("\tdevice") || it.contains(" device") }.forEach { line ->
                val serial = line.split(Regex("\\s+")).firstOrNull() ?: return@forEach
                ProcessBuilder(adbFile.absolutePath, "-s", serial, "reverse", "tcp:8080", "tcp:8080")
                    .redirectErrorStream(true).start().waitFor()
            }
        }
    }
}

tasks.configureEach {
    if (name == "preDebugBuild" || name == "installDebug") {
        finalizedBy(setupAdbReverse)
    }
}

