package com.expressive.launcher.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs

const val GRID_COLS = 4
const val GRID_ROWS = 5

sealed interface HomeItem { val id: String }

data class AppItem(val key: String) : HomeItem {
    override val id: String get() = "a:$key"
}

data class FolderItem(val folderId: String, val name: String, val keys: List<String>) : HomeItem {
    override val id: String get() = "f:$folderId"
}

data class WidgetItem(val appWidgetId: Int) : HomeItem {
    override val id: String get() = "w:$appWidgetId"
}

data class HomeEntry(
    val item: HomeItem,
    val col: Int,
    val row: Int,
    val spanX: Int = 1,
    val spanY: Int = 1,
) {
    val id: String get() = item.id
    fun covers(c: Int, r: Int) = c >= col && c < col + spanX && r >= row && r < row + spanY
    fun overlaps(c: Int, r: Int, sx: Int, sy: Int) = col < c + sx && c < col + spanX && row < r + sy && r < row + spanY
}

private fun List<HomeEntry>.isFree(c: Int, r: Int, sx: Int, sy: Int): Boolean =
    c >= 0 && r >= 0 && c + sx <= GRID_COLS && r + sy <= GRID_ROWS && none { it.overlaps(c, r, sx, sy) }

/** Ô trống gần (c, r) nhất có thể chứa vùng sx × sy. */
private fun List<HomeEntry>.spotNear(c: Int, r: Int, sx: Int, sy: Int): Pair<Int, Int>? {
    var best: Pair<Int, Int>? = null
    var bestD = Int.MAX_VALUE
    for (rr in 0..(GRID_ROWS - sy)) {
        for (cc in 0..(GRID_COLS - sx)) {
            if (!isFree(cc, rr, sx, sy)) continue
            val d = abs(cc - c) + abs(rr - r)
            if (d < bestD) {
                bestD = d
                best = cc to rr
            }
        }
    }
    return best
}

/** Trạng thái màn hình chính: nhiều trang, mỗi trang là lưới GRID_COLS × GRID_ROWS. Bất biến, thao tác thuần. */
data class HomeState(val pages: List<List<HomeEntry>> = listOf(emptyList())) {

    fun find(id: String): HomeEntry? = pages.firstNotNullOfOrNull { p -> p.firstOrNull { it.id == id } }

    fun containsApp(key: String): Boolean = pages.any { p ->
        p.any { e ->
            val i = e.item
            (i is AppItem && i.key == key) || (i is FolderItem && key in i.keys)
        }
    }

    private fun withPage(page: Int, list: List<HomeEntry>) =
        copy(pages = pages.mapIndexed { i, p -> if (i == page) list else p })

    fun addPage() = copy(pages = pages + listOf(emptyList<HomeEntry>()))

    fun removeEntry(id: String) = copy(pages = pages.map { p -> p.filterNot { it.id == id } })

    /** Xoá app khỏi mọi nơi (kể cả trong thư mục). */
    fun removeApp(key: String): HomeState = copy(
        pages = pages.map { p ->
            p.mapNotNull { e ->
                when (val i = e.item) {
                    is AppItem -> if (i.key == key) null else e
                    is FolderItem -> e.copy(item = i.copy(keys = i.keys - key))
                    else -> e
                }
            }
        }
    ).normalized()

    /** Thư mục < 2 app tự giải thể; bỏ trang trống (giữ trang đầu). */
    fun normalized(): HomeState {
        val fixed = pages.map { p ->
            p.mapNotNull { e ->
                val i = e.item
                if (i is FolderItem) {
                    when (i.keys.size) {
                        0 -> null
                        1 -> e.copy(item = AppItem(i.keys[0]))
                        else -> e
                    }
                } else e
            }
        }
        return copy(pages = fixed.filterIndexed { idx, p -> idx == 0 || p.isNotEmpty() })
    }

    private fun addAnywhere(item: HomeItem, sx: Int, sy: Int, preferred: Int): HomeState {
        val first = preferred.coerceIn(0, pages.lastIndex)
        val order = listOf(first) + pages.indices.filter { it != first }
        for (pi in order) {
            val spot = pages[pi].spotNear(0, 0, sx, sy)
            if (spot != null) return withPage(pi, pages[pi] + HomeEntry(item, spot.first, spot.second, sx, sy))
        }
        return copy(pages = pages + listOf(listOf(HomeEntry(item, 0, 0, sx, sy))))
    }

    fun addApp(key: String, preferredPage: Int): HomeState =
        if (containsApp(key)) this else addAnywhere(AppItem(key), 1, 1, preferredPage)

    fun addWidget(appWidgetId: Int, sx: Int, sy: Int, preferredPage: Int): HomeState =
        addAnywhere(WidgetItem(appWidgetId), sx, sy, preferredPage)

