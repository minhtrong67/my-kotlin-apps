// AGP 9.x: Kotlin được tích hợp sẵn (built-in Kotlin) nên KHÔNG khai báo plugin org.jetbrains.kotlin.android nữa.
// Khai báo KGP 2.3.0 ở đây để dùng Kotlin mới hơn bản mặc định của AGP (2.2.10) — cần cho Compose 1.13.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.0")
    }
}

plugins {
    id("com.android.application") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.0" apply false
}
