package com.abdullah.abd

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private data class ReportTable(val title: String, val headers: List<String>, val widths: List<Float>, val numeric: Set<Int>, val rows: List<List<String>>)
private data class ReportContent(val title: String, val subtitle: String, val tables: List<ReportTable>, val note: String = "") {
    fun asText(): String = buildString {
        appendLine("ABD COLLECTS")
        appendLine(title)
        appendLine(subtitle)
        if (note.isNotBlank()) appendLine(note)
        tables.forEach { table ->
            appendLine()
            appendLine(table.title)
            appendLine(table.headers.joinToString(" | "))
            table.rows.forEach { appendLine(it.joinToString(" | ")) }
        }
    }
}
private val reportNames = listOf("Daily collection", "Daily cash submission", "Daily expense", "Weekly collection", "Weekly pending shops", "Weekly cash submission", "Week closing", "Monthly WiFi expense", "Regular bonus commission", "Special target bonus")
private val reportColors = linkedMapOf("Classic Blue" to 0xFFDCE5EF, "Soft Grey" to 0xFFE3E3E3, "Warm Excel" to 0xFFF5C8AE)
private fun reportAmount(n: Double): String = String.format(Locale.US, "%,.2f", n)

private fun makeReport(database: AbdDatabase, index: Int, today: LocalDate, week: String): ReportContent {
    val start = when (index) { 0,1,2 -> today.toString(); 7 -> today.withDayOfMonth(1).toString(); else -> week }
    val end = if (index in 0..2 || index == 7) today.toString() else LocalDate.parse(week).plusDays(6).toString()
    val shops = database.allShops().associateBy { it.posId }
    val tables = mutableListOf<ReportTable>()
    var note = ""
    fun ledger(kind: String) = database.reportLedger(kind, start, end)
    fun byPos(rows: List<List<String>>, posColumn: Int, amountColumn: Int): Map<String, Double> =
        rows.groupBy { it[posColumn] }.mapValues { (_, entries) -> entries.sumOf { it[amountColumn].toDouble() } }
    fun name(pos: String) = shops[pos]?.shopName ?: pos.ifBlank { "General" }
    fun summary(rows: List<Pair<String, Double>>) {
        tables.add(ReportTable("SUMMARY", listOf("DESCRIPTION","AMOUNT (AED)"), listOf(0.68f,0.32f), setOf(1), rows.map { listOf(it.first,reportAmount(it.second)) }))
    }
    when (index) {
        0,3 -> {
            val payments = byPos(ledger("collection"),1,2)
            val regular = byPos(ledger("regular"),1,2)
            val special = byPos(ledger("special"),1,2)
            val wifi = byPos(ledger("wifi"),1,2)
            val showSpecial = special.values.any { it != 0.0 }
            val pos = (payments.keys + regular.keys + special.keys + wifi.keys).filter { it.isNotBlank() }.distinct().sortedBy { name(it).lowercase(Locale.ROOT) }
            val active = database.activeWeek()
            val dueAvailable = active != null && start >= active && end <= LocalDate.parse(active).plusDays(6).toString()
            val headers = listOf("POS","STORE NAME","TOTAL DUE","COLLECTION","REG. BONUS","WI-FI") + if (showSpecial) listOf("SPECIAL") else emptyList()
            val widths = if (showSpecial) listOf(.10f,.30f,.12f,.13f,.12f,.11f,.12f) else listOf(.11f,.34f,.14f,.15f,.14f,.12f)
            val rows = pos.map { id ->
                listOf(id,name(id),if (dueAvailable) shops[id]?.let { reportAmount(it.totalDue) } ?: "-" else "-",reportAmount(payments[id] ?: 0.0),reportAmount(regular[id] ?: 0.0),reportAmount(wifi[id] ?: 0.0)) +
                    if (showSpecial) listOf(reportAmount(special[id] ?: 0.0)) else emptyList()
            }
            tables.add(ReportTable("SHOP COLLECTIONS",headers,widths,(2 until headers.size).toSet(),rows))
            val days = generateSequence(LocalDate.parse(start)) { it.plusDays(1) }.takeWhile { !it.isAfter(LocalDate.parse(end)) }.map { database.dailySummary(it.toString()) }.toList()
            val reg = regular.values.sum()
            val spec = special.values.sum()
            val otherCommission = days.sumOf { it.commissions } - reg - spec
            val totals = mutableListOf("TOTAL COLLECTION" to days.sumOf { it.collections }, "REGULAR COMMISSION PAID" to reg)
            if (showSpecial) totals.add("SPECIAL TARGET BONUS PAID" to spec)
            if (kotlin.math.abs(otherCommission) > 0.005) totals.add("OTHER COMMISSION PAID" to otherCommission)
            totals.add("EXPENSES" to days.sumOf { it.expenses })
            totals.add("NET AMOUNT" to days.sumOf { it.netCollection })
            summary(totals)
            val expenses = ledger("expense").groupBy { it[1] }.mapValues { (_, entries) -> entries.sumOf { it[3].toDouble() } }.filterValues { kotlin.math.abs(it) > 0.005 }
            if (expenses.isNotEmpty()) tables.add(ReportTable("EXPENSE DETAILS",listOf("CATEGORY","AMOUNT (AED)"),listOf(.68f,.32f),setOf(1),expenses.toSortedMap().map { listOf(it.key,reportAmount(it.value)) }))
            note = if (dueAvailable) "Total due is the current active-week statement balance; collection is for the selected period." else "Historical statement dues are not available in this report. Collection uses recorded transaction dates."
        }
        1,5 -> {
            val rows = ledger("cash")
            tables.add(ReportTable("CASH SUBMISSIONS",listOf("DATE","EXPECTED","SUBMITTED","SHORTAGE / (EXTRA)"),listOf(.25f,.25f,.25f,.25f),setOf(1,2,3),rows.map { r -> listOf(r[0],reportAmount(r[1].toDouble()),reportAmount(r[2].toDouble()),reportAmount(r[1].toDouble()-r[2].toDouble())) }))
            rows.map { it[0] }.distinct().forEach { date ->
                database.savedCashSubmission(date)?.let { saved ->
                    val denom = saved.counts.toSortedMap().map { (value,count) -> listOf(value.toString(),count.toString(),reportAmount(value.toDouble()*count)) }
                    tables.add(ReportTable("DENOMINATIONS • $date",listOf("NOTE (AED)","COUNT","AMOUNT (AED)"),listOf(.33f,.30f,.37f),setOf(0,1,2),denom))
                }
            }
            summary(listOf("EXPECTED" to rows.sumOf { it[1].toDouble() }, "SUBMITTED" to rows.sumOf { it[2].toDouble() }, "NET SHORTAGE / (EXTRA)" to rows.sumOf { it[1].toDouble()-it[2].toDouble() }))
            note = "Submission amounts are recorded cash. Shortage settlement allocations are tracked separately."
        }
        4,6 -> {
            val rows = shops.values.filter { index == 6 || it.totalDue-it.collection > .005 }.sortedBy { it.shopName.lowercase(Locale.ROOT) }
            tables.add(ReportTable("SHOP BALANCES",listOf("POS","STORE / AREA","DUE","COLLECTION","BALANCE"),listOf(.10f,.39f,.17f,.17f,.17f),setOf(2,3,4),rows.map { listOf(it.posId,it.shopName + if (it.area.isBlank()) "" else " / "+it.area,reportAmount(it.totalDue),reportAmount(it.collection),reportAmount(it.totalDue-it.collection)) }))
            summary(listOf("TOTAL DUE" to rows.sumOf { it.totalDue }, "COLLECTION" to rows.sumOf { it.collection }, "POSITIVE PENDING" to rows.sumOf { (it.totalDue-it.collection).coerceAtLeast(0.0) }, "CREDIT BALANCES" to rows.sumOf { (it.collection-it.totalDue).coerceAtLeast(0.0) }))
            note = "Current active-week snapshot. Week status: " + if (database.isActiveWeekClosed()) "CLOSED" else "OPEN"
        }
        2 -> {
            val rows = ledger("expense")
            tables.add(ReportTable("EXPENSE LEDGER",listOf("DATE","CATEGORY","STORE / POS","AMOUNT"),listOf(.20f,.25f,.35f,.20f),setOf(3),rows.map { listOf(it[0],it[1],name(it[2]),reportAmount(it[3].toDouble())) }))
            summary(listOf("TOTAL EXPENSES" to rows.sumOf { it[3].toDouble() }))
        }
        else -> {
            val kind = when (index) { 7 -> "wifi"; 8 -> "regular"; else -> "special" }
            val rows = ledger(kind)
            tables.add(ReportTable("PAYMENT LEDGER",listOf("DATE","POS / STORE","REFERENCE","AMOUNT"),listOf(.20f,.31f,.31f,.18f),setOf(3),rows.map { listOf(it[0],it[1]+" "+name(it[1]),it[3],reportAmount(it[2].toDouble())) }))
            summary(listOf("TOTAL PAID" to rows.sumOf { it[2].toDouble() }))
        }
    }
    return ReportContent(reportNames[index].uppercase(Locale.US),"$start to $end | ABDULLAH | AED",tables,note)
}

