package com.expressive.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lớp bề rộng cửa sổ theo ngưỡng Material/Android chính thức: Compact < 600dp, Medium 600–839dp, Expanded ≥ 840dp.
 * Dựa trên bề rộng cửa sổ hiện tại (đúng cả khi chia đôi màn hình / gập), không đoán theo loại máy.
 * Khi nâng Material3 lên bản có `calculateWindowSizeClass` ổn định, có thể thay thế hàm này.
 */
enum class WidthClass { Compact, Medium, Expanded }

@Composable
fun rememberWidthClass(): WidthClass {
    val w = LocalConfiguration.current.screenWidthDp
    return when {
        w < 600 -> WidthClass.Compact
        w < 840 -> WidthClass.Medium
        else -> WidthClass.Expanded
    }
}

/** Giới hạn bề rộng nội dung để không kéo giãn bố cục điện thoại trên cửa sổ lớn. */
fun WidthClass.homeMaxWidth(): Dp = when (this) {
    WidthClass.Compact -> Dp.Unspecified
    WidthClass.Medium -> 560.dp
    WidthClass.Expanded -> 640.dp
}

fun WidthClass.drawerMaxWidth(): Dp = when (this) {
    WidthClass.Compact -> Dp.Unspecified
    WidthClass.Medium -> 840.dp
    WidthClass.Expanded -> 960.dp
}
