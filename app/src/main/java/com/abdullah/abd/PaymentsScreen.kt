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
fun PaymentsScreen(database: AbdDatabase, theme: AppTheme, initialAction: String = "Payments") {
    var refresh by remember { mutableIntStateOf(0) }
    var showCollection by remember { mutableStateOf(initialAction == "Collect" && database.allShops().isNotEmpty()) }
    var showExpense by remember { mutableStateOf(false) }
    var expenseType by remember { mutableStateOf("Wi-Fi") }
    var message by remember { mutableStateOf("") }
    val shops = remember(refresh) { database.allShops() }
    val summary = remember(refresh) {
        val date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).toString()
        database.dailySummary(date)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Spacer(Modifier.height(12.dp))
    Text("Payments", fontSize = 23.sp, fontWeight = FontWeight.Bold)
    Text("Collections, expenses & commissions", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 13.sp)
    Spacer(Modifier.height(10.dp))

    Card(colors = CardDefaults.cardColors(containerColor = theme.panel), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("TODAY'S OVERVIEW", fontWeight = FontWeight.Bold, color = theme.accent, fontSize = 11.sp, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("COLLECTION", fontSize = 11.sp, color = theme.accent)
                    Text(String.format(Locale.US, "AED %,.2f", summary.collections), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Surface(Modifier.weight(1f), color = theme.accent.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp)) {
                    Column(Modifier.padding(9.dp)) {
                        Text("NET AMOUNT", fontSize = 11.sp, color = theme.accent)
                        Text(String.format(Locale.US, "AED %,.2f", summary.netCollection), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SummaryLine("Commission paid", summary.commissions, true)
            SummaryLine("Expenses paid", summary.expenses)
            var expenseMenuExpanded by remember { mutableStateOf(initialAction == "Expenses") }
            var addingCategory by remember { mutableStateOf(false) }
            var categoryName by remember { mutableStateOf("") }
            var expenseError by remember { mutableStateOf("") }
            val drafts = remember(summary.date) { mutableStateMapOf<String, String>() }
            val categories = remember(refresh) { database.expenseCategories() }
            val breakdown = remember(refresh, summary.date) { database.expenseBreakdown(summary.date) }
            TextButton(onClick = { expenseMenuExpanded = !expenseMenuExpanded }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Expense breakdown / entry", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    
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
            if (expenseMenuExpanded) breakdown.forEach { (label, amount) -> SummaryLine(label, amount) }
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { showCollection = true }, modifier = Modifier.weight(1f).height(48.dp), enabled = shops.isNotEmpty(), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = MaterialTheme.colorScheme.onPrimary)) {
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
    Spacer(Modifier.height(18.dp))
    BonusPaymentPanel(database, shops, theme) { refresh++ }
    Spacer(Modifier.height(12.dp))
    MonthlyWifiPanel(database, shops, theme) { refresh++ }
    if (shops.isEmpty()) Text("Add shops first to record collections.", fontSize = 13.sp)
    if (message.isNotBlank()) Text(message, color = theme.accent, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
    Spacer(Modifier.height(12.dp))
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

@Composable
private fun BonusPaymentPanel(database: AbdDatabase, shops: List<ShopRecord>, theme: AppTheme, onSaved: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("abd_settings", android.content.Context.MODE_PRIVATE) }
    var specialEnabled by remember { mutableStateOf(prefs.getBoolean("special_bonus_enabled", false)) }
    var mode by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    val groups = listOf(
        Triple("Biba", listOf("1231", "2132"), 5.0),
        Triple("Zaman", listOf("3925", "2342"), 5.0),
        Triple("Abdul Samad Star", listOf("1279"), 3.0),
        Triple("Sabkha", listOf("1179", "3751", "1809"), 5.0),
        Triple("Gharib", listOf("1383", "1912"), 3.0)
    )
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
        Column(Modifier.padding(14.dp)) {
            Text("Bonus commission", fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { mode = "Regular" }, modifier = Modifier.fillMaxWidth()) { Text("Regular bonus commission") }
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Special Target Bonus", modifier = Modifier.weight(1f), fontSize = 13.sp)
                Switch(checked = specialEnabled, onCheckedChange = { specialEnabled = it; prefs.edit().putBoolean("special_bonus_enabled", it).apply() })
            }
            if (specialEnabled) OutlinedButton(onClick = { mode = "Special" }, modifier = Modifier.fillMaxWidth()) { Text("Record special bonus") }
            if (message.isNotBlank()) Text(message, fontSize = 12.sp, color = theme.accent)
        }
    }
    mode?.let { kind ->
        val special = kind == "Special"
        var selected by remember(kind) { mutableStateOf("") }
        var expanded by remember(kind) { mutableStateOf(false) }
        var sales by remember(kind) { mutableStateOf("") }
        var percent by remember(kind) { mutableStateOf("") }
        var error by remember(kind) { mutableStateOf("") }
        val group = groups.firstOrNull { it.first == selected }
        val rate = if (special) percent.toDoubleOrNull() else group?.third
        val total = sales.toDoubleOrNull()
        val calculated = if (total != null && rate != null && total.isFinite() && rate.isFinite() && total > 0 && rate > 0 && rate <= 100) kotlin.math.round(total * rate) / 100.0 else 0.0
        AlertDialog(onDismissRequest = { mode = null }, title = { Text("$kind bonus commission") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (special) shops.firstOrNull { it.posId == selected }?.shopName ?: "Select shop" else selected.ifBlank { "Select group" })
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        if (special) shops.forEach { shop ->
                            DropdownMenuItem(text = { Text("${shop.shopName} • ${shop.posId}") }, onClick = { selected = shop.posId; expanded = false })
                        } else groups.forEach { g ->
                            DropdownMenuItem(text = { Text("${g.first} • ${g.third}%") }, onClick = { selected = g.first; expanded = false })
                        }
                    }
                }
                if (!special && group != null) Text("POS: " + group.second.joinToString(", "))
                OutlinedTextField(sales, { sales = it }, label = { Text(if (special) "Total sales (AED)" else "Combined weekly sales (AED)") }, singleLine = true)
                if (special) OutlinedTextField(percent, { percent = it }, label = { Text("Percentage") }, singleLine = true)
                else Text("Rate: ${rate ?: 0.0}%")
                SummaryLine("Commission payable", calculated, true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = {
            TextButton(enabled = selected.isNotBlank() && calculated.isFinite() && calculated > 0, onClick = {
                try {
                    val pos = if (special) selected else group?.second?.firstOrNull { id -> shops.any { it.posId == id } } ?: error("No registered POS in group")
                    database.recordBonusPayment(pos, total!!, rate!!, special)
                    message = "$kind bonus payment saved."
                    mode = null
                    onSaved()
                } catch (e: Exception) { error = e.message ?: "Unable to save bonus" }
            }) { Text("CONFIRM COMMISSION PAID") }
        }, dismissButton = { TextButton(onClick = { mode = null }) { Text("Cancel") } })
    }
}

@Composable
private fun MonthlyWifiPanel(database: AbdDatabase, shops: List<ShopRecord>, theme: AppTheme, onSaved: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("abd_wifi_allowances", android.content.Context.MODE_PRIVATE) }
    var show by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai"))
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
        Column(Modifier.padding(14.dp)) {
            Text("Monthly WiFi", fontWeight = FontWeight.Bold)
            Text(if (date.dayOfMonth in 18..24) "Payment window open" else "Payment window: 18th–24th", fontSize = 12.sp)
            OutlinedButton(onClick = { show = true }, modifier = Modifier.fillMaxWidth()) { Text("Manage allowances / Pay") }
            if (message.isNotBlank()) Text(message, fontSize = 12.sp, color = theme.accent)
        }
    }
    if (show) {
        var query by remember { mutableStateOf("") }
        val selected = remember { mutableStateListOf<String>() }
        val allowances = remember { mutableStateMapOf<String, String>() }
        var error by remember { mutableStateOf("") }
        var primary by remember { mutableStateOf("") }
        val total = selected.sumOf { allowances[it]?.toDoubleOrNull()?.takeIf { n -> n.isFinite() && n > 0 } ?: 0.0 }
        AlertDialog(onDismissRequest = { show = false }, title = { Text("Monthly WiFi allowances") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(query, { query = it }, label = { Text("Search shop / POS") }, singleLine = true)
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(shops.filter { it.shopName.contains(query, true) || it.posId.contains(query) }, key = { it.posId }) { shop ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(shop.posId in selected, { checked ->
                                if (checked) {
                                    selected.add(shop.posId)
                                    allowances[shop.posId] = prefs.getString(shop.posId, "").orEmpty()
                                    if (primary.isBlank()) primary = shop.posId
                                } else {
                                    selected.remove(shop.posId)
                                    if (primary == shop.posId) primary = selected.firstOrNull().orEmpty()
                                }
                            })
                            Text("${shop.shopName} • ${shop.posId}", fontSize = 12.sp)
                        }
                    }
                }
                Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
                    selected.forEach { id ->
                        OutlinedTextField(allowances[id].orEmpty(), { allowances[id] = it }, label = { Text("POS $id allowance (AED)") }, singleLine = true)
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = primary == id, onClick = { primary = id })
                            Text("Record payment against $id", fontSize = 11.sp)
                        }
                    }
                }
                SummaryLine("Combined payment", total, true)
                TextButton(onClick = {
                    if (selected.isEmpty() || selected.any { allowances[it]?.toDoubleOrNull()?.let { n -> n.isFinite() && n > 0 } != true }) error = "Enter valid allowances for selected POS IDs."
                    else {
                        val edit = prefs.edit()
                        selected.forEach { edit.putString(it, allowances[it]) }
                        edit.apply()
                        error = ""
                        message = "Allowances saved."
                    }
                }) { Text("Save allowances") }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = {
            TextButton(enabled = date.dayOfMonth in 18..24 && selected.isNotEmpty() && primary in selected && selected.all { allowances[it]?.toDoubleOrNull()?.let { n -> n.isFinite() && n > 0 } == true }, onClick = {
                try {
                    database.recordMonthlyWifi(primary, selected.toList(), total)
                    message = "Monthly WiFi payment saved."
                    show = false
                    onSaved()
                } catch (e: Exception) { error = e.message ?: "Unable to save WiFi payment" }
            }) { Text("CONFIRM PAID") }
        }, dismissButton = { TextButton(onClick = { show = false }) { Text("Close") } })
    }
}
