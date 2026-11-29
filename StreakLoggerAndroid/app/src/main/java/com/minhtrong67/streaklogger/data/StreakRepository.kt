package com.minhtrong67.streaklogger.data

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.minhtrong67.streaklogger.core.DateTimes
import com.minhtrong67.streaklogger.core.ImportMapper
import com.minhtrong67.streaklogger.core.PostInput
import com.minhtrong67.streaklogger.core.StreakPost
import com.minhtrong67.streaklogger.core.TimeStreak
import com.minhtrong67.streaklogger.core.TimeStreakInput
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant

/**
 * Dữ liệu của một người dùng trên Firestore. Cùng cấu trúc với bản web nên hai nền tảng dùng chung tài khoản:
 *  - users/{uid}/streakPosts/{id}: duration, post_date, post_time, description, created_at, updated_at
 *  - users/{uid}/timeStreaks/current: title, start_at (chuỗi ISO), note, created_at, updated_at
 *
 * Các thao tác ghi trả về Task và KHÔNG chặn giao diện: Firestore áp dụng ngay vào bộ nhớ đệm cục bộ (listener cập nhật tức thì,
 * dùng được khi ngoại tuyến) rồi đồng bộ lên server khi có mạng. Nếu server từ chối (Rules), Task báo lỗi để giao diện thông báo.
 */
class StreakRepository(private val db: FirebaseFirestore, uid: String) {

    private val userDoc = db.collection("users").document(uid)
    private val posts = userDoc.collection("streakPosts")
    private val streakDoc = userDoc.collection("timeStreaks").document("current")

    fun observePosts(): Flow<Load<List<StreakPost>>> = callbackFlow {
        val reg = posts.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(Load.Error(err.message))
            } else if (snap != null) {
                trySend(Load.Data(snap.documents.mapNotNull(::toPost)))
            }
        }
        awaitClose { reg.remove() }
    }

    fun observeStreak(): Flow<Load<TimeStreak?>> = callbackFlow {
        val reg = streakDoc.addSnapshotListener { snap, err ->
            if (err != null) trySend(Load.Error(err.message))
            else if (snap != null) trySend(Load.Data(toStreak(snap)))
        }
        awaitClose { reg.remove() }
    }

    private fun toPost(d: DocumentSnapshot): StreakPost? {
        val duration = d.getString("duration") ?: return null
        val date = d.getString("post_date") ?: return null
        val time = d.getString("post_time") ?: return null
        return StreakPost(d.id, duration, date, time, d.getString("description"))
    }

    private fun toStreak(d: DocumentSnapshot): TimeStreak? {
        if (!d.exists()) return null
        val title = d.getString("title") ?: return null
        val startAt: Instant = when (val raw = d.get("start_at")) {
            is String -> DateTimes.parseIso(raw)
            is Timestamp -> raw.toDate().toInstant()
            else -> null
        } ?: return null
        return TimeStreak(title, startAt, d.getString("note"))
    }

    // ------------------------------ Nhật ký ------------------------------

    private fun postMap(i: PostInput): MutableMap<String, Any?> = mutableMapOf(
        "duration" to i.duration,
        "post_date" to i.postDate,
        "post_time" to i.postTime,
        "description" to i.description,
    )

    fun createPost(input: PostInput): Task<Void> =
        posts.document().set(postMap(input).apply {
            put("created_at", FieldValue.serverTimestamp()); put("updated_at", FieldValue.serverTimestamp())
        })

    fun updatePost(id: String, input: PostInput): Task<Void> =
        posts.document(id).update(postMap(input).apply { put("updated_at", FieldValue.serverTimestamp()) })

    fun deletePost(id: String): Task<Void> = posts.document(id).delete()

    /**
     * Nhập hàng loạt. Dòng trùng khóa tự nhiên (ngày + giờ + thời lượng) với dữ liệu đang có sẽ ghi đè mục đó,
     * các dòng trùng nhau ngay trong tệp chỉ giữ dòng xuất hiện sau cùng. Firestore giới hạn 500 thao tác mỗi batch.
     */
    suspend fun bulkImport(rows: List<PostInput>, existing: List<StreakPost>): ImportCounts {
        val existingByKey = existing.associateBy { ImportMapper.naturalKey(it.postDate, it.postTime, it.duration) }
        val deduped = LinkedHashMap<String, PostInput>()
        rows.forEach { deduped[ImportMapper.naturalKey(it.postDate, it.postTime, it.duration)] = it }

        var inserted = 0
        var updated = 0
        deduped.entries.chunked(BATCH_SIZE).forEach { group ->
            val batch = db.batch()
            group.forEach { (key, row) ->
                val old = existingByKey[key]
                if (old != null) {
                    batch.set(posts.document(old.id), postMap(row).apply { put("updated_at", FieldValue.serverTimestamp()) }, SetOptions.merge())
                    updated++
                } else {
                    batch.set(posts.document(), postMap(row).apply {
                        put("created_at", FieldValue.serverTimestamp()); put("updated_at", FieldValue.serverTimestamp())
                    })
                    inserted++
                }
            }
            batch.commit().await()
        }
        return ImportCounts(inserted, updated)
    }

    data class ImportCounts(val inserted: Int, val updated: Int)

    // ------------------------------ Mốc thời gian ------------------------------

    /** Tạo mới hoặc cập nhật mốc (merge để giữ created_at cũ). `isNew` quyết định có ghi created_at hay không. */
    fun saveStreak(input: TimeStreakInput, isNew: Boolean): Task<Void> {
        val data = mutableMapOf<String, Any?>(
            "title" to input.title,
            "start_at" to DateTimes.toIsoString(input.startAt),
            "note" to input.note,
            "updated_at" to FieldValue.serverTimestamp(),
        )
        if (isNew) data["created_at"] = FieldValue.serverTimestamp()
        return streakDoc.set(data, SetOptions.merge())
    }

    /** Đặt lại: đưa mốc về đúng thời điểm hiện tại, giữ nguyên tiêu đề và ghi chú. */
    fun resetStreak(now: Instant): Task<Void> =
        streakDoc.set(
            mapOf("start_at" to DateTimes.toIsoString(now), "updated_at" to FieldValue.serverTimestamp()),
            SetOptions.merge(),
        )

    private companion object { const val BATCH_SIZE = 400 }
}
