package com.minhtrong67.streaklogger.core

/** Đọc và ghi CSV theo RFC 4180, tự nhận dấu phân tách (phẩy, chấm phẩy hoặc tab) như PapaParse. */
object Csv {

    /** Bỏ BOM đầu tệp (Excel hay thêm) để tiêu đề cột đầu tiên không bị dính ký tự lạ. */
    private fun stripBom(text: String) = if (text.startsWith("\uFEFF")) text.substring(1) else text

    private fun detectDelimiter(text: String): Char {
        var inQuotes = false
        val counts = mutableMapOf(',' to 0, ';' to 0, '\t' to 0)
        for (ch in text) {
            if (ch == '"') inQuotes = !inQuotes
            else if (!inQuotes) {
                if (ch == '\n' || ch == '\r') break
                if (ch in counts) counts[ch] = counts.getValue(ch) + 1
            }
        }
        return counts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key ?: ','
    }

    /** Tách văn bản thành các dòng, mỗi dòng là danh sách ô. Xử lý ô có dấu nháy, dấu nháy kép "" và xuống dòng trong ô. */
    fun parseRows(raw: String): List<List<String>> {
        val text = stripBom(raw)
        val delimiter = detectDelimiter(text)
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ } else inQuotes = false
                } else cell.append(ch)
            } else when {
                ch == '"' -> inQuotes = true
                ch == delimiter -> { row.add(cell.toString()); cell.setLength(0) }
                ch == '\n' || ch == '\r' -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row.add(cell.toString()); cell.setLength(0)
                    rows.add(row); row = ArrayList()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) { row.add(cell.toString()); rows.add(row) }
        return rows
    }

    /** Dòng đầu là tiêu đề; bỏ dòng trống hoàn toàn. Mỗi bản ghi là map từ tên cột (đã trim) sang giá trị (đã trim). */
    fun parseRecords(text: String): List<Map<String, String>> {
        val rows = parseRows(text).filter { r -> r.any { it.isNotBlank() } }
        if (rows.isEmpty()) return emptyList()
        val headers = rows.first().map { it.trim() }
        return rows.drop(1).map { r ->
            LinkedHashMap<String, String>().also { m ->
                headers.forEachIndexed { idx, h -> m[h] = r.getOrElse(idx) { "" }.trim() }
            }
        }
    }

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' } || value != value.trim()) "\"" + value.replace("\"", "\"\"") + "\"" else value

    /** Ghi CSV dấu phẩy, xuống dòng CRLF. Thêm BOM ở nơi gọi nếu muốn Excel đọc đúng tiếng Việt. */
    fun write(headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { escape(it) })
        rows.forEach { r -> sb.append("\r\n").append(r.joinToString(",") { escape(it) }) }
        return sb.toString()
    }
}
