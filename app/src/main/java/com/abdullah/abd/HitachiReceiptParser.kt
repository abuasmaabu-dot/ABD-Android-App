package com.abdullah.abd

data class HitachiParseResult(
    val counts: Map<Int, Int>,
    val receiptTotal: Double?,
    val noteTotal: Int?,
    val matchedRows: Int
)

object HitachiReceiptParser {
    private val denominations = listOf(5, 10, 20, 50, 100, 200, 500, 1000)
    private val numberPattern = Regex("""(?<![A-Za-z])(?:1[,.]?000|\d{1,3}(?:,\d{3})*)(?:\.\d{1,2})?""")

    fun parse(text: String): HitachiParseResult {
        val normalized = text.replace("AED", " ", ignoreCase = true)
            .replace("DENOMINATION", "DENOM", ignoreCase = true)
            .replace("VALUE COUNTING", " ", ignoreCase = true)
        val totalMatch = Regex("""(?i)TOTAL\s*[:\-]?\s*([\d,]+)?\s+([\d,]+(?:\.\d{1,2})?)""")
            .find(normalized)
        val receiptTotal = totalMatch?.groupValues?.getOrNull(2)?.replace(",", "")?.toDoubleOrNull()
            ?: Regex("""(?i)TOTAL\s*[:\-]?\s*([\d,]+(?:\.\d{1,2})?)""")
                .find(normalized)?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull()

            val header = Regex("""(?i)DENOM(?:INATION)?[\s\S]*?(?:VALUE|AMOUNT)""").find(normalized)
        val afterHeader = if (header != null) normalized.substring(header.range.last + 1) else normalized
        val body = afterHeader.substring(0, Regex("(?i)TOTAL").find(afterHeader)?.range?.first ?: afterHeader.length)
        val tokens = numberPattern.findAll(body).mapNotNull {
            val raw = it.value
            if (raw == "1.000" || raw == "1,000") 1000.0
            else raw.replace(",", "").toDoubleOrNull()
        }.toList()
        val counts = mutableMapOf<Int, Int>()
        var rows = 0
        var i = 0
        while (i + 2 < tokens.size) {
            val denomValue = tokens[i].toInt()
            if (tokens[i] == denomValue.toDouble() && denomValue in denominations) {
                val count = tokens[i + 1].toInt()
                val amount = tokens[i + 2]
                if (count >= 0 && amount == denomValue * count.toDouble()) {
                    counts[denomValue] = count
                    rows++
                    i += 3
                    continue
                }
            }
            i++
        }
        return HitachiParseResult(counts, receiptTotal, counts.values.sum().takeIf { rows > 0 }, rows)
    }
}
