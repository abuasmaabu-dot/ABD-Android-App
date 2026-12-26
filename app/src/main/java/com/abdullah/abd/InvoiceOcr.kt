package com.abdullah.abd

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.concurrent.TimeUnit

internal data class InvoicePreview(
    val pos: String,
    val invoice: String,
    val shop: String,
    val customer: String,
    val date: LocalDate,
    val from: LocalDate,
    val to: LocalDate,
    val sales: BigDecimal,
    val commission: BigDecimal,
    val redeem: BigDecimal,
    val due: BigDecimal
)

internal object InvoiceOcr {
    private data class Word(val text: String, val x: Double, val y: Double)
    private val format = DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val datePattern = Regex("""\d{2}-\d{2}-\d{4}""")

    // Call on an IO dispatcher. A private temporary copy supports non-seekable document providers.
    fun read(context: Context, uri: Uri): InvoicePreview {
        val file = File.createTempFile("invoice-", ".pdf", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        require(total <= 20L * 1024 * 1024) { "PDF exceeds 20 MB" }
                        output.write(buffer, 0, n)
                    }
                }
            } ?: error("Cannot open PDF")
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = try { PdfRenderer(fd) } catch (e: Exception) { fd.close(); throw e }
            renderer.use { pdf ->
                require(pdf.pageCount == 1) { "Expected one statement per PDF" }
                pdf.openPage(0).use { page ->
                    val width = 1800
                    val height = (width.toDouble() * page.height / page.width).toInt()
                    require(height in 1000..3500) { "Unexpected PDF page dimensions" }
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                        try {
                            val result = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)), 45, TimeUnit.SECONDS)
                            val words = result.textBlocks.flatMap { block ->
                                block.lines.flatMap { line -> line.elements.mapNotNull { e ->
                                    e.boundingBox?.let { b -> Word(e.text, b.exactCenterX() / width.toDouble(), b.exactCenterY() / width.toDouble()) }
                                } }
                            }
                            return parse(words, result.text)
                        } finally { recognizer.close() }
                    } finally { bitmap.recycle() }
                }
            }
        } finally { file.delete() }
    }

    private fun parse(words: List<Word>, raw: String): InvoicePreview {
        val normalized = raw.lowercase(java.util.Locale.ROOT).replace(Regex("""\s+"""), " ")
        require(listOf("statement of account", "machine ref", "total sale", "total due as per statement").all { normalized.contains(it) }) {
            "Unrecognized statement layout"
        }
        // Coordinates relative to page width, calibrated against both supplied statement variants.
        fun row(y: Double, left: Double, right: Double): String =
            words.filter { kotlin.math.abs(it.y - y) < 0.017 && it.x in left..right }
                .sortedBy { it.x }.joinToString(" ") { it.text }.trim()
        fun identifier(y: Double, label: String): String {
            val candidates = row(y, .44, .69).split(Regex("""\s+""")).filter { it.matches(Regex("""\d{3,12}""")) }
            require(candidates.size == 1) { "Cannot read $label" }
            return candidates.single()
        }
        fun amount(y: Double, label: String): BigDecimal {
            val value = row(y, .875, .985).replace(" ", "").replace(",", "").replace('−', '-')
            require(value.matches(Regex("""-?\d+\.\d{2}"""))) { "Cannot read $label: $value" }
            return value.toBigDecimal()
        }
        val invoice = identifier(.154, "invoice number")
        val pos = identifier(.250, "machine reference")
        val shop = row(.154, .025, .44)
        val customer = row(.346, .025, .44)
        require(shop.isNotBlank() && customer.isNotBlank()) { "Missing shop details" }
        val dates = datePattern.findAll(row(.154, .65, .98)).map { it.value }.toList()
        require(dates.size == 1) { "Cannot read invoice date" }
        val date = LocalDate.parse(dates.single(), format)
        val period = datePattern.findAll(row(.346, .44, .98)).map { LocalDate.parse(it.value, format) }.toList()
        require(period.size == 2 && period[0].plusDays(6) == period[1] && period[1].plusDays(1) == date && date.dayOfWeek == java.time.DayOfWeek.FRIDAY) {
            "Unexpected weekly invoice dates"
        }
        val sales = amount(.454, "total sales")
        val commission = amount(.502, "commission")
        val redeem = amount(.550, "redeemed amount")
        val online = amount(.598, "online redeem commission")
        val referral = amount(.646, "referral bonus")
        val net = amount(.694, "net amount")
        val old = amount(.738, "old balance")
        val charges = amount(.778, "other charges")
        val incentive = amount(.818, "incentive")
        val due = amount(.858, "total due")
        require(listOf(sales, commission, redeem, online, referral).all { it.signum() >= 0 }) { "Unexpected negative sales or deduction" }
        require((sales - commission - redeem - online - referral).compareTo(net) == 0) { "Net amount does not reconcile" }
        require((net + old + charges - incentive).compareTo(due) == 0) { "Total due does not reconcile" }
        return InvoicePreview(pos, invoice, shop, customer, date, period[0], period[1], sales, commission, redeem, due)
    }
}
