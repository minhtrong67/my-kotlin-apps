@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape

/**
 * Hình khối của Material 3 Expressive (MaterialShapes) dùng cho huy hiệu icon và hình trang trí.
 * Ở Material3 1.5.0, `toShape()` là hàm @Composable nên các hình này chỉ đọc được trong ngữ cảnh composable
 * (bản thân `toShape()` đã `remember` bên trong nên không cần bọc thêm).
 */
val CookieShape: Shape
    @Composable get() = MaterialShapes.Cookie9Sided.toShape()

val SunnyShape: Shape
    @Composable get() = MaterialShapes.Sunny.toShape()

val Cookie12Shape: Shape
    @Composable get() = MaterialShapes.Cookie12Sided.toShape()

val CloverShape: Shape
    @Composable get() = MaterialShapes.Clover4Leaf.toShape()
