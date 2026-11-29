package com.minhtrong67.wifivault.data

import androidx.annotation.StringRes
import com.minhtrong67.wifivault.R

data class Wifi(
    val id: String,
    val name: String,
    val password: String,
    val category: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class Category(val id: String, val name: String, val createdAt: Long)

/** Dữ liệu người dùng nhập (đã/ chưa chuẩn hoá) */
data class WifiInput(val name: String, val password: String, val category: String, val note: String)

/** Thông điệp có thể dịch: id chuỗi + tham số. Giải quyết ở tầng UI để luôn đúng ngôn ngữ đang dùng. */
data class Msg(@StringRes val res: Int, val args: List<Any> = emptyList())

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val uid: String, val name: String?, val email: String?) : AuthState
}

/** Trạng thái dữ liệu realtime của kho wifi */
data class VaultUi(
    val loading: Boolean = true,
    val wifis: List<Wifi> = emptyList(),
    val categories: List<Category> = emptyList(),
) {
    /**
     * Mỗi danh mục một màu, gán theo thứ tự tạo nên thêm danh mục mới không làm đổi màu các danh mục cũ
     * (giống bản web).
     */
    private val accentIndex: Map<String, Int> by lazy {
        categories.sortedWith(compareBy<Category>({ it.createdAt }, { it.name }))
            .mapIndexed { i, c -> c.name to i }.toMap()
    }

    fun accentOf(categoryName: String): Int = accentIndex[categoryName] ?: 0
}

enum class SortMode(@StringRes val label: Int) {
    NEWEST(R.string.sort_newest),
    OLDEST(R.string.sort_oldest),
    NAME_ASC(R.string.sort_name_asc),
    NAME_DESC(R.string.sort_name_desc),
    CATEGORY(R.string.sort_category),
}

/** Bộ lọc trang Wifi — nằm ở ViewModel nên được giữ lại khi chuyển tab */
data class WifiFilters(val query: String = "", val category: String = "", val sort: SortMode = SortMode.NEWEST) {
    val activeCount: Int
        get() = (if (query.isNotBlank()) 1 else 0) + (if (category.isNotEmpty()) 1 else 0) + (if (sort != SortMode.NEWEST) 1 else 0)
}
