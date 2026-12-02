import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Đọc cấu hình Firebase từ .env ở thư mục gốc (hoặc biến môi trường khi build trên CI).
// File .env nằm trong .gitignore nên khoá/ID không bị đẩy lên Git.
val dotenv: Map<String, String> = rootProject.file(".env").takeIf { it.exists() }?.readLines().orEmpty()
    .map { it.trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
    .associate { line ->
        line.substringBefore("=").trim() to line.substringAfter("=").trim().removeSurrounding("\"").removeSurrounding("'")
    }

fun envOrNull(key: String): String? = (dotenv[key] ?: System.getenv(key))?.takeIf { it.isNotBlank() }

fun env(key: String): String =
    (dotenv[key] ?: System.getenv(key))?.takeIf { it.isNotBlank() }
        ?: throw GradleException("Thiếu $key. Tạo file .env ở thư mục gốc (xem .env.example) hoặc đặt biến môi trường $key.")

android {
    namespace = "com.minhtrong67.wifivault"
    compileSdk = 37 // Compose 1.13 / Material3 1.5.0 yêu cầu compileSdk 37 (targetSdk giữ nguyên 36)

    defaultConfig {
        applicationId = "com.minhtrong67.wifivault"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        // Cấu hình Firebase lấy từ .env → BuildConfig (thay cho google-services.json)
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${env("FIREBASE_PROJECT_ID")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${env("FIREBASE_APP_ID")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${env("FIREBASE_API_KEY")}\"")
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", "\"${env("FIREBASE_STORAGE_BUCKET")}\"")
        buildConfigField("String", "FIREBASE_WEB_CLIENT_ID", "\"${env("FIREBASE_WEB_CLIENT_ID")}\"")
    }

    // Ký bản release để ra app-release.apk (không còn "unsigned").
    // - Có KEYSTORE_FILE trong .env  → ký bằng keystore riêng của bạn.
    // - Không có                     → ký bằng debug keystore (~/.android/debug.keystore), khớp SHA-1 `debug` đã đăng ký trong Firebase.
    val hasReleaseKeystore = envOrNull("KEYSTORE_FILE") != null
    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(env("KEYSTORE_FILE"))
                storePassword = env("KEYSTORE_PASSWORD")
                keyAlias = env("KEY_ALIAS")
                keyPassword = env("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (hasReleaseKeystore) "release" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

// Đặt tên APK: AGP 9 không còn applicationVariants/outputFileName nên sao chép APK đã ký sang tên mới.
// Kết quả: app/build/outputs/wifi-vault/<variant>/wifi-vault.apk (tự chạy sau assembleRelease / assembleDebug)
androidComponents {
    onVariants { variant ->
        val capName = variant.name.replaceFirstChar { it.uppercase() }
        val copyApk = tasks.register<Copy>("copy${capName}Apk") {
            from(variant.artifacts.get(SingleArtifact.APK))
            include("*.apk")
            into(layout.buildDirectory.dir("outputs/wifi-vault/${variant.name}"))
            rename { "wifi-vault.apk" }
        }
        tasks.matching { it.name == "assemble$capName" }.configureEach { finalizedBy(copyApk) }
    }
}

dependencies {
    // Compose + Material 3 (Expressive)
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.5.0") // Material 3 Expressive ổn định (1.4.x chưa có đủ API)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // AndroidX
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.datastore:datastore-preferences:1.1.7")

    // Firebase (Auth + Firestore) + đăng nhập Google qua Credential Manager
    implementation(platform("com.google.firebase:firebase-bom:34.4.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")

    // Sinh bảng màu Material 3 Expressive từ màu hạt (tương đương material-color-utilities ở bản web)
    implementation("com.materialkolor:material-kolor:4.1.0")
}
