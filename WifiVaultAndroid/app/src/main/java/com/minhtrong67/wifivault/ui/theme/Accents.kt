package com.minhtrong67.wifivault.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.minhtrong67.wifivault.R

/** Màu phân loại cho danh mục (giống bản web): mỗi danh mục một màu, dùng cho thẻ, nhãn và biểu đồ */
val Accents: List<Color> = listOf(
    0xFF2196F3, 0xFF4CAF50, 0xFFFF9800, 0xFF9C27B0, 0xFFF44336,
    0xFF00BCD4, 0xFFFF5722, 0xFFE91E63, 0xFF009688, 0xFF8BC34A,
).map { Color(it) }

@Immutable
data class AccentColors(val base: Color, val chipBg: Color, val chipFg: Color, val tileBg: Color, val tileFg: Color)

/** Nhãn/ô màu được pha với màu nền & chữ của theme nên luôn đủ tương phản ở cả chế độ sáng và tối */
@Composable
fun rememberAccent(index: Int): AccentColors {
    val s = MaterialTheme.colorScheme
    return remember(index, s.surface, s.onSurface) {
        val base = Accents[index % Accents.size]
        AccentColors(
            base = base,
            chipBg = lerp(s.surface, base, 0.20f),
            chipFg = lerp(s.onSurface, base, 0.60f),
            tileBg = lerp(s.surface, base, 0.22f),
            tileFg = lerp(s.onSurface, base, 0.62f),
        )
    }
}

class ThemeSeed(@StringRes val name: Int, val color: Color)

/** 12 màu chủ đề người dùng có thể chọn (blue là mặc định) */
val ThemeSeeds = listOf(
    ThemeSeed(R.string.color_blue, Color(0xFF1A73E8)),
    ThemeSeed(R.string.color_light_blue, Color(0xFF039BE5)),
    ThemeSeed(R.string.color_cyan, Color(0xFF12B5CB)),
    ThemeSeed(R.string.color_teal, Color(0xFF009688)),
    ThemeSeed(R.string.color_green, Color(0xFF1E8E3E)),
    ThemeSeed(R.string.color_lime, Color(0xFF8BA800)),
    ThemeSeed(R.string.color_amber, Color(0xFFF9AB00)),
    ThemeSeed(R.string.color_orange, Color(0xFFE8710A)),
    ThemeSeed(R.string.color_red, Color(0xFFD93025)),
    ThemeSeed(R.string.color_pink, Color(0xFFD01884)),
    ThemeSeed(R.string.color_purple, Color(0xFF9334E6)),
    ThemeSeed(R.string.color_indigo, Color(0xFF4F46E5)),
)