private fun exportTablePdf(report: ReportContent, headerColor: Int, output: OutputStream) {
    val doc = PdfDocument()
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val left = 28f
    val width = 539f
    val bottom = 790f
    var number = 0
    var y = 0f
    var page: PdfDocument.Page? = null
    fun canvas(): Canvas = requireNotNull(page).canvas
    fun textStyle(bold: Boolean, size: Float) {
        p.color = android.graphics.Color.BLACK
        p.textSize = size
        p.typeface = if (bold) Typeface.create(Typeface.SANS_SERIF,Typeface.BOLD) else Typeface.create(Typeface.SANS_SERIF,Typeface.NORMAL)
    }
    fun wrap(value: String, available: Float): List<String> {
        if (value.isBlank()) return listOf("")
        val out = mutableListOf<String>()
        var remaining = value.trim()
        while (remaining.isNotEmpty()) {
            val count = p.breakText(remaining,true,available,null).coerceAtLeast(1)
            if (count >= remaining.length) { out.add(remaining); break }
            val space = remaining.lastIndexOf(' ',count-1)
            val cut = if (space > 0) space else count
            out.add(remaining.take(cut))
            remaining = remaining.drop(cut).trimStart()
        }
        return out
    }
    fun finish() {
        page?.let { current ->
            textStyle(false,8f)
            current.canvas.drawText("ABD COLLECTS  |  Page $number",left,818f,p)
            doc.finishPage(current)
        }
        page = null
    }
    fun newPage() {
        finish()
        number++
        page = doc.startPage(PdfDocument.PageInfo.Builder(595,842,number).create())
        p.color = headerColor
        canvas().drawRect(left,25f,left+width,61f,p)
        textStyle(true,15f)
        canvas().drawText("ABD COLLECTS",left+9f,48f,p)
        textStyle(true,12f)
        canvas().drawText(report.title,left,80f,p)
        textStyle(false,9f)
        canvas().drawText(report.subtitle,left,95f,p)
        y = 109f
    }
    fun row(table: ReportTable, values: List<String>, header: Boolean = false, checkBreak: Boolean = true) {
        val bold = header || table.title == "SUMMARY" && values.firstOrNull() == "NET AMOUNT"
        textStyle(bold,if(header) 8f else 8.5f)
        val rowWidth = if(table.title == "EXPENSE DETAILS") width*.60f else width
        val chunks = table.headers.indices.map { col -> wrap(values.getOrElse(col){""},rowWidth*table.widths[col]-8f) }
        val height = maxOf(20f,(chunks.maxOfOrNull { it.size } ?: 1)*11f+7f)
        if (checkBreak && y+height>bottom) {
            newPage()
            textStyle(true,9f)
            canvas().drawText(table.title+" (CONT.)",left,y+11f,p)
            y+=17f
            // Table header on each continuation page.
            val headerChunks = table.headers.indices.map { col -> wrap(table.headers[col],rowWidth*table.widths[col]-8f) }
            val hh = maxOf(20f,headerChunks.maxOf { it.size }*11f+7f)
            p.color = headerColor; canvas().drawRect(left,y,left+rowWidth,y+hh,p)
            textStyle(true,8f)
            var hx = left
            headerChunks.forEachIndexed { col, lines ->
                lines.forEachIndexed { line, value -> canvas().drawText(value,hx+4f,y+10f+line*11f,p) }
                hx += rowWidth*table.widths[col]
            }
            y+=hh
            textStyle(bold,if(header) 8f else 8.5f)
        }
        if (header || bold) { p.color = headerColor; canvas().drawRect(left,y,left+rowWidth,y+height,p) }
        textStyle(bold,if(header) 8f else 8.5f)
        var x = left
        chunks.forEachIndexed { col, lines ->
            val cw = rowWidth*table.widths[col]
            lines.forEachIndexed { line, value ->
                val tx = if(col in table.numeric && !header) x+cw-4f-p.measureText(value) else x+4f
                canvas().drawText(value,tx,y+11f+line*11f,p)
            }
            p.color = 0xFFD5D9DF.toInt(); p.strokeWidth = .4f
            canvas().drawLine(x,y,x,y+height,p)
            p.color = android.graphics.Color.BLACK
            x += cw
        }
        p.color=0xFFD5D9DF.toInt()
        canvas().drawLine(left+rowWidth,y,left+rowWidth,y+height,p)
        canvas().drawLine(left,y+height,left+rowWidth,y+height,p)
        y+=height
    }
    try {
        newPage()
        if (report.note.isNotBlank()) {
            textStyle(false,8f)
            wrap(report.note,width).forEach { canvas().drawText(it,left,y,p); y+=11f }
            y+=7f
        }
        report.tables.forEach { table ->
            if(y+70f>bottom) newPage()
            textStyle(true,10f); canvas().drawText(table.title,left,y+11f,p); y+=17f
            row(table,table.headers,true,false)
            if(table.rows.isEmpty()) row(table,listOf("No entries"))
            else table.rows.forEach { row(table,it) }
            y+=13f
        }
        finish()
        doc.writeTo(output)
    } finally { doc.close() }
}

