package com.minhtrong67.wifivault.data

import com.minhtrong67.wifivault.R
import java.text.Normalizer
import java.util.Locale

object Limits {
    const val NAME = 32
    const val PASS_MIN = 8
    const val PASS_MAX = 63
    const val NOTE = 200
    const val CATEGORY = 30
}

private val WHITESPACE = Regex("\\s+")
private val COMBINING_MARKS = Regex("[\\u0300-\\u036f]")
private val NON_SLUG = Regex("[^a-z0-9]+")

/** Bỏ khoảng trắng đầu/cuối và gộp khoảng trắng liên tiếp thành một */
fun clean(v: String?): String = (v ?: "").replace(WHITESPACE, " ").trim()

/** Mật khẩu: chỉ trim đầu/cuối (giữ nguyên ký tự bên trong) */
fun cleanPassword(v: String?): String = (v ?: "").trim()

fun normalizeWifi(w: WifiInput) = WifiInput(clean(w.name), cleanPassword(w.password), clean(w.category), clean(w.note))

data class WifiErrors(
    val name: Msg? = null,
    val password: Msg? = null,
    val category: Msg? = null,
    val note: Msg? = null,
) {
    val hasAny get() = name != null || password != null || category != null || note != null
}

fun validateWifi(w: WifiInput, categoryNames: List<String>? = null): WifiErrors {
    val name = when {
        w.name.isEmpty() -> Msg(R.string.val_name_required)
        w.name.length > Limits.NAME -> Msg(R.string.val_name_max, listOf(Limits.NAME))
        else -> null
    }
    val password = when {
        w.password.isEmpty() -> Msg(R.string.val_pass_required)
        w.password.length < Limits.PASS_MIN || w.password.length > Limits.PASS_MAX ->
            Msg(R.string.val_pass_range, listOf(Limits.PASS_MIN, Limits.PASS_MAX))
        else -> null
    }
    val category = when {
        w.category.isEmpty() -> Msg(R.string.val_cat_required)
        w.category.length > Limits.CATEGORY -> Msg(R.string.val_cat_max, listOf(Limits.CATEGORY))
        categoryNames != null && w.category !in categoryNames -> Msg(R.string.val_cat_missing)
        else -> null
    }
    val note = if (w.note.length > Limits.NOTE) Msg(R.string.val_note_max, listOf(Limits.NOTE)) else null
    return WifiErrors(name, password, category, note)
}

/** null nếu hợp lệ */
fun validateCategory(name: String, existing: List<String>, selfName: String? = null): Msg? {
    val n = clean(name)
    return when {
        n.isEmpty() -> Msg(R.string.val_cat_name_required)
        n.length > Limits.CATEGORY -> Msg(R.string.val_cat_name_max, listOf(Limits.CATEGORY))
        existing.any { it.equals(n, ignoreCase = true) && it != selfName } -> Msg(R.string.val_cat_exists)
        else -> null
    }
}

/**
 * Khoá duy nhất theo tên wifi (không phân biệt hoa thường/dấu) → ID document.
 * PHẢI giống hệt hàm `wifiId` của bản web để dữ liệu hai nền tảng dùng chung document.
 */
fun wifiId(name: String): String {
    val c = clean(name)
    val lower = c.lowercase(Locale.ROOT)
    val norm = Normalizer.normalize(lower, Normalizer.Form.NFD).replace(COMBINING_MARKS, "").replace("đ", "d")
    var h = 5381L // djb2 trên từng code point, giữ 32 bit không dấu
    lower.codePoints().forEach { cp -> h = ((h shl 5) + h + cp) and 0xFFFFFFFFL }
    val slug = norm.replace(NON_SLUG, "-").trim('-').take(40).ifEmpty { "wifi" }
    return "$slug-${java.lang.Long.toString(h, 36)}"
}

fun catId(name: String) = "c-${wifiId(name)}"
