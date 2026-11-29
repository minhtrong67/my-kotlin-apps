// AGP 9 đã tích hợp sẵn Kotlin (không áp plugin kotlin-android). Chỉ nâng phiên bản KGP lên bản mới hơn mặc định của AGP
// để khớp với plugin Compose compiler.
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.0")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}