@Composable
fun ColumnScope.ReportsScreen(database: AbdDatabase, theme: AppTheme) {
    val context = LocalContext.current
    val today = LocalDate.now(ZoneId.of("Asia/Dubai"))
    val week = database.activeWeek() ?: today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.FRIDAY)).toString()
    val prefs = remember { context.getSharedPreferences("abd_settings",android.content.Context.MODE_PRIVATE) }
    var template by remember { mutableStateOf(prefs.getString("report_template","Classic Blue").orEmpty().takeIf { it in reportColors } ?: "Classic Blue") }
    var selected by remember { mutableStateOf<Int?>(null) }
    var report by remember { mutableStateOf<ReportContent?>(null) }
    var savedUri by remember { mutableStateOf<Uri?>(null) }
    var message by remember { mutableStateOf("") }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) try {
            val current = report ?: error("No report selected")
            context.contentResolver.openOutputStream(uri)?.use { exportTablePdf(current,reportColors.getValue(template).toInt(),it) } ?: error("Cannot open output")
            savedUri = uri
            message = "PDF saved."
        } catch (e: Exception) { message = e.message ?: "PDF export failed" }
    }
    Spacer(Modifier.height(10.dp))
    Text("Reports Center",fontSize=23.sp,fontWeight=FontWeight.Bold)
    if(selected == null) {
        Text("Select a report • A4 printable tables",fontSize=12.sp,color=theme.accent)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(vertical=8.dp)) {
            items(reportNames.indices.toList()) { index ->
                if(index in listOf(0,3,7,8)) Text(when(index){0->"DAILY";3->"WEEKLY";7->"MONTHLY";else->"BONUS"},fontSize=11.sp,fontWeight=FontWeight.Bold,color=theme.accent,modifier=Modifier.padding(top=7.dp))
                Button(onClick={
                    try { report=makeReport(database,index,today,week); selected=index; savedUri=null; message="" }
                    catch(e:Exception){message=e.message ?: "Report failed"}
                },modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(10.dp),colors=ButtonDefaults.buttonColors(containerColor=theme.panel,contentColor=MaterialTheme.colorScheme.onSurface)) {
                    Text(reportNames[index],Modifier.weight(1f),fontSize=13.sp)
                    Text("›",fontSize=20.sp,color=theme.accent)
                }
            }
        }
    } else {
        TextButton(onClick={selected=null;report=null;savedUri=null;message=""}) { Text("Back to reports") }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            reportColors.keys.forEach { choice ->
                FilterChip(selected=template==choice,onClick={template=choice;prefs.edit().putString("report_template",choice).apply();savedUri=null},label={Text(choice,fontSize=11.sp)})
            }
        }
        val current = report
        if(current != null) {
            val tint = Color(reportColors.getValue(template))
            Surface(Modifier.weight(1f).fillMaxWidth(),color=Color.White) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("ABD COLLECTS",modifier=Modifier.fillMaxWidth().background(tint).padding(10.dp),color=Color.Black,fontSize=17.sp,fontWeight=FontWeight.Bold,fontStyle=FontStyle.Normal)
                    Text(current.title,color=Color.Black,fontSize=13.sp,fontWeight=FontWeight.Bold,fontStyle=FontStyle.Normal)
                    Text(current.subtitle,color=Color.DarkGray,fontSize=10.sp,fontStyle=FontStyle.Normal)
                    if(current.note.isNotBlank()) Text(current.note,color=Color.DarkGray,fontSize=10.sp,fontStyle=FontStyle.Normal)
                    current.tables.forEach { table ->
                        Text(table.title,color=Color.Black,fontSize=11.sp,fontWeight=FontWeight.Bold,fontStyle=FontStyle.Normal)
                        val scroll = rememberScrollState()
                        Column(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
                            val tableWidth = if (table.headers.size>4) 570.dp else 330.dp
                            @Composable fun TableRow(values:List<String>,header:Boolean) {
                                Row(Modifier.width(tableWidth).background(if(header || table.title=="SUMMARY" && values.firstOrNull()=="NET AMOUNT") tint else Color.White)) {
                                    table.headers.indices.forEach { col ->
                                        Text(values.getOrElse(col){""},Modifier.weight(table.widths[col]).padding(horizontal=4.dp,vertical=5.dp),color=Color.Black,fontSize=10.sp,fontWeight=if(header) FontWeight.Bold else FontWeight.Normal,fontStyle=FontStyle.Normal,textAlign=if(col in table.numeric && !header) TextAlign.End else TextAlign.Start)
                                    }
                                }
                                HorizontalDivider(Modifier.width(tableWidth),color=Color(0xFFD5D9DF))
                            }
                            TableRow(table.headers,true)
                            if(table.rows.isEmpty()) TableRow(listOf("No entries"),false) else table.rows.forEach { TableRow(it,false) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(onClick={picker.launch("ABD-"+reportNames[selected!!].replace(' ','-')+"-$today.pdf")},modifier=Modifier.weight(1f)) { Text("Save PDF") }
                OutlinedButton(onClick={
                    val uri=savedUri
                    val intent=Intent(Intent.ACTION_SEND).apply {
                        if(uri!=null){type="application/pdf";putExtra(Intent.EXTRA_STREAM,uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)}
                        else {type="text/plain";putExtra(Intent.EXTRA_TEXT,current.asText())}
                    }
                    context.startActivity(Intent.createChooser(intent,"Share report"))
                },modifier=Modifier.weight(1f)) { Text(if(savedUri!=null)"Share PDF" else "Share text") }
            }
        }
    }
    if(message.isNotBlank()) Text(message,fontSize=12.sp,color=theme.accent)
}
