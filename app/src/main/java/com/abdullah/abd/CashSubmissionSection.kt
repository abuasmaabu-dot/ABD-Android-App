package com.abdullah.abd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CashSubmissionSection(database: AbdDatabase, theme: AppTheme, onMessage: (String) -> Unit) {
    val denominations = listOf(5, 10, 20, 50, 100, 200, 500, 1000)
    val counts = remember { mutableStateMapOf<Int, String>().apply { denominations.forEach { put(it, "0") } } }
    val date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US))
    val expected = database.dailySummary(date.replace("/", "-")).netCollection
    var saved by remember(date) { mutableStateOf(database.hasCashSubmission(date.replace("/", "-"))) }
    var review by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var showPrevious by remember { mutableStateOf(false) }
    val previous = remember(saved, date) { database.outstandingShortages().filter { it.date < date.replace("/", "-") } }
    val previousTotal = previous.sumOf { it.remaining }

    val cashTotal = denominations.sumOf { d -> d.toDouble() * (counts[d]?.toIntOrNull() ?: 0) }
    val noteTotal = denominations.sumOf { counts[it]?.toIntOrNull() ?: 0 }
    val shortage = expected - cashTotal

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("CASH RECONCILIATION", color = theme.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Submission date"); Text(date, fontWeight = FontWeight.Bold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Total Amount", fontSize = 14.sp, fontWeight = FontWeight.Bold); Text(String.format(Locale.US, "AED %,.2f", expected), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Submitted Amount", fontSize = 14.sp, fontWeight = FontWeight.Bold); Text(String.format(Locale.US, "AED %,.2f", cashTotal), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (shortage < 0) "SURPLUS" else "SHORTAGE", fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "AED %,.2f", kotlin.math.abs(shortage)), fontWeight = FontWeight.ExtraBold, color = if (shortage == 0.0) theme.accent else MaterialTheme.colorScheme.error)
            }
            HorizontalDivider()
            TextButton(onClick = { showPrevious = !showPrevious }, modifier = Modifier.fillMaxWidth()) {
                Text("Previous shortages: " + String.format(Locale.US, "AED %,.2f", previousTotal))
            }
            if (showPrevious) previous.forEach { item ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(item.date); Text(String.format(Locale.US, "AED %,.2f", item.remaining))
                }
            }
            Text("Outstanding before settlement: " + String.format(Locale.US, "AED %,.2f", previousTotal + shortage.coerceAtLeast(0.0)), fontSize = 12.sp)
            if (expected > 0) LinearProgressIndicator(progress = { (cashTotal / expected).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = theme.accent)
            if (saved) Text("Today's submission is already saved.", color = theme.accent)
            Text("CASH DENOMINATION — MANUAL ENTRY", fontWeight = FontWeight.Bold, color = theme.accent)
            Text("Enter note counts. Cash total calculates automatically.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("NOTE", Modifier.weight(0.8f), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("COUNT", Modifier.weight(0.8f), fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center)
                Text("AMOUNT (AED)", Modifier.weight(1.4f), fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.End)
            }
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                denominations.forEach { denomination ->
                    val count = counts[denomination]?.toIntOrNull() ?: 0
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(denomination.toString(), Modifier.weight(0.8f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        BasicTextField(
                            value = counts[denomination] ?: "0",
                            onValueChange = { value -> counts[denomination] = value.filter(Char::isDigit).take(6) },
                            modifier = Modifier.weight(0.8f).heightIn(min = 48.dp),
                            enabled = !saved,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, textAlign = TextAlign.Center),
                            cursorBrush = SolidColor(theme.accent),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                                    Box(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)).padding(horizontal = 5.dp, vertical = 4.dp), contentAlignment = Alignment.Center) { inner() }
                                }
                            }
                        )
                        Text(String.format(Locale.US, "%,.2f", denomination * count.toDouble()), Modifier.weight(1.4f), fontSize = 13.sp, textAlign = TextAlign.End)
                    }
                }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL NOTES: $noteTotal", fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "AED %,.2f", cashTotal), fontWeight = FontWeight.ExtraBold, color = theme.accent)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SUBMITTED AMOUNT", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "AED %,.2f", cashTotal), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = { review = true }, modifier = Modifier.fillMaxWidth(), enabled = !saved && noteTotal > 0 && expected.isFinite() && expected >= 0) { Text("Review submission") }
            if (message.isNotBlank()) Text(message, fontSize = 12.sp, color = theme.accent)
            if (review) AlertDialog(onDismissRequest = { review = false }, title = { Text("Confirm cash submission") }, text = {
                Column {
                    Text("Expected: " + String.format(Locale.US, "AED %,.2f", expected))
                    Text("Counted: " + String.format(Locale.US, "AED %,.2f", cashTotal))
                    Text("Notes: $noteTotal")
                    Text((if (shortage < 0) "Surplus: " else "Shortage: ") + String.format(Locale.US, "AED %,.2f", kotlin.math.abs(shortage)))
                }
            }, confirmButton = {
                TextButton(onClick = {
                    try {
                        val saveDate = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).toString()
                        require(saveDate == date.replace("/", "-")) { "Date changed. Reopen Cash Submit." }
                        database.saveCashSubmission(saveDate, expected, cashTotal, denominations.associateWith { counts[it]?.toIntOrNull() ?: 0 })
                        saved = true
                        message = "Cash submission saved."
                        onMessage(message)
                    } catch (error: Exception) { message = error.message ?: "Could not save submission." }
                    review = false
                }) { Text("CONFIRM SUBMISSION") }
            }, dismissButton = { TextButton(onClick = { review = false }) { Text("Back") } })

        }
    }
}
