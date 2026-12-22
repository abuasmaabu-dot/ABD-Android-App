package com.abdullah.abd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.abdullah.abd.data.AbdDatabase
import com.abdullah.abd.data.ShopRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PaymentsScreen(database: AbdDatabase, theme: AppTheme) {
    var refresh by remember { mutableIntStateOf(0) }
    var showCollection by remember { mutableStateOf(false) }
    var showExpense by remember { mutableStateOf(false) }
    var expenseType by remember { mutableStateOf("Wi-Fi") }
    var message by remember { mutableStateOf("") }
    val shops = remember(refresh) { database.allShops() }
    val summary = remember(refresh) {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        database.dailySummary(date)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Spacer(Modifier.height(22.dp))
    Text("PAYMENT CENTRE", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = theme.accent)
    Text("Payments", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
    Text("Collections, expenses & commissions", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 13.sp)
    Spacer(Modifier.height(18.dp))

    Card(colors = CardDefaults.cardColors(containerColor = theme.panel), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("TODAY'S OVERVIEW", fontWeight = FontWeight.Bold, color = theme.accent, fontSize = 11.sp, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(7.dp))
            SummaryLine("Total collection", summary.collections, true, true)
            SummaryLine("Bonus commission", summary.commissions, true, true)
            var expenseMenuExpanded by remember { mutableStateOf(false) }
            var addingCategory by remember { mutableStateOf(false) }
            var categoryName by remember { mutableStateOf("") }
            var expenseError by remember { mutableStateOf("") }
            val drafts = remember(summary.date) { mutableStateMapOf<String, String>() }
            val categories = remember(refresh) { database.expenseCategories() }
            val breakdown = remember(refresh, summary.date) { database.expenseBreakdown(summary.date) }
            TextButton(onClick = { expenseMenuExpanded = !expenseMenuExpanded }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("EXPENSES", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(String.format(Locale.US, "AED %,.2f", summary.expenses), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(if (expenseMenuExpanded) "  ▴" else "  ▾")
                }
            }
            if (expenseMenuExpanded) {
                categories.forEach { category ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(category, modifier = Modifier.weight(1f), fontSize = 13.sp)
                        OutlinedTextField(
                            value = drafts[category].orEmpty(),
                            onValueChange = { drafts[category] = it },
                            modifier = Modifier.width(110.dp),
                            singleLine = true,
                            placeholder = { Text("0.00") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                        )
                    }
                }
                if (addingCategory) {
                    OutlinedTextField(categoryName, { categoryName = it }, label = { Text("New category name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        try {
                            database.addExpenseCategory(categoryName)
                            categoryName = ""
                            addingCategory = false
                            expenseError = ""
                            refresh++
                        } catch (e: Exception) { expenseError = e.message ?: "Cannot add category" }
                    }) { Text("Save category") }
                } else TextButton(onClick = { addingCategory = true }) { Text("+ Add New Category") }
                if (expenseError.isNotBlank()) Text(expenseError, color = MaterialTheme.colorScheme.error)
                Button(onClick = {
                    try {
                        val entries = drafts.filterValues { it.isNotBlank() }.mapValues { (_, value) ->
                            value.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: error("Enter valid expense amounts")
                        }.filterValues { it > 0 }
                        database.recordGeneralExpenses(entries)
                        drafts.clear()
                        expenseError = ""
                        expenseMenuExpanded = false
                        refresh++
                    } catch (e: Exception) { expenseError = e.message ?: "Cannot save expenses" }
                }, modifier = Modifier.fillMaxWidth(), enabled = drafts.values.any { it.isNotBlank() }) { Text("Save Expenses") }
                TextButton(onClick = { expenseMenuExpanded = false }) { Text("Collapse") }
            }
            breakdown.forEach { (label, amount) -> SummaryLine(label, amount) }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SummaryLine("NET AMOUNT", summary.netCollection, true, true)
            SummaryLine("Total pending", summary.pendingBalance, true, true)
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { showCollection = true }, modifier = Modifier.weight(1f).height(54.dp), enabled = shops.isNotEmpty(), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = androidx.compose.ui.graphics.Color(0xFF101216))) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Collection")
        }
        OutlinedButton(onClick = { showExpense = true }, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Default.ReceiptLong, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Expense")
        }
    }
    CashSubmissionSection(database, theme) { savedMessage ->
        message = savedMessage
        refresh++
    }
    Spacer(Modifier.height(14.dp))
    if (shops.isEmpty()) {
        Text("Add shops first in the Shops tab to record collections.", color = androidx.compose.ui.graphics.Color.Gray, modifier = Modifier.padding(top = 16.dp))
    } else {
        Text("SHOP BALANCES", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.6.sp, color = theme.accent, modifier = Modifier.padding(top = 20.dp, bottom = 9.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
            shops.forEach { shop ->
                Card(colors = CardDefaults.cardColors(containerColor = theme.panel), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(shop.shopName, fontWeight = FontWeight.SemiBold)
                        Text("POS: ${shop.posId}", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 11.sp)
                        SummaryLine("Pending", (shop.totalDue - shop.collection).coerceAtLeast(0.0), true)
                    }
                }
            }
        }
    }

    }
    if (showCollection) {
        CollectionDialog(shops, theme, onDismiss = { showCollection = false }, onSave = { pos, amount, commission, note ->
            try {
                database.recordCollection(pos, amount, commission, note)
                refresh++
                message = "Collection saved."
                showCollection = false
            } catch (e: Exception) { message = e.message ?: "Could not save collection." }
        })
    }
    if (showExpense) {
        ExpenseDialog(shops, theme, categories = database.expenseCategories(), initialCategory = expenseType, onDismiss = { showExpense = false }, onSave = { pos, amount, note, category ->
            try {
                database.recordExpense(pos, amount, note, category)
                refresh++
                message = "Expense saved."
                showExpense = false
            } catch (e: Exception) { message = e.message ?: "Could not save expense." }
        })
    }
    if (message.isNotBlank()) {
        Text(message, color = theme.accent, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
    }
}