    /**
     * Thả [item] vào ô (col,row) của trang [page]. Hợp lệ cho mục có sẵn (di chuyển) hoặc app mới (từ dock).
     * Thả app lên app khác → tạo thư mục; lên thư mục → thêm vào thư mục. Trả null nếu không còn chỗ.
     */
    fun drop(item: HomeItem, page: Int, col: Int, row: Int): HomeState? {
        val existing = find(item.id)
        val sx = existing?.spanX ?: 1
        val sy = existing?.spanY ?: 1
        val base = removeEntry(item.id)
        val list = base.pages.getOrNull(page) ?: return null
        val c = col.coerceIn(0, GRID_COLS - 1)
        val r = row.coerceIn(0, GRID_ROWS - 1)
        val occupant = list.firstOrNull { it.covers(c, r) }
        if (item is AppItem && occupant != null) {
            val o = occupant.item
            val merged: HomeItem? = when {
                o is AppItem && o.key != item.key ->
                    FolderItem(UUID.randomUUID().toString().take(8), "", listOf(o.key, item.key))
                o is FolderItem && item.key !in o.keys -> o.copy(keys = o.keys + item.key)
                else -> null
            }
            if (merged != null) {
                return base.withPage(page, list.map { if (it === occupant) it.copy(item = merged) else it }).normalized()
            }
        }
        val cc = c.coerceAtMost(GRID_COLS - sx)
        val rr = r.coerceAtMost(GRID_ROWS - sy)
        val spot = (if (list.isFree(cc, rr, sx, sy)) cc to rr else list.spotNear(cc, rr, sx, sy)) ?: return null
        return base.withPage(page, list + HomeEntry(item, spot.first, spot.second, sx, sy)).normalized()
    }

    fun renameFolder(folderId: String, name: String) = copy(
        pages = pages.map { p ->
            p.map { e ->
                val i = e.item
                if (i is FolderItem && i.folderId == folderId) e.copy(item = i.copy(name = name)) else e
            }
        }
    )

    /** Đưa app ra khỏi thư mục, đặt ở ô trống gần thư mục nhất. */
    fun removeFromFolder(folderId: String, key: String): HomeState {
        val pi = pages.indexOfFirst { p -> p.any { (it.item as? FolderItem)?.folderId == folderId } }
        if (pi < 0) return this
        val folderEntry = pages[pi].first { (it.item as? FolderItem)?.folderId == folderId }
        val without = copy(
            pages = pages.map { p ->
                p.map { e ->
                    val i = e.item
                    if (i is FolderItem && i.folderId == folderId) e.copy(item = i.copy(keys = i.keys - key)) else e
                }
            }
        )
        val list = without.pages[pi]
        val spot = list.spotNear(folderEntry.col, folderEntry.row, 1, 1)
        val placed = if (spot != null) {
            without.withPage(pi, list + HomeEntry(AppItem(key), spot.first, spot.second))
        } else {
            without.addAnywhere(AppItem(key), 1, 1, pi)
        }
        return placed.normalized()
    }

    // ---- Lưu trữ (JSON) ----
    fun toJson(): String {
        val pagesArr = JSONArray()
        pages.forEach { p ->
            val arr = JSONArray()
            p.forEach { e ->
                val o = JSONObject()
                o.put("c", e.col).put("r", e.row).put("sx", e.spanX).put("sy", e.spanY)
                when (val i = e.item) {
                    is AppItem -> o.put("t", "a").put("k", i.key)
                    is FolderItem -> o.put("t", "f").put("id", i.folderId).put("n", i.name).put("ks", JSONArray(i.keys))
                    is WidgetItem -> o.put("t", "w").put("w", i.appWidgetId)
                }
                arr.put(o)
            }
            pagesArr.put(arr)
        }
        return JSONObject().put("pages", pagesArr).toString()
    }

    companion object {
        fun fromJson(json: String?): HomeState {
            if (json.isNullOrEmpty()) return HomeState()
            return runCatching {
                val pagesArr = JSONObject(json).getJSONArray("pages")
                val pages = (0 until pagesArr.length()).map { pi ->
                    val arr = pagesArr.getJSONArray(pi)
                    (0 until arr.length()).mapNotNull { ei ->
                        val o = arr.getJSONObject(ei)
                        val item: HomeItem = when (o.getString("t")) {
                            "a" -> AppItem(o.getString("k"))
                            "f" -> {
                                val ks = o.getJSONArray("ks")
                                FolderItem(o.getString("id"), o.optString("n", ""), (0 until ks.length()).map { ks.getString(it) })
                            }
                            "w" -> WidgetItem(o.getInt("w"))
                            else -> return@mapNotNull null
                        }
                        HomeEntry(item, o.getInt("c"), o.getInt("r"), o.optInt("sx", 1), o.optInt("sy", 1))
                    }
                }
                HomeState(if (pages.isEmpty()) listOf(emptyList()) else pages).normalized()
            }.getOrDefault(HomeState())
        }
    }
}
