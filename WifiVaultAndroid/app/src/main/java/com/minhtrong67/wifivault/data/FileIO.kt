package com.minhtrong67.wifivault.data

import android.util.Xml
import androidx.annotation.StringRes
import com.minhtrong67.wifivault.R
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.OutputStream
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class FileFormat(val ext: String, val mime: String) {
    CSV("csv", "text/csv"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    JSON("json", "application/json"),
    ZIP("zip", "application/zip"),
    PDF("pdf", "application/pdf"),
    PNG("png", "image/png");

    val label get() = ext.uppercase(Locale.ROOT)
}

val TableFormats = listOf(FileFormat.CSV, FileFormat.XLSX, FileFormat.JSON)

enum class ExportKind { WIFI, CATEGORIES, ALL, REPORT }

data class ExportRequest(val kind: ExportKind, val format: FileFormat) {
    /** "Xuất tất cả" dạng CSV gồm hai file nên được đóng gói thành ZIP */
    private val output: FileFormat get() = if (kind == ExportKind.ALL && format == FileFormat.CSV) FileFormat.ZIP else format
    val mime: String get() = output.mime
    val fileName: String
        get() {
            val d = LocalDate.now().toString()
            return when (kind) {
                ExportKind.WIFI -> "wifi-vault-wifi-$d.${format.ext}"
                ExportKind.CATEGORIES -> "wifi-vault-categories-$d.${format.ext}"
                ExportKind.ALL -> if (format == FileFormat.CSV) "wifi-vault-$d-csv.zip" else "wifi-vault-$d.${format.ext}"
                ExportKind.REPORT -> "wifi-vault-report-$d.${format.ext}"
            }
        }
}

/** Lỗi có id chuỗi để hiển thị đúng ngôn ngữ */
class FileError(@StringRes val res: Int) : Exception()

class Sheet(val name: String, val header: List<String>, val rows: List<List<String>>)

internal sealed interface Parsed {
    class Table(val rows: List<List<String>>) : Parsed
    class Json(val root: Any?) : Parsed
}

/** Xuất / nhập wifi và danh mục dạng CSV, Excel (XLSX) và JSON — không cần thư viện ngoài. */
object FileIO {
    const val MAX_BYTES = 10 * 1024 * 1024

    private val WIFI_FIELDS = listOf("name", "password", "category", "note")
    // Cho phép tiêu đề cột tiếng Anh hoặc tiếng Việt (giống bản web)
    private val ALIASES = mapOf(
        "name" to listOf("name", "ten", "tenwifi", "ssid"),
        "password" to listOf("password", "matkhau", "pass"),
        "category" to listOf("category", "danhmuc"),
        "note" to listOf("note", "ghichu"),
    )
    private val CAT_ALIASES = listOf("name", "ten", "tendanhmuc", "category", "danhmuc")
    private val MARKS = Regex("[\\u0300-\\u036f]")
    private val NON_LETTER = Regex("[^a-z]")

    private fun key(s: String) =
        Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(MARKS, "").replace("đ", "d").replace(NON_LETTER, "")

    // ------------------------------------------------------------------ XUẤT

    private fun wifiSheet(list: List<Wifi>) =
        Sheet("Wifi", WIFI_FIELDS, list.map { listOf(it.name, it.password, it.category, it.note) })

    private fun catSheet(list: List<Category>) = Sheet("Categories", listOf("name"), list.map { listOf(it.name) })

    fun write(out: OutputStream, req: ExportRequest, wifis: List<Wifi>, cats: List<Category>) {
        val w = wifiSheet(wifis)
        val c = catSheet(cats)
        when (req.kind) {
            ExportKind.WIFI, ExportKind.CATEGORIES -> {
                val s = if (req.kind == ExportKind.WIFI) w else c
                when (req.format) {
                    FileFormat.CSV -> out.write(csv(s))
                    FileFormat.JSON -> out.write(jsonArray(s).toString(2).toByteArray(Charsets.UTF_8))
                    FileFormat.XLSX -> xlsx(out, listOf(s))
                    else -> error("Unsupported format ${req.format}")
                }
            }
            ExportKind.ALL -> when (req.format) {
                FileFormat.JSON -> out.write(
                    JSONObject().put("wifis", jsonArray(w)).put("categories", jsonArray(c)).toString(2).toByteArray(Charsets.UTF_8)
                )
                FileFormat.XLSX -> xlsx(out, listOf(w, c))
                FileFormat.CSV -> ZipOutputStream(out).apply {
                    putNextEntry(ZipEntry("wifi.csv")); write(csv(w)); closeEntry()
                    putNextEntry(ZipEntry("categories.csv")); write(csv(c)); closeEntry()
                    finish()
                }
                else -> error("Unsupported format ${req.format}")
            }
            ExportKind.REPORT -> error("Reports are written by ReportExporter")
        }
        out.flush()
    }

    private fun jsonArray(s: Sheet): JSONArray {
        val arr = JSONArray()
        s.rows.forEach { r ->
            val o = JSONObject()
            s.header.forEachIndexed { i, h -> o.put(h, r.getOrElse(i) { "" }) }
            arr.put(o)
        }
        return arr
    }

    private fun csv(s: Sheet): ByteArray {
        fun q(v: String) =
            if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
        val sb = StringBuilder("\uFEFF") // BOM giúp Excel hiển thị đúng tiếng Việt
        sb.append(s.header.joinToString(",") { q(it) }).append("\r\n")
        s.rows.forEach { r -> sb.append(r.joinToString(",") { q(it) }).append("\r\n") }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun xmlEscape(s: String): String {
        val sb = StringBuilder(s.length + 8)
        for (ch in s) when {
            ch == '&' -> sb.append("&amp;")
            ch == '<' -> sb.append("&lt;")
            ch == '>' -> sb.append("&gt;")
            ch == '"' -> sb.append("&quot;")
            ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r' -> sb.append(ch) // bỏ ký tự điều khiển không hợp lệ trong XML
        }
        return sb.toString()
    }

    private fun colName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        do { sb.insert(0, 'A' + n % 26); n = n / 26 - 1 } while (n >= 0)
        return sb.toString()
    }

    /** Ghi file .xlsx tối giản (chuỗi inline) — Excel, Google Sheets, LibreOffice đều mở được */
    private fun xlsx(out: OutputStream, sheets: List<Sheet>) {
        val z = ZipOutputStream(out)
        fun put(name: String, text: String) { z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray(Charsets.UTF_8)); z.closeEntry() }
        val head = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
        put(
            "[Content_Types].xml",
            head + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                sheets.indices.joinToString("") { "<Override PartName=\"/xl/worksheets/sheet${it + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" } +
                "</Types>"
        )
        put(
            "_rels/.rels",
            head + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"
        )
        put(
            "xl/workbook.xml",
            head + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>" +
                sheets.mapIndexed { i, s -> "<sheet name=\"${xmlEscape(s.name)}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>" }.joinToString("") +
                "</sheets></workbook>"
        )
        put(
            "xl/_rels/workbook.xml.rels",
            head + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                sheets.indices.joinToString("") { "<Relationship Id=\"rId${it + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet${it + 1}.xml\"/>" } +
                "</Relationships>"
        )
        sheets.forEachIndexed { i, s ->
            val sb = StringBuilder(head)
            sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
            (listOf(s.header) + s.rows).forEachIndexed { r, row ->
                sb.append("<row r=\"${r + 1}\">")
                row.forEachIndexed { c, v ->
                    sb.append("<c r=\"${colName(c)}${r + 1}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${xmlEscape(v)}</t></is></c>")
                }
                sb.append("</row>")
            }
            sb.append("</sheetData></worksheet>")
            put("xl/worksheets/sheet${i + 1}.xml", sb.toString())
        }
        z.finish()
    }

    // ------------------------------------------------------------------ NHẬP

    /** Nhận diện định dạng bằng nội dung (không dựa vào đuôi file vì SAF không đảm bảo tên) */
    private fun parse(bytes: ByteArray, preferredSheet: String): Parsed {
        if (bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
            return Parsed.Table(try { readXlsx(bytes, preferredSheet) } catch (e: Exception) { throw FileError(R.string.data_read_fail) })
        }
        if (bytes.size >= 2 && bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte()) throw FileError(R.string.file_err_format) // .xls cũ
        val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
        val trimmed = text.trimStart()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return try { Parsed.Json(JSONTokener(text).nextValue()) } catch (e: JSONException) { throw FileError(R.string.data_read_fail) }
        }
        return Parsed.Table(parseCsv(text))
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

    private fun pull(bytes: ByteArray): XmlPullParser = Xml.newPullParser().apply { setInput(ByteArrayInputStream(bytes), "UTF-8") }

    private fun readXlsx(bytes: ByteArray, preferred: String): List<List<String>> {
        val files = HashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (!e.isDirectory && e.name.startsWith("xl/")) {
                    val b = z.readBytes()
                    total += b.size
                    if (total > 5 * MAX_BYTES) throw FileError(R.string.data_read_fail) // chặn zip bomb
                    files[e.name] = b
                }
                e = z.nextEntry
            }
        }
        val shared = files["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()

        // Danh sách trang tính theo thứ tự + liên kết rId → tệp
        val sheets = ArrayList<Pair<String, String?>>()
        files["xl/workbook.xml"]?.let { b ->
            val p = pull(b)
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && p.name == "sheet") {
                    var rid: String? = null
                    for (k in 0 until p.attributeCount) {
                        val n = p.getAttributeName(k)
                        if (n == "r:id" || n.endsWith(":id")) rid = p.getAttributeValue(k)
                    }
                    sheets += (p.getAttributeValue(null, "name") ?: "") to rid
                }
                ev = p.next()
            }
        }
        val rels = HashMap<String, String>()
        files["xl/_rels/workbook.xml.rels"]?.let { b ->
            val p = pull(b)
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && p.name == "Relationship") {
                    val id = p.getAttributeValue(null, "Id"); val target = p.getAttributeValue(null, "Target")
                    if (id != null && target != null) rels[id] = target
                }
                ev = p.next()
            }
        }
        val chosen = sheets.firstOrNull { it.first.equals(preferred, ignoreCase = true) } ?: sheets.firstOrNull()
        val target = chosen?.second?.let { rels[it] }
        val path = when {
            target == null -> "xl/worksheets/sheet1.xml"
            target.startsWith("/") -> target.drop(1)
            else -> "xl/$target"
        }
        val sheetBytes = files[path] ?: throw FileError(R.string.data_read_fail)
        return parseSheet(sheetBytes, shared)
    }

    private fun parseSharedStrings(b: ByteArray): List<String> {
        val p = pull(b)
        val out = ArrayList<String>()
        var sb: StringBuilder? = null
        var inT = false
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) { "si" -> sb = StringBuilder(); "t" -> inT = true }
                XmlPullParser.TEXT -> if (inT) sb?.append(p.text)
                XmlPullParser.END_TAG -> when (p.name) {
                    "t" -> inT = false
                    "si" -> { out.add(sb?.toString().orEmpty()); sb = null }
                }
            }
            ev = p.next()
        }
        return out
    }

    private fun colIndex(ref: String?): Int {
        if (ref == null) return -1
        var n = 0
        for (ch in ref) { if (ch in 'A'..'Z') n = n * 26 + (ch - 'A' + 1) else break }
        return n - 1
    }

    private fun parseSheet(b: ByteArray, shared: List<String>): List<List<String>> {
        val p = pull(b)
        val rows = ArrayList<List<String>>()
        var row: MutableList<String>? = null
        var col = 0
        var type = ""
        val value = StringBuilder()
        var capture = false
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "row" -> row = ArrayList()
                    "c" -> {
                        type = p.getAttributeValue(null, "t") ?: ""
                        col = colIndex(p.getAttributeValue(null, "r")).let { if (it < 0) (row?.size ?: 0) else it }
                        value.setLength(0)
                    }
                    "v", "t" -> capture = true
                }
                XmlPullParser.TEXT -> if (capture) value.append(p.text)
                XmlPullParser.END_TAG -> when (p.name) {
                    "v", "t" -> capture = false
                    "c" -> row?.let { r ->
                        while (r.size < col) r.add("")
                        r.add(if (type == "s") shared.getOrElse(value.toString().trim().toIntOrNull() ?: -1) { "" } else value.toString())
                    }
                    "row" -> { row?.let { rows.add(it) }; row = null }
                }
            }
            ev = p.next()
        }
        return rows
    }

    private fun cell(v: Any?): String = if (v == null || v == JSONObject.NULL) "" else v.toString()

    private fun mapWifiTable(rows: List<List<String>>): List<WifiInput> {
        if (rows.isEmpty()) return emptyList()
        val header = rows.first()
        val idx = WIFI_FIELDS.associateWith { f -> header.indexOfFirst { key(it) in ALIASES.getValue(f) } }
        fun at(r: List<String>, f: String) = idx.getValue(f).let { if (it < 0) "" else r.getOrElse(it) { "" } }
        return rows.drop(1).map { r -> normalizeWifi(WifiInput(at(r, "name"), at(r, "password"), at(r, "category"), at(r, "note"))) }
    }

    private fun mapWifiJson(o: Any?): WifiInput {
        if (o !is JSONObject) return normalizeWifi(WifiInput("", "", "", ""))
        fun field(f: String): String {
            val k = o.keys().asSequence().firstOrNull { key(it) in ALIASES.getValue(f) }
            return if (k == null) "" else cell(o.opt(k))
        }
        return normalizeWifi(WifiInput(field("name"), field("password"), field("category"), field("note")))
    }

    /** Đọc file (.csv/.xlsx/.json) → danh sách wifi đã chuẩn hoá (chưa kiểm tra hợp lệ) */
    fun readWifis(bytes: ByteArray): List<WifiInput> = when (val p = parse(bytes, "wifi")) {
        is Parsed.Table -> mapWifiTable(p.rows)
        is Parsed.Json -> {
            val arr = when (val r = p.root) { is JSONArray -> r; is JSONObject -> r.optJSONArray("wifis"); else -> null }
                ?: throw FileError(R.string.file_err_json)
            (0 until arr.length()).map { mapWifiJson(arr.opt(it)) }
        }
    }

    /** Đọc file → danh sách tên danh mục đã chuẩn hoá (chưa kiểm tra hợp lệ) */
    fun readCategories(bytes: ByteArray): List<String> {
        val names: List<String> = when (val p = parse(bytes, "categories")) {
            is Parsed.Table -> {
                if (p.rows.isEmpty()) emptyList() else {
                    val idx = p.rows.first().indexOfFirst { key(it) in CAT_ALIASES }
                    // Không có tiêu đề khớp (file chỉ gồm danh sách tên) → dòng đầu cũng là một danh mục
                    if (idx >= 0) p.rows.drop(1).map { it.getOrElse(idx) { "" } } else p.rows.map { it.getOrElse(0) { "" } }
                }
            }
            is Parsed.Json -> {
                val arr = when (val r = p.root) { is JSONArray -> r; is JSONObject -> r.optJSONArray("categories"); else -> null }
                    ?: throw FileError(R.string.file_err_json_cat)
                (0 until arr.length()).map { i -> arr.opt(i).let { if (it is JSONObject) cell(it.opt("name")) else cell(it) } }
            }
        }
        return names.map { clean(it) }
    }
}
