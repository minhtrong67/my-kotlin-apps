package com.minhtrong67.streaklogger.data

/** Trạng thái tải dữ liệu realtime từ Firestore. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Data<T>(val value: T) : Load<T>
    data class Error(val message: String?) : Load<Nothing>
}
