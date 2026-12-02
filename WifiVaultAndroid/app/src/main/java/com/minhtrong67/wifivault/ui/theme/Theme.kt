package com.minhtrong67.wifivault.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import com.minhtrong67.wifivault.data.AppSettings
import com.minhtrong67.wifivault.data.ThemeMode

@Composable
fun resolveDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WifiVaultTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = resolveDarkTheme(settings.themeMode)
    val context = LocalContext.current
    val seed = ThemeSeeds[settings.seedIndex.coerceIn(0, ThemeSeeds.lastIndex)].color

    // Bảng màu Expressive sinh từ màu hạt. Luôn gọi để thứ tự composable ổn định, chỉ dùng khi cần.
    val seeded = rememberDynamicColorScheme(seedColor = seed, isDark = dark, style = PaletteStyle.Expressive)
    val target = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        settings.seedIndex == 0 -> if (dark) DefaultDarkScheme else DefaultLightScheme
        else -> seeded
    }

    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * settings.textSize.scale)) {
        MaterialExpressiveTheme(
            colorScheme = target.animated(),
            motionScheme = MotionScheme.expressive(), // lò xo "nảy" mềm cho mọi chuyển động của component
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}

/** Chuyển màu mượt khi đổi chế độ sáng/tối hoặc màu chủ đề */
@Composable
private fun ColorScheme.animated(): ColorScheme {
    val spec = tween<Color>(durationMillis = 420)
    @Composable
    fun a(c: Color) = animateColorAsState(c, spec, label = "scheme").value
    return copy(
        primary = a(primary), onPrimary = a(onPrimary),
        primaryContainer = a(primaryContainer), onPrimaryContainer = a(onPrimaryContainer),
        inversePrimary = a(inversePrimary),
        secondary = a(secondary), onSecondary = a(onSecondary),
        secondaryContainer = a(secondaryContainer), onSecondaryContainer = a(onSecondaryContainer),
        tertiary = a(tertiary), onTertiary = a(onTertiary),
        tertiaryContainer = a(tertiaryContainer), onTertiaryContainer = a(onTertiaryContainer),
        background = a(background), onBackground = a(onBackground),
        surface = a(surface), onSurface = a(onSurface),
        surfaceVariant = a(surfaceVariant), onSurfaceVariant = a(onSurfaceVariant),
        surfaceTint = a(surfaceTint),
        inverseSurface = a(inverseSurface), inverseOnSurface = a(inverseOnSurface),
        error = a(error), onError = a(onError),
        errorContainer = a(errorContainer), onErrorContainer = a(onErrorContainer),
        outline = a(outline), outlineVariant = a(outlineVariant),
        surfaceBright = a(surfaceBright), surfaceDim = a(surfaceDim),
        surfaceContainer = a(surfaceContainer), surfaceContainerHigh = a(surfaceContainerHigh),
        surfaceContainerHighest = a(surfaceContainerHighest),
        surfaceContainerLow = a(surfaceContainerLow), surfaceContainerLowest = a(surfaceContainerLowest),
    )
}
