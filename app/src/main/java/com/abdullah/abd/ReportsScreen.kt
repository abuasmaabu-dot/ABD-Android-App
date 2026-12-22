package com.abdullah.abd

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(database: AbdDatabase, theme: AppTheme) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val date = remember(refresh) { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val report = remember(refresh) { database.dailySummary(date) }
    val shops = remember(refresh) { database.allShops() }
    val expenseLines = listOf(
        "Wi-Fi expenses" to report.wifiExpenses,
        "Petrol expenses" to report.petrolExpenses,
        "Parking expenses" to report.parkingExpenses,
        "Promoters salary" to report.promotersSalary,
        "Promoters commission" to report.promotersCommission,
        "Legacy expenses" to report.otherExpenses
    ).filter { it.second != 0.0 }
    val reportText = remember(report, shops) {
        buildString {
            appendLine("ABD COLLECTS")
            appendLine("DAILY COLLECTION REPORT")
            appendLine("Date: $date")
            appendLine("Cash collector: ABDULLAH")
            appendLine()
            appendLine("Collections: AED " + String.format(Locale.US, "%,.2f", report.collections))
            appendLine("Expenses: AED " + String.format(Locale.US, "%,.2f", report.expenses))
            appendLine("Bonus commission: AED " + String.format(Locale.US, "%,.2f", report.commissions))
            expenseLines.forEach { (label, amount) ->
                appendLine("$label: AED " + String.format(Locale.US, "%,.2f", amount))
            }
            appendLine("Net collection: AED " + String.format(Locale.US, "%,.2f", report.netCollection))
            appendLine("Total pending: AED " + String.format(Locale.US, "%,.2f", report.pendingBalance))
            appendLine()
            appendLine("SHOP PENDING BALANCES")
            shops.forEach { shop ->
                appendLine("${shop.shopName} | POS ${shop.posId} | AED " + String.format(Locale.US, "%,.2f", (shop.totalDue - shop.collection).coerceAtLeast(0.0)))
            }
        }
    }

    Spacer(Modifier.height(22.dp))
    Text("REPORTS & SUMMARY", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, color = theme.accent)
    Text("Daily report", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    Text(date, color = androidx.compose.ui.graphics.Color.Gray, fontSize = 13.sp)
    Spacer(Modifier.height(16.dp))
    Card(colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("ABDULLAH • DAILY COLLECTION", color = theme.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            ReportLine("Total collections", report.collections)
            ReportLine("Total expenses", report.expenses)
            ReportLine("Bonus commission", report.commissions)
            expenseLines.forEach { (label, amount) -> ReportLine(label, amount) }
            HorizontalDivider(Modifier.padding(vertical = 9.dp))
            ReportLine("NET COLLECTION", report.netCollection, true)
            ReportLine("TOTAL PENDING", report.pendingBalance, true)
        }
    }
    Spacer(Modifier.height(14.dp))
    Button(
        onClick = {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "ABD COLLECTS Daily Report - $date")
                putExtra(Intent.EXTRA_TEXT, reportText)
            }
            context.startActivity(Intent.createChooser(send, "Share daily report"))
        },
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = androidx.compose.ui.graphics.Color(0xFF101216))
    ) {
        Icon(Icons.Default.Share, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Share daily report")
    }
    Spacer(Modifier.height(14.dp))
    Text("SHOP-WISE PENDING", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.5.sp, color = theme.accent)
    Spacer(Modifier.height(8.dp))
    androidx.compose.foundation.lazy.LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
        items(shops.size) { index ->
            val shop = shops[index]
            Card(colors = CardDefaults.cardColors(containerColor = theme.panel), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
                Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(shop.shopName, fontWeight = FontWeight.Bold)
                        Text("POS ID: ${shop.posId}", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 11.sp)
                    }
                    Text("AED " + String.format(Locale.US, "%,.2f", (shop.totalDue - shop.collection).coerceAtLeast(0.0)), color = theme.accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReportLine(label: String, amount: Double, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
        Text("AED " + String.format(Locale.US, "%,.2f", amount), fontWeight = FontWeight.Bold)
    }
}
