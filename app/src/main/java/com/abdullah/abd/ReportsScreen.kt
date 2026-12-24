package com.abdullah.abd

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@Composable
fun ColumnScope.ReportsScreen(database: AbdDatabase, theme: AppTheme) {
    val context = LocalContext.current
    val today = LocalDate.now(ZoneId.of("Asia/Dubai"))
    val week = database.activeWeek() ?: today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.FRIDAY)).toString()
    val names = listOf("Daily collection", "Daily cash submission", "Daily expense", "Weekly collection", "Weekly pending shops", "Weekly cash submission", "Week closing", "Monthly WiFi expense", "Regular bonus commission", "Special target bonus")
    var selected by remember { mutableStateOf<Int?>(null) }
    var report by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var template by remember { mutableStateOf("Classic Blue") }
    val colors = mapOf("Classic Blue" to 0xFFDCE5EF, "Soft Grey" to 0xFFE3E3E3, "Warm Excel" to 0xFFF5C8AE)
    val pdfPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                val doc = android.graphics.pdf.PdfDocument()
                try {
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                    report.lines().chunked(47).forEachIndexed { index, lines ->
                        val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,index+1).create())
                        val canvas = page.canvas
                        paint.color = colors[template]!!.toInt()
                        canvas.drawRect(28f,28f,567f,65f,paint)
                        paint.color = android.graphics.Color.BLACK
                        paint.textSize = 14f
                        canvas.drawText("ABD COLLECTS",36f,51f,paint)
                        paint.textSize = 9f
                        lines.forEachIndexed { row, line ->
                            val clipped = if (line.length > 105) line.take(102)+"..." else line
                            canvas.drawText(clipped,30f,83f+row*15f,paint)
                        }
                        canvas.drawText("Page ${index+1}",510f,820f,paint)
                        doc.finishPage(page)
                    }
                    doc.writeTo(output)
                } finally { doc.close() }
            } ?: error("Cannot open output")
            error = "PDF saved."
        } catch (e: Exception) { error = e.message ?: "PDF export failed" }
    }
    fun amount(n: Double) = String.format(Locale.US,"%,.2f",n)
    fun buildReport(index: Int): String {
        val start = when(index) { 0,1,2 -> today.toString(); 7 -> today.withDayOfMonth(1).toString(); else -> week }
        val end = if(index in 0..2 || index == 7) today.toString() else LocalDate.parse(week).plusDays(6).toString()
        val kind = when(index) { 0,3 -> "collection"; 1,5 -> "cash"; 2 -> "expense"; 7 -> "wifi"; 8 -> "regular"; 9 -> "special"; else -> "" }
        return buildString {
            appendLine(names[index].uppercase(Locale.US))
            appendLine("$start to $end | ABDULLAH | AED")
            appendLine()
            if (index == 4 || index == 6) {
                appendLine("Current active-week shop balances (not archived)")
                appendLine("POS | SHOP | DUE | COLLECTION | PENDING")
                database.allShops().filter { index == 6 || it.totalDue-it.collection > 0.005 }.forEach {
                    appendLine("${it.posId} | ${it.shopName} | ${amount(it.totalDue)} | ${amount(it.collection)} | ${amount((it.totalDue-it.collection).coerceAtLeast(0.0))}")
                }
                appendLine("Week closed: ${database.isActiveWeekClosed()}")
            } else {
                appendLine(when(kind) {
                    "collection" -> "DATE | POS | COLLECTION"
                    "cash" -> "DATE | EXPECTED | SUBMITTED | SHORTAGE"
                    "expense" -> "DATE | CATEGORY | POS | AMOUNT"
                    else -> "DATE | POS | AMOUNT | REFERENCE"
                })
                val rows = database.reportLedger(kind,start,end)
                rows.forEach { appendLine(it.joinToString(" | ")) }
                if (rows.isEmpty()) appendLine("No entries")
                if (kind == "collection") {
                    val days = generateSequence(LocalDate.parse(start)) { it.plusDays(1) }.takeWhile { !it.isAfter(LocalDate.parse(end)) }.map { database.dailySummary(it.toString()) }.toList()
                    appendLine()
                    appendLine("TOTAL COLLECTION: " + amount(days.sumOf { it.collections }))
                    appendLine("TOTAL COMMISSION: " + amount(days.sumOf { it.commissions }))
                    appendLine("EXPENSES: " + amount(days.sumOf { it.expenses }))
                    appendLine("NET AMOUNT: " + amount(days.sumOf { it.netCollection }))
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Text("Reports Center", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    if (selected == null) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(names.indices.toList()) { index ->
                OutlinedButton(onClick = {
                    try { report = buildReport(index); selected = index; error = "" }
                    catch (e: Exception) { error = e.message ?: "Report failed" }
                }, modifier = Modifier.fillMaxWidth()) { Text(names[index]) }
            }
        }
    } else {
        TextButton(onClick = { selected = null }) { Text("Back to reports") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            colors.keys.forEach { name -> FilterChip(selected = template == name, onClick = { template = name }, label = { Text(name, fontSize = 10.sp) }) }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), color = androidx.compose.ui.graphics.Color.White) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                Text("ABD COLLECTS", color = androidx.compose.ui.graphics.Color.Black, fontWeight = FontWeight.Bold)
                Text(report, color = androidx.compose.ui.graphics.Color.Black, fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { pdfPicker.launch("ABD-${names[selected!!].replace(' ','-')}-$today.pdf") }, modifier = Modifier.weight(1f)) { Text("Save PDF") }
            OutlinedButton(onClick = {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT,report) },"Share report"))
            }, modifier = Modifier.weight(1f)) { Text("Share text") }
        }
    }
    if (error.isNotBlank()) Text(error, fontSize = 12.sp, color = theme.accent)
}
