package com.abdullah.abd

import com.abdullah.abd.data.ShopRecord
import java.io.InputStream
import java.util.zip.ZipInputStream
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

internal object WeeklyExcel {
    private fun readRows(input: InputStream): List<Map<String, String>> {
        val entries = mutableMapOf<String, ByteArray>()
        var total = 0L
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "xl/sharedStrings.xml" || entry.name == "xl/worksheets/sheet1.xml") {
                    val out = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val n = zip.read(buffer)
                        if (n < 0) break
                        total += n
                        require(total <= 16L * 1024 * 1024) { "Spreadsheet is too large" }
                        out.write(buffer, 0, n)
                    }
                    entries[entry.name] = out.toByteArray()
                }
                zip.closeEntry()
            }
        }
        fun parser(bytes: ByteArray) = Xml.newPullParser().apply { setInput(bytes.inputStream(), "UTF-8") }
        val strings = mutableListOf<String>()
        entries["xl/sharedStrings.xml"]?.let { bytes ->
            val p = parser(bytes)
            var value = StringBuilder()
            while (p.eventType != XmlPullParser.END_DOCUMENT) {
                if (p.eventType == XmlPullParser.START_TAG && p.name == "si") value = StringBuilder()
                if (p.eventType == XmlPullParser.START_TAG && p.name == "t") value.append(p.nextText())
                if (p.eventType == XmlPullParser.END_TAG && p.name == "si") strings.add(value.toString())
                p.next()
            }
        }
        val p = parser(entries["xl/worksheets/sheet1.xml"] ?: error("First worksheet not found"))
        val rows = mutableListOf<Map<String, String>>()
        var row = mutableMapOf<String, String>()
        var col = ""
        var type = ""
        var value = ""
        while (p.eventType != XmlPullParser.END_DOCUMENT) {
            if (p.eventType == XmlPullParser.START_TAG) when (p.name) {
                "row" -> row = mutableMapOf()
                "c" -> { col = (p.getAttributeValue(null, "r") ?: "").takeWhile { it.isLetter() }; type = p.getAttributeValue(null, "t") ?: ""; value = "" }
                "v", "t" -> value += p.nextText()
            }
            if (p.eventType == XmlPullParser.END_TAG) when (p.name) {
                "c" -> if (col.isNotEmpty()) row[col] = if (type == "s") strings[value.toInt()] else value
                "row" -> rows.add(row.toMap())
            }
            p.next()
        }
        return rows
    }

    fun read(input: InputStream): List<ShopRecord> {
        val rows = readRows(input)
        fun norm(s: String) = s.trim().uppercase(java.util.Locale.US).replace(Regex("\\s+"), " ")
        val headerIndex = rows.indexOfFirst { row -> row.values.map(::norm).containsAll(listOf("STORE NAME", "POS NO", "TOTAL DUE")) }
        require(headerIndex >= 0) { "Required columns: STORE NAME, POS NO, TOTAL DUE" }
        val headers = rows[headerIndex].entries.associate { norm(it.value) to it.key }
        val result = rows.drop(headerIndex + 1).mapNotNull { r ->
            val pos = r[headers["POS NO"]].orEmpty().trim().removeSuffix(".0")
            val name = r[headers["STORE NAME"]].orEmpty().trim()
            if (pos.isBlank() && (name.isBlank() || norm(name) in listOf("TOTAL", "SUM", "GRAND TOTAL"))) null
            else {
                require(pos.matches(Regex("[0-9]+")) && name.isNotBlank()) { "Invalid shop row: $name / $pos" }
                val due = r[headers["TOTAL DUE"]].orEmpty().replace(",", "").trim().toDoubleOrNull()
                require(due != null && due.isFinite()) { "Invalid TOTAL DUE for POS $pos" }
                ShopRecord(pos, name, "ABDULLAH", due)
            }
        }
        require(result.isNotEmpty() && result.map { it.posId }.distinct().size == result.size) { "Empty file or duplicate POS IDs" }
        return result
    }
    data class CollectionRow(val pos: String, val name: String, val amount: Double, val expense: Double)
    fun readCollections(input: InputStream): List<CollectionRow> {
        val rows = readRows(input)
        fun norm(s: String) = s.trim().uppercase(java.util.Locale.US)
        val index = rows.indexOfFirst { r -> r.values.map(::norm).containsAll(listOf("STORE NAME", "COLLECTION")) }
        require(index >= 0) { "Required columns: STORE NAME and COLLECTION" }
        val headers = rows[index].entries.associate { norm(it.value) to it.key }
        fun amount(r: Map<String,String>, key: String): Double {
            val raw = r[headers[key]].orEmpty().trim().replace(",", "")
            if (raw.isBlank()) return 0.0
            return raw.toDoubleOrNull()?.takeIf { it.isFinite() } ?: error("Invalid $key: $raw")
        }
        val result = rows.drop(index+1).mapNotNull { r ->
            val name = r[headers["STORE NAME"]].orEmpty().trim()
            if (name.isBlank() || norm(name) in listOf("TOTAL","SUM","GRAND TOTAL")) null
            else {
                val collection = amount(r,"COLLECTION")
                val expense = amount(r,"EXPENSE")
                if (collection == 0.0 && expense == 0.0) null
                else CollectionRow(r[headers["POS NO"]].orEmpty().trim().removeSuffix(".0"),name,collection,expense)
            }
        }
        require(result.isNotEmpty()) { "No completed collection entries found" }
        return result
    }
}
