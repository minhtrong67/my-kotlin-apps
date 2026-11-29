package com.minhtrong67.streaklogger.core

import java.time.Instant

/** Một mục nhật ký streak. Ngày dạng yyyy-MM-dd, giờ dạng HH:mm (giống bản web và Firestore Rules). */
data class StreakPost(
    val id: String,
    val duration: String,
    val postDate: String,
    val postTime: String,
    val description: String?,
)

/** Dữ liệu một nhật ký đã được làm sạch, sẵn sàng ghi vào Firestore. */
data class PostInput(
    val duration: String,
    val postDate: String,
    val postTime: String,
    val description: String?,
)

/** Mốc thời gian duy nhất của người dùng (users/{uid}/timeStreaks/current). */
data class TimeStreak(
    val title: String,
    val startAt: Instant,
    val note: String?,
)

data class TimeStreakInput(
    val title: String,
    val startAt: Instant,
    val note: String?,
)

/** Buổi trong ngày: sáng 05:00-10:59, trưa 11:00-13:59, chiều 14:00-17:59, tối 18:00-04:59. */
enum class Period { MORNING, NOON, AFTERNOON, EVENING }
