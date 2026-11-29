package com.minhtrong67.streaklogger.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.data.AppFont
import com.minhtrong67.streaklogger.data.AppSettings
import com.minhtrong67.streaklogger.data.MATERIAL_YOU_KEY
import com.minhtrong67.streaklogger.data.ThemeMode

/** Màu ngữ nghĩa (thành công, cảnh báo, thông tin), hòa theo màu chủ đề đang chọn như bản web. */
@Immutable
class SemanticColors(
    val success: Color, val onSuccess: Color, val successContainer: Color, val onSuccessContainer: Color,
    val warning: Color, val onWarning: Color, val warningContainer: Color, val onWarningContainer: Color,
    val info: Color, val onInfo: Color, val infoContainer: Color, val onInfoContainer: Color,
)

private val FallbackSemantic = SemanticColors(
    Color(0xFF2E7D32), Color.White, Color(0xFFB7F3B9), Color(0xFF002106),
    Color(0xFF7A5900), Color.White, Color(0xFFFFDEA0), Color(0xFF261A00),
    Color(0xFF00629D), Color.White, Color(0xFFCFE5FF), Color(0xFF001D33),
)

val LocalSemanticColors = staticCompositionLocalOf { FallbackSemantic }

object StreakTheme {
    val semantic: SemanticColors
        @Composable @ReadOnlyComposable get() = LocalSemanticColors.current
}

/** Bo góc lớn đặc trưng Material 3 Expressive: thẻ 24dp, hộp thoại và sheet 28dp. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
)

/** Chữ đậm hơn ở tiêu đề (tinh thần "emphasized" của Expressive) và áp font đã chọn cho mọi kiểu chữ. */
private fun buildTypography(font: AppFont): Typography {
    val family = if (font == AppFont.BE_VIETNAM_PRO) BeVietnamPro else FontFamily.Default
    val base = Typography()
    fun TextStyle.f(bold: Boolean = false) = copy(fontFamily = family, fontWeight = if (bold) FontWeight.Bold else fontWeight)
    return Typography(
        displayLarge = base.displayLarge.f(true), displayMedium = base.displayMedium.f(true), displaySmall = base.displaySmall.f(true),
        headlineLarge = base.headlineLarge.f(true), headlineMedium = base.headlineMedium.f(true), headlineSmall = base.headlineSmall.f(true),
        titleLarge = base.titleLarge.f(true), titleMedium = base.titleMedium.f(true), titleSmall = base.titleSmall.f(true),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(true), labelMedium = base.labelMedium.f(true), labelSmall = base.labelSmall.f(true),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StreakLoggerTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val useDynamic = settings.colorKey == MATERIAL_YOU_KEY && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val palette = remember(settings.colorKey) { SeedSchemes.get(if (settings.colorKey == MATERIAL_YOU_KEY) "violet" else settings.colorKey) }
    val colorScheme = when {
        useDynamic && dark -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        dark -> palette.dark
        else -> palette.light
    }
    val semantic = if (dark) palette.darkSemantic else palette.lightSemantic
    val typography = remember(settings.font) { buildTypography(settings.font) }

    // Đồng bộ màu biểu tượng thanh trạng thái/điều hướng với chế độ sáng/tối ĐANG CHỌN trong app (không chỉ theo hệ thống).
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    // Cỡ chữ nhỏ/vừa/lớn co giãn toàn bộ giao diện, tương tự bản web.
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * settings.textSize.scale),
        LocalSemanticColors provides semantic,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = typography,
            content = content,
        )
    }
}
