package com.minhtrong67.wifivault.data

import androidx.annotation.StringRes
import com.minhtrong67.wifivault.R
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.OutputStream
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

enum class FileFormat(val ext: String, val mime: String) {
    CSV("csv", "text/csv"),
    JSON("json", "application/json"),
    PDF("pdf", "application/pdf"),
    PNG("png", "image/png");

    val label get() = ext.uppercase(Locale.ROOT)
}

/** Định dạng hỗ trợ khi xuất/nhập dữ liệu */
val DataFormats = listOf(FileFormat.CSV, FileFormat.JSON)

enum class ExportKind { DATA, REPORT }

data class ExportRequest(val kind: ExportKind, val format: FileFormat) {
    val mime: String get() = format.mime
    val fileName: String
        get() = "wifi-vault-${if (kind == ExportKind.REPORT) "report-" else ""}${LocalDate.now()}.${format.ext}"
}

/** Lỗi có id chuỗi để hiển thị đúng ngôn ngữ */
class FileError(@StringRes val res: Int) : Exception()

/** Nội dung đọc được từ file nhập: wifi + danh mục (chưa kiểm tra hợp lệ) */
class ImportData(val wifis: List<WifiInput>, val categories: List<String>)

/**
 * Xuất / nhập TOÀN BỘ dữ liệu (wifi + danh mục) trong một file CSV hoặc JSON.
 * - JSON: { "wifis": [...], "categories": [...] }
 * - CSV : một file, cột `type` phân biệt dòng `wifi` và `category`.
 * Khi nhập vẫn đọc được file CSV/JSON chỉ có wifi (kể cả file xuất từ bản web).
 */
object FileIO {
    const val MAX_BYTES = 10 * 1024 * 1024

    private val CSV_HEADER = listOf("type", "name", "password", "category", "note")
    private val FIELDS = listOf("name", "password", "category", "note")
    // Cho phép tiêu đề cột tiếng Anh hoặc tiếng Việt (giống bản web)
    private val ALIASES = mapOf(
        "name" to listOf("name", "ten", "tenwifi", "ssid"),
        "password" to listOf("password", "matkhau", "pass"),
        "category" to listOf("category", "danhmuc"),
        "note" to listOf("note", "ghichu"),
    )
    private val TYPE_KEYS = listOf("type", "loai")
    private val CATEGORY_TYPES = listOf("category", "danhmuc")
    private val MARKS = Regex("[\\u0300-\\u036f]")
    private val NON_LETTER = Regex("[^a-z]")

    private fun key(s: String) =
        Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(MARKS, "").replace("đ", "d").replace(NON_LETTER, "")

    // ------------------------------------------------------------------ XUẤT

    fun write(out: OutputStream, format: FileFormat, wifis: List<Wifi>, cats: List<Category>) {
        when (format) {
            FileFormat.CSV -> out.write(csv(wifis, cats))
            FileFormat.JSON -> out.write(json(wifis, cats).toString(2).toByteArray(Charsets.UTF_8))
            else -> error("Unsupported format $format")
        }
        out.flush()
    }

    private fun json(wifis: List<Wifi>, cats: List<Category>): JSONObject {
        val w = JSONArray()
        wifis.forEach { x ->
            w.put(JSONObject().put("name", x.name).put("password", x.password).put("category", x.category).put("note", x.note))
        }
        val c = JSONArray()
        cats.forEach { c.put(JSONObject().put("name", it.name)) }
        return JSONObject().put("wifis", w).put("categories", c)
    }

