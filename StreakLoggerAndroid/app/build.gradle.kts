import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Bảo mật khóa Firebase: giữ giá trị trong .env (không commit). Nếu chưa có app/google-services.json,
// sinh nó từ ../.env trước khi plugin google-services chạy.
val googleServicesFile = file("google-services.json")
val envFile = rootProject.file(".env")
if (!googleServicesFile.exists() && envFile.exists()) {
    val env = envFile.readLines().map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
        .associate { it.substringBefore("=").trim() to it.substringAfter("=").trim().trim('"') }
    fun req(key: String) = env[key]?.takeIf { it.isNotEmpty() } ?: error("Thiếu $key trong .env")
    googleServicesFile.writeText(
        """
        {
          "project_info": {
            "project_number": "${req("FIREBASE_PROJECT_NUMBER")}",
            "project_id": "${req("FIREBASE_PROJECT_ID")}",
            "storage_bucket": "${req("FIREBASE_STORAGE_BUCKET")}"
          },
          "client": [{
            "client_info": {
              "mobilesdk_app_id": "${req("FIREBASE_ANDROID_APP_ID")}",
              "android_client_info": { "package_name": "com.minhtrong67.streaklogger" }
            },
            "oauth_client": [{ "client_id": "${req("FIREBASE_WEB_CLIENT_ID")}", "client_type": 3 }],
            "api_key": [{ "current_key": "${req("FIREBASE_API_KEY")}" }],
            "services": { "appinvite_service": { "other_platform_oauth_client": [{ "client_id": "${req("FIREBASE_WEB_CLIENT_ID")}", "client_type": 3 }] } }
          }],
          "configuration_version": "1"
        }
        """.trimIndent(),
    )
}

// Ký bản release: nếu có keystore.properties (không commit) thì ký bằng keystore riêng của bạn;
// nếu chưa có thì ký bằng debug keystore để APK luôn cài được lên điện thoại (dùng cho thử nghiệm cá nhân).
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKeystore = keystoreProps.getProperty("storeFile") != null

android {
    namespace = "com.minhtrong67.streaklogger"
    // Compose 1.12 yêu cầu compileSdk 37 (AGP tối thiểu 9.1.1).
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.minhtrong67.streaklogger"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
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
    }

    // Chỉ giữ ngôn ngữ app hỗ trợ để APK gọn hơn.
    androidResources {
        localeFilters += listOf("en", "vi")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.firebase.bom))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.google.googleid)

    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