@Composable
private fun SummaryLine(label: String, amount: Double, emphasize: Boolean = false, large: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = if (large) 16.sp else 14.sp, fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal)
        Text(String.format(Locale.US, "AED %,.2f", amount), fontSize = if (large) 16.sp else 14.sp, fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun CollectionDialog(
    shops: List<ShopRecord>,
    theme: AppTheme,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, String) -> Unit
) {
    var selected by remember { mutableStateOf(shops.firstOrNull()?.posId.orEmpty()) }
    var expanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var commission by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record collection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(shops.firstOrNull { it.posId == selected }?.let { "${it.shopName} • ${it.posId}" } ?: "Select shop")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        shops.forEach { shop ->
                            DropdownMenuItem(text = { Text("${shop.shopName} • ${shop.posId}") }, onClick = { selected = shop.posId; expanded = false })
                        }
                    }
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Collection / negative credit payout (AED)") }, singleLine = true)
                OutlinedTextField(commission, { commission = it }, label = { Text("Bonus commission (AED)") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amount.toDoubleOrNull()
                val c = commission.toDoubleOrNull()
                when {
                    selected.isBlank() -> error = "Select a shop."
                    a == null || !a.isFinite() || a == 0.0 -> error = "Enter a nonzero amount."
                    c == null || !c.isFinite() || c < 0 || c > a.coerceAtLeast(0.0) -> error = "Commission must be between zero and collection."
                    else -> onSave(selected, a, c, note)
                }
            }) { Text("Save", color = theme.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ExpenseDialog(
    shops: List<ShopRecord>,
    theme: AppTheme,
    onDismiss: () -> Unit,
    categories: List<String>,
    initialCategory: String,
    onSave: (String?, Double, String, String) -> Unit
) {
    var selected by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory.takeIf { it in categories } ?: categories.firstOrNull().orEmpty()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(shops.firstOrNull { it.posId == selected }?.let { "${it.shopName} • ${it.posId}" } ?: "General expense (no shop)")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text("General expense (no shop)") }, onClick = { selected = ""; expanded = false })
                        shops.forEach { shop ->
                            DropdownMenuItem(text = { Text("${shop.shopName} • ${shop.posId}") }, onClick = { selected = shop.posId; expanded = false })
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Expense type: $category")
                    }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { type ->
                            DropdownMenuItem(text = { Text(type) }, onClick = { category = type; categoryExpanded = false })
                        }
                    }
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Expense amount (AED)") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amount.toDoubleOrNull()
                if (a == null || !a.isFinite() || a <= 0) error = "Enter a valid expense amount."
                else onSave(selected.ifBlank { null }, a, note, category)
            }) { Text("Save", color = theme.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
