package com.abdullah.abd

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CashSubmissionSection(database: AbdDatabase, theme: AppTheme, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val denominations = listOf(5, 10, 20, 50, 100, 200, 500, 1000)
    val counts = remember { mutableStateMapOf<Int, String>().apply { denominations.forEach { put(it, "0") } } }
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())) }
    var totalAmount by remember { mutableStateOf("") }
    var submittedAmount by remember { mutableStateOf("") }
    var receiptText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Choose a Hitachi screen photo, receipt photo, or enter notes manually.") }
    var scanning by remember { mutableStateOf(false) }

    val cashTotal = denominations.sumOf { d -> d.toDouble() * (counts[d]?.toIntOrNull() ?: 0) }
    val noteTotal = denominations.sumOf { counts[it]?.toIntOrNull() ?: 0 }
    val submitted = submittedAmount.toDoubleOrNull() ?: 0.0
    val expected = totalAmount.toDoubleOrNull() ?: 0.0
    val shortage = expected - submitted
    val cashMatches = kotlin.math.abs(cashTotal - submitted) < 0.005
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scanning = true
            status = "Reading receipt image…"
            try {
                val image = InputImage.fromFilePath(context, uri)
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image)
                    .addOnSuccessListener { result ->
                        receiptText = result.text
                        val parsed = HitachiReceiptParser.parse(result.text)
                        if (parsed.matchedRows > 0) {
                            denominations.forEach { counts[it] = (parsed.counts[it] ?: 0).toString() }
                            parsed.receiptTotal?.let { total ->
                                if (submittedAmount.isBlank()) submittedAmount = String.format(Locale.US, "%.2f", total)
                            }
                            status = "Read " + parsed.matchedRows + " denomination rows. Verify every value before saving."
                        } else {
                            status = "Text detected, but denomination rows were not recognised reliably. Enter or correct counts manually."
                        }
                        scanning = false
                    }
                    .addOnFailureListener { error ->
                        scanning = false
                        status = "Could not read this image: " + (error.localizedMessage ?: "try a clearer photo")
                    }
            } catch (error: Exception) {
                scanning = false
                status = "Could not open this image: " + (error.localizedMessage ?: "select another image")
            }
        }
    }

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("PAYMENT SUBMISSION DETAILS", color = theme.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            OutlinedTextField(date, { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Date (YYYY/MM/DD)") }, singleLine = true)
            OutlinedTextField(totalAmount, { totalAmount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("1. Total Amount (AED)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            OutlinedTextField(submittedAmount, { submittedAmount = it }, modifier = Modifier.fillMaxWidth(), label = { Text("2. Submitted Amount (AED)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SHORTAGE", fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "AED %,.2f", shortage), fontWeight = FontWeight.ExtraBold, color = if (shortage == 0.0) theme.accent else MaterialTheme.colorScheme.error)
            }
            HorizontalDivider()
            Text("CASH DENOMINATION", fontWeight = FontWeight.Bold, color = theme.accent)
            Button(onClick = { launcher.launch("image/*") }, enabled = !scanning, modifier = Modifier.fillMaxWidth()) {
                Text(if (scanning) "Scanning image…" else "Upload Hitachi screen / paper receipt")
            }
            Text("Or enter note counts manually", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("NOTE", Modifier.weight(0.8f), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("COUNT", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("AMOUNT (AED)", Modifier.weight(1.2f), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            denominations.forEach { denomination ->
                val count = counts[denomination]?.toIntOrNull() ?: 0
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(denomination.toString(), Modifier.weight(0.8f).padding(top = 14.dp), fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = counts[denomination] ?: "0",
                        onValueChange = { value -> counts[denomination] = value.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text(String.format(Locale.US, "%,.2f", denomination * count.toDouble()), Modifier.weight(1.2f).padding(top = 14.dp), fontSize = 12.sp)
                }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL NOTES: " + noteTotal, fontWeight = FontWeight.Bold)
                Text(String.format(Locale.US, "AED %,.2f", cashTotal), fontWeight = FontWeight.ExtraBold, color = theme.accent)
            }
            val mismatch = kotlin.math.abs(cashTotal - submitted) >= 0.005
            Text(
                if (mismatch) String.format(Locale.US, "Check required: denomination total differs from Submitted Amount by AED %,.2f", cashTotal - submitted)
                else "Denomination total matches Submitted Amount.",
                color = if (mismatch) MaterialTheme.colorScheme.error else theme.accent,
                fontSize = 12.sp
            )
            Text(status, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = {
                    try {
                        require(date.isNotBlank()) { "Enter the submission date." }
                        require(totalAmount.toDoubleOrNull() != null && expected >= 0) { "Enter a valid Total Amount." }
                        require(submittedAmount.toDoubleOrNull() != null && submitted >= 0) { "Enter a valid Submitted Amount." }
                        require(noteTotal > 0) { "Enter or scan the denomination counts." }
                        require(cashMatches) { "Denomination total must match Submitted Amount before saving." }
                        database.saveCashSubmission(date, expected, submitted, denominations.associateWith { counts[it]?.toIntOrNull() ?: 0 }, receiptText)
                        onMessage("Payment submission and denomination details saved.")
                        totalAmount = ""
                        submittedAmount = ""
                        denominations.forEach { counts[it] = "0" }
                        receiptText = ""
                        status = "Submission saved. Ready for the next one."
                    } catch (error: Exception) {
                        onMessage(error.message ?: "Could not save submission.")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !scanning && cashMatches && noteTotal > 0 && totalAmount.toDoubleOrNull() != null && submittedAmount.toDoubleOrNull() != null
            ) { Text("Save submission details") }
        }
    }
}
