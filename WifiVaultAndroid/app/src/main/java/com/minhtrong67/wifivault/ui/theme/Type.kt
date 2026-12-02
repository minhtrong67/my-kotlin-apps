package com.minhtrong67.wifivault.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Base = Typography()

/**
 * Dùng FONT HỆ THỐNG của thiết bị (FontFamily.Default) cho mọi kiểu chữ.
 * Material3 mặc định dùng FontFamily.SansSerif (Roboto) nên sẽ không theo font người dùng chọn trong Cài đặt máy.
 */
private fun TextStyle.sys(weight: FontWeight? = null): TextStyle =
    copy(fontFamily = FontFamily.Default, fontWeight = weight ?: fontWeight)

val AppTypography = Base.copy(
    displayLarge = Base.displayLarge.sys(),
    displayMedium = Base.displayMedium.sys(FontWeight.Bold),
    displaySmall = Base.displaySmall.sys(FontWeight.Bold),
    headlineLarge = Base.headlineLarge.sys(FontWeight.SemiBold),
    headlineMedium = Base.headlineMedium.sys(FontWeight.SemiBold),
    headlineSmall = Base.headlineSmall.sys(FontWeight.SemiBold),
    titleLarge = Base.titleLarge.sys(FontWeight.SemiBold),
    titleMedium = Base.titleMedium.sys(FontWeight.SemiBold),
    titleSmall = Base.titleSmall.sys(),
    bodyLarge = Base.bodyLarge.sys(),
    bodyMedium = Base.bodyMedium.sys(),
    bodySmall = Base.bodySmall.sys(),
    labelLarge = Base.labelLarge.sys(),
    labelMedium = Base.labelMedium.sys(),
    labelSmall = Base.labelSmall.sys(),
    displayLargeEmphasized = Base.displayLargeEmphasized.sys(),
    displayMediumEmphasized = Base.displayMediumEmphasized.sys(),
    displaySmallEmphasized = Base.displaySmallEmphasized.sys(),
    headlineLargeEmphasized = Base.headlineLargeEmphasized.sys(),
    headlineMediumEmphasized = Base.headlineMediumEmphasized.sys(),
    headlineSmallEmphasized = Base.headlineSmallEmphasized.sys(),
    titleLargeEmphasized = Base.titleLargeEmphasized.sys(),
    titleMediumEmphasized = Base.titleMediumEmphasized.sys(),
    titleSmallEmphasized = Base.titleSmallEmphasized.sys(),
    bodyLargeEmphasized = Base.bodyLargeEmphasized.sys(),
    bodyMediumEmphasized = Base.bodyMediumEmphasized.sys(),
    bodySmallEmphasized = Base.bodySmallEmphasized.sys(),
    labelLargeEmphasized = Base.labelLargeEmphasized.sys(),
    labelMediumEmphasized = Base.labelMediumEmphasized.sys(),
    labelSmallEmphasized = Base.labelSmallEmphasized.sys(),
)

/** Góc bo lớn, mềm — đặc trưng của Material 3 Expressive */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
