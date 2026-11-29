package com.minhtrong67.wifivault.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine

/**
 * Tầng truy cập Firestore — cùng cấu trúc với bản web: users/{uid}/wifis và users/{uid}/categories.
 *
 * Các thao tác ghi KHÔNG chờ máy chủ xác nhận: Firestore ghi ngay vào cache cục bộ nên giao diện cập nhật tức thì
 * (kể cả khi mất mạng); nếu máy chủ từ chối thì [onError] được gọi và listener realtime tự khôi phục dữ liệu.
 */
class VaultRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    private companion object { const val CHUNK = 400 } // Firestore giới hạn 500 thao tác / batch

    private fun wifis(uid: String) = db.collection("users").document(uid).collection("wifis")
    private fun cats(uid: String) = db.collection("users").document(uid).collection("categories")

    private fun num(v: Any?): Long = (v as? Number)?.toLong() ?: 0L

    fun observe(uid: String): Flow<VaultUi> = combine(observeWifis(uid), observeCategories(uid)) { w, c ->
        VaultUi(loading = false, wifis = w, categories = c)
    }

    private fun observeWifis(uid: String): Flow<List<Wifi>> = callbackFlow {
        val reg = wifis(uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            if (snap != null) trySend(snap.documents.map { d ->
                Wifi(
                    id = d.id,
                    name = d.getString("name").orEmpty(),
                    password = d.getString("password").orEmpty(),
                    category = d.getString("category").orEmpty(),
                    note = d.getString("note").orEmpty(),
                    createdAt = num(d.get("createdAt")),
                    updatedAt = num(d.get("updatedAt")),
                )
            })
        }
        awaitClose { reg.remove() }
    }

    private fun observeCategories(uid: String): Flow<List<Category>> = callbackFlow {
        val reg = cats(uid).addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            if (snap != null) trySend(snap.documents.map { d ->
                Category(d.id, d.getString("name").orEmpty(), num(d.get("createdAt")))
            })
        }
        awaitClose { reg.remove() }
    }

    private fun run(ops: List<(WriteBatch) -> Unit>, onError: () -> Unit) {
        ops.chunked(CHUNK).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { it(batch) }
            batch.commit().addOnFailureListener { onError() }
        }
    }

    private fun wifiMap(w: WifiInput, now: Long, createdAt: Long?): Map<String, Any> = buildMap {
        put("name", w.name); put("password", w.password); put("category", w.category); put("note", w.note)
        put("updatedAt", now)
        if (createdAt != null) put("createdAt", createdAt)
    }

    /** Thêm/ghi đè wifi theo tên (ID = hash tên) → không bao giờ trùng lặp. Trả về (tổng, số bản ghi bị ghi đè). */
    fun upsertWifis(
        uid: String,
        list: List<WifiInput>,
        existingIds: Set<String>,
        existingCatIds: Set<String>,
        onError: () -> Unit,
    ): Pair<Int, Int> {
        val now = System.currentTimeMillis()
        val unique = LinkedHashMap<String, WifiInput>() // dòng sau ghi đè dòng trước
        list.forEach { unique[wifiId(it.name)] = it }
        val ops = ArrayList<(WriteBatch) -> Unit>()
        unique.forEach { (id, w) ->
            ops += { b: WriteBatch ->
                b.set(wifis(uid).document(id), wifiMap(w, now, if (id in existingIds) null else now), SetOptions.merge())
            }
        }
        // Tự tạo danh mục còn thiếu (không đụng tới danh mục đã có để giữ nguyên màu)
        list.map { it.category }.distinct().filter { catId(it) !in existingCatIds }.forEach { c ->
            ops += { b: WriteBatch -> b.set(cats(uid).document(catId(c)), mapOf("name" to c, "createdAt" to now)) }
        }
        run(ops, onError)
        return unique.size to unique.keys.count { it in existingIds }
    }

    /** Sửa wifi; nếu đổi tên thì xoá document cũ và tạo document mới */
    fun updateWifi(uid: String, oldId: String, w: WifiInput, createdAt: Long, onError: () -> Unit) {
        val newId = wifiId(w.name)
        val batch = db.batch()
        if (newId != oldId) batch.delete(wifis(uid).document(oldId))
        batch.set(wifis(uid).document(newId), wifiMap(w, System.currentTimeMillis(), createdAt))
        batch.commit().addOnFailureListener { onError() }
    }

    fun deleteWifis(uid: String, ids: List<String>, onError: () -> Unit) =
        run(ids.map { id -> { b: WriteBatch -> b.delete(wifis(uid).document(id)); Unit } }, onError)

    fun addCategory(uid: String, name: String, onError: () -> Unit) =
        run(listOf { b: WriteBatch -> b.set(cats(uid).document(catId(name)), mapOf("name" to name, "createdAt" to System.currentTimeMillis())); Unit }, onError)

    /** Thêm hàng loạt danh mục (nhập file). Danh mục đã tồn tại được giữ nguyên. Trả về số danh mục mới. */
    fun upsertCategories(uid: String, names: List<String>, existingIds: Set<String>, onError: () -> Unit): Int {
        val now = System.currentTimeMillis()
        val fresh = names.associateBy { catId(it) }.filterKeys { it !in existingIds }.entries.toList()
        run(fresh.mapIndexed { i, (id, name) ->
            { b: WriteBatch -> b.set(cats(uid).document(id), mapOf("name" to name, "createdAt" to now + i)); Unit }
        }, onError)
        return fresh.size
    }

    fun deleteCategory(uid: String, id: String, onError: () -> Unit) =
        run(listOf { b: WriteBatch -> b.delete(cats(uid).document(id)); Unit }, onError)

    /** Đổi tên danh mục và cập nhật toàn bộ wifi đang dùng danh mục đó */
    fun renameCategory(uid: String, cat: Category, newName: String, wifiList: List<Wifi>, onError: () -> Unit) {
        val now = System.currentTimeMillis()
        val ops = ArrayList<(WriteBatch) -> Unit>()
        ops += { b: WriteBatch -> b.delete(cats(uid).document(cat.id)) }
        ops += { b: WriteBatch ->
            b.set(cats(uid).document(catId(newName)), mapOf("name" to newName, "createdAt" to (if (cat.createdAt > 0) cat.createdAt else now)))
        }
        wifiList.filter { it.category == cat.name }.forEach { w ->
            ops += { b: WriteBatch -> b.update(wifis(uid).document(w.id), mapOf("category" to newName, "updatedAt" to now)) }
        }
        run(ops, onError)
    }
}