    private fun csv(wifis: List<Wifi>, cats: List<Category>): ByteArray {
        fun q(v: String) =
            if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
        val sb = StringBuilder("\uFEFF") // BOM giúp Excel hiển thị đúng tiếng Việt
        fun line(vararg cells: String) = sb.append(cells.joinToString(",") { q(it) }).append("\r\n")
        line(*CSV_HEADER.toTypedArray())
        cats.forEach { line("category", it.name, "", "", "") }
        wifis.forEach { line("wifi", it.name, it.password, it.category, it.note) }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    // ------------------------------------------------------------------ NHẬP

    fun read(bytes: ByteArray): ImportData {
        // ZIP/XLSX (PK) hoặc XLS cũ không còn được hỗ trợ
        if (bytes.size >= 2 && ((bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) ||
                (bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte()))
        ) throw FileError(R.string.file_err_format)
        val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
        val head = text.trimStart()
        return if (head.startsWith("{") || head.startsWith("[")) readJson(text) else readCsv(text)
    }

    private fun cell(v: Any?): String = if (v == null || v == JSONObject.NULL) "" else v.toString()

    private fun readJson(text: String): ImportData {
        val root = try { JSONTokener(text).nextValue() } catch (e: JSONException) { throw FileError(R.string.file_err_json) }
        val wArr: JSONArray?
        val cArr: JSONArray?
        when (root) {
            is JSONArray -> { wArr = root; cArr = null }
            is JSONObject -> { wArr = root.optJSONArray("wifis"); cArr = root.optJSONArray("categories") }
            else -> throw FileError(R.string.file_err_json)
        }
        if (wArr == null && cArr == null) throw FileError(R.string.file_err_json)
        val wifis = (0 until (wArr?.length() ?: 0)).map { i ->
            val o = wArr!!.opt(i) as? JSONObject
            fun field(f: String): String {
                val k = o?.keys()?.asSequence()?.firstOrNull { key(it) in ALIASES.getValue(f) }
                return if (k == null) "" else cell(o.opt(k))
            }
            normalizeWifi(WifiInput(field("name"), field("password"), field("category"), field("note")))
        }
        val cats = (0 until (cArr?.length() ?: 0)).map { i ->
            clean(cArr!!.opt(i).let { if (it is JSONObject) cell(it.opt("name")) else cell(it) })
        }
        return ImportData(wifis, cats)
    }

    private fun readCsv(text: String): ImportData {
        val rows = parseCsv(text)
        if (rows.isEmpty()) return ImportData(emptyList(), emptyList())
        val header = rows.first()
        val idx = FIELDS.associateWith { f -> header.indexOfFirst { key(it) in ALIASES.getValue(f) } }
        val typeIdx = header.indexOfFirst { key(it) in TYPE_KEYS }
        fun at(r: List<String>, i: Int) = if (i < 0) "" else r.getOrElse(i) { "" }
        val wifis = ArrayList<WifiInput>()
        val cats = ArrayList<String>()
        rows.drop(1).forEach { r ->
            val type = key(at(r, typeIdx))
            if (type in CATEGORY_TYPES) cats += clean(at(r, idx.getValue("name")))
            else wifis += normalizeWifi(
                WifiInput(at(r, idx.getValue("name")), at(r, idx.getValue("password")), at(r, idx.getValue("category")), at(r, idx.getValue("note")))
            )
        }
        return ImportData(wifis, cats)
    }

    private fun parseCsv(text: String): List<List<String>> {
        // Excel ở một số vùng (vd. Việt Nam) xuất CSV dùng dấu ; thay vì dấu ,
        val firstLine = text.lineSequence().firstOrNull().orEmpty()
        val delim = listOf(',', ';', '\t').maxByOrNull { d -> firstLine.count { it == d } }?.takeIf { d -> firstLine.contains(d) } ?: ','
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val f = StringBuilder()
        var inQuotes = false
        fun endField() { row.add(f.toString()); f.setLength(0) }
        fun endRow() { endField(); if (!(row.size == 1 && row[0].isEmpty())) rows.add(row); row = ArrayList() }
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') { f.append('"'); i++ } else inQuotes = false
                } else f.append(ch)
            } else when {
                ch == '"' -> inQuotes = true
                ch == delim -> endField()
                ch == '\r' -> { if (i + 1 < text.length && text[i + 1] == '\n') i++; endRow() }
                ch == '\n' -> endRow()
                else -> f.append(ch)
            }
            i++
        }
        if (f.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
