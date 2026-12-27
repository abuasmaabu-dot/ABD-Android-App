package com.abdullah.abd

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ink = Color(0xFF0B0C0E)
private val muted = Color(0xFF62676E)
private val positive = Color(0xFF087735)
private val tabs = listOf("Home" to Icons.Outlined.Home, "Shops" to Icons.Outlined.Storefront,
    "Reports" to Icons.Outlined.BarChart, "Settings" to Icons.Outlined.Settings)
private val shortcuts = listOf("Collect" to Icons.Outlined.Add, "Shops" to Icons.Outlined.Storefront,
    "Pending" to Icons.Outlined.Schedule, "Expenses" to Icons.Outlined.ReceiptLong,
    "Cash Submit" to Icons.Outlined.Payments, "Import" to Icons.Outlined.FileDownload)

@Composable
internal fun BrandImage(resource: Int, modifier: Modifier) {
    // Fit the original artwork inside its rounded tile, excluding the outer backdrop.
    val official = resource == R.drawable.abd_one_logo
    Image(painterResource(resource), "ABD ONE",
        modifier.clip(RoundedCornerShape(24)).scale(if (official) 1.49f else 1f))
}

@Composable
internal fun OneNavigation(current: String, navigate: (String) -> Unit) {
    val active = when (current) {
        "Pending" -> "Shops"
        "Home", "Shops", "Reports", "Settings" -> current
        else -> null
    }
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(ink).padding(5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { (title, icon) ->
                val selected = active == title
                Row(Modifier.weight(if (selected) 1.8f else 1f).heightIn(min = 48.dp)
                    .clip(CircleShape).background(if (selected) Color.White else Color.Transparent)
                    .clickable { navigate(title) }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, if (selected) null else title, tint = if (selected) ink else Color(0xFFC0C4C8),
                        modifier = Modifier.size(22.dp))
                    if (selected) {
                        Spacer(Modifier.width(5.dp))
                        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ink, lineHeight = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun OneDashboard(db: AbdDatabase, theme: AppTheme, compact: Boolean, go: (String) -> Unit) {
    val context = LocalContext.current
    val zone = ZoneId.of("Asia/Dubai")
    var now by remember { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            now = ZonedDateTime.now(zone)
        }
    }
    val day = now.toLocalDate()
    val date = day.toString()
    val today = remember(date) { db.dailySummary(date) }
    val shops = remember(date) { db.allShops() }
    val paid = remember(date) {
        db.reportLedger("collection", date, date).groupBy { it[1] }
            .filterValues { rows -> rows.sumOf { it[2].toDouble() } > 0.005 }.keys
    }
    val count = remember(shops, paid) {
        shops.filter { it.posId in paid }.map { it.shopName.trim().lowercase(Locale.ROOT).ifBlank { it.posId } }.distinct().size
    }
    val pendingCount = shops.count { it.totalDue - it.collection > 0.005 }
    val submission = remember(date) { db.savedCashSubmission(date) }
    var revision by remember { mutableIntStateOf(0) }
    val outstanding = remember(date, revision) { db.outstandingShortages().sumOf { it.remaining } }
    val week = remember(date) { db.activeWeek() }
    val closed = remember(date) { db.isActiveWeekClosed() }
    var visible by remember { mutableStateOf(true) }
    var weekDialog by remember { mutableStateOf(false) }
    var alerts by remember { mutableStateOf(false) }
    val gap = if (compact) 12.dp else 18.dp
    fun amount(value: Double) = if (visible) String.format(Locale.US, "%,.2f", value) else "••••"
    val greeting = when (now.hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }

    Spacer(Modifier.height(gap))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BrandImage(AbdIconStudio.logoResource(context), Modifier.size(46.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(greeting, color = muted, fontSize = 13.sp, lineHeight = 17.sp)
            Text("ABDULLAH", fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp)
        }
        IconButton(onClick = { weekDialog = true }, modifier = Modifier.background(theme.panel, CircleShape)) {
            Icon(Icons.Outlined.CalendarMonth, "Weekly overview")
        }
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = { alerts = true }, modifier = Modifier.background(theme.panel, CircleShape)) {
            Box {
                Icon(Icons.Outlined.Notifications, "Pending items")
                if (pendingCount > 0 || outstanding > 0.005)
                    Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(positive, CircleShape))
            }
        }
    }
    Row(Modifier.heightIn(min = 44.dp).clickable { visible = !visible },
        verticalAlignment = Alignment.CenterVertically) {
        Text("Total collection", color = muted, fontSize = 15.sp)
        Spacer(Modifier.width(6.dp))
        Icon(if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
            if (visible) "Hide amounts" else "Show amounts", tint = muted, modifier = Modifier.size(19.dp))
    }
    val total = amount(today.collections)
    val size = if (total.length <= 9) 36 else if (total.length <= 12) 30 else 23
    Text(buildAnnotatedString {
        withStyle(SpanStyle(fontSize = (size * .67f).sp)) { append("AED ") }
        append(total.substringBefore('.'))
        if (visible) withStyle(SpanStyle(color = Color(0xFF888D93))) { append("." + total.substringAfter('.')) }
    }, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size+4).sp, letterSpacing = (-1).sp)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = Color(0xFFE3F8EB), shape = RoundedCornerShape(18.dp), modifier = Modifier.clickable { go("Payments") }) {
            Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (count > 0) Icon(Icons.Outlined.Check, null, tint = positive, modifier = Modifier.size(15.dp))
                Text(" $count " + (if (count == 1) "shop" else "shops") + " collected",
                    color = positive, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(day.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.US)),
            color = muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
    Spacer(Modifier.height(gap))
    Surface(Modifier.fillMaxWidth().clickable { go("Cash Submit") },
        color = Color.Black, shape = RoundedCornerShape(20.dp), shadowElevation = 5.dp) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 13.dp)) {
                Text("ABD ONE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text("Net amount", color = Color(0xFFCACBD0), fontSize = 14.sp, lineHeight = 18.sp)
                Text("AED " + amount(today.netCollection), color = Color.White, fontSize = 22.sp,
                    lineHeight = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
                Spacer(Modifier.height(6.dp))
                val status = when {
                    outstanding > 0.005 -> "Shortage · AED " + amount(outstanding)
                    submission == null -> "Not submitted"
                    submission.submitted > submission.expected + 0.005 -> "Extra cash submitted"
                    else -> "No shortage"
                }
                val tint = when {
                    outstanding > 0.005 -> Color(0xFFFF9C87)
                    submission == null -> Color(0xFFD2D5DB)
                    else -> Color(0xFF54E49A)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(when { outstanding > 0.005 -> Icons.Outlined.ErrorOutline
                        submission == null -> Icons.Outlined.Schedule
                        else -> Icons.Outlined.CheckCircle }, null, Modifier.size(16.dp), tint = tint)
                    Spacer(Modifier.width(4.dp))
                    Text(status, color = tint, fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
            Box(Modifier.fillMaxWidth(.36f).aspectRatio(1f).clip(RoundedCornerShape(8.dp))) {
                Image(painterResource(R.drawable.abd_one_ring), null, Modifier.fillMaxSize().scale(1.25f))
            }
        }
    }
    Spacer(Modifier.height(gap))
    shortcuts.chunked(3).forEach { group ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.forEach { (title, icon) ->
                val primary = title == "Collect"
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                    .background(if (primary) ink else theme.panel)
                    .clickable { go(if (title == "Import") "Import Center" else title) }
                    .padding(vertical = if (compact) 9.dp else 13.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(35.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(icon, null, Modifier.size(21.dp), tint = ink)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(title, textAlign = TextAlign.Center, fontSize = 13.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold, color = if (primary) Color.White else ink)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Today’s overview", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text("AED", color = muted, fontSize = 13.sp)
    }
    Spacer(Modifier.height(8.dp))
    Surface(Modifier.fillMaxWidth(), color = theme.panel, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 5.dp)) {
            listOf("Total collection" to today.collections, "Bonus commission" to today.commissions,
                "Expenses" to today.expenses, "Net amount" to today.netCollection,
                "Total pending" to today.pendingBalance).forEachIndexed { i, (label, value) ->
                if (i > 0) HorizontalDivider(color = Color(0xFFDCE0E4))
                val weight = if (i == 3) FontWeight.Bold else FontWeight.Normal
                Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 5.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = weight)
                    Text(amount(value), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = weight)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = { weekDialog = true }) { Text("This week") }
        TextButton(onClick = { go("Work Done") }) { Text("Work done") }
        TextButton(onClick = { go("Payments") }) { Text("Payments") }
    }
    if (visible) key(date) { ShortagePanel(db, theme) { revision++ } }
    if (context.getSharedPreferences("abd_settings", android.content.Context.MODE_PRIVATE).getBoolean("daily_quote", true)) {
        val quotes = listOf("Consistency creates progress.", "Every detail matters.", "Small steps build lasting results.",
            "Stay focused on what matters.", "Discipline delivers results.", "Make today count.", "Progress begins with action.")
        Text(quotes[day.dayOfYear % quotes.size], Modifier.padding(vertical = 12.dp), color = muted, fontSize = 12.sp)
    }
    if (weekDialog) AlertDialog(onDismissRequest = { weekDialog = false }, title = { Text("Weekly overview") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(week?.let { "Week of $it · " + if (closed) "Closed" else "Open" } ?: "No active week")
                Text("Total due   AED " + amount(shops.sumOf { it.totalDue }))
                Text("Collected   AED " + amount(shops.sumOf { it.collection }))
                Text("Pending   AED " + amount(today.pendingBalance))
            }
        }, confirmButton = { TextButton(onClick = { go("Reports") }) { Text("Reports") } },
        dismissButton = { TextButton(onClick = { weekDialog = false }) { Text("Close") } })
    if (alerts) AlertDialog(onDismissRequest = { alerts = false }, title = { Text("Pending items") },
        text = { Text("Pending POS records: $pendingCount\nOutstanding shortage: AED " + amount(outstanding)) },
        confirmButton = { TextButton(onClick = { go("Pending") }) { Text("Pending shops") } },
        dismissButton = { TextButton(onClick = { go("Cash Submit") }) { Text("Cash submit") } })
}
