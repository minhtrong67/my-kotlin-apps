package com.minhtrong67.streaklogger

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.minhtrong67.streaklogger.data.AuthRepository
import com.minhtrong67.streaklogger.data.SettingsRepository

/** Dựng các kho dữ liệu dùng chung (không cần thư viện DI cho ứng dụng cỡ này). */
class AppContainer(app: Application) {
    val auth = AuthRepository()
    val settings = SettingsRepository(app)
    val db: FirebaseFirestore = FirebaseFirestore.getInstance()
}

class StreakLoggerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
