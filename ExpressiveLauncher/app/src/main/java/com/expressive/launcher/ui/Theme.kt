package com.expressive.launcher.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val base = Typography()

private val ExpressiveTypography = base.copy(
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
)

// Thang bo góc gần mặc định của M3 (4/8/12/16/28); không bo tròn tối đa mọi thành phần.
private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), // menu popup
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp), // focus ring, hàng cài đặt
    extraLarge = RoundedCornerShape(28.dp), // dock, glance, drawer, sheet
)

/**
 * Bảng màu dự phòng cho Android < 12 (không có dynamic color).
 * Hiện dùng baseline M3. Để có màu thương hiệu: tạo bằng Material Theme Builder, xuất mã Compose
 * (Color.kt/Theme.kt) rồi thay hai giá trị này bằng `lightColorScheme(...)` / `darkColorScheme(...)` đã sinh ra.
 */
private val FallbackLightColors = lightColorScheme()
private val FallbackDarkColors = darkColorScheme()

@Composable
fun ExpressiveTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> FallbackDarkColors
        else -> FallbackLightColors
    }
    MaterialTheme(colorScheme = scheme, typography = ExpressiveTypography, shapes = ExpressiveShapes, content = content)
}
