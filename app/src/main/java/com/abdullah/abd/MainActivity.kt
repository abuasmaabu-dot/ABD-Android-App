package com.abdullah.abd

import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlin.math.roundToInt
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdullah.abd.data.AbdDatabase
import com.abdullah.abd.data.ShopRecord
import java.util.Locale
import kotlinx.coroutines.launch

data class AppTheme(val name: String, val background: Color, val panel: Color, val accent: Color)
private val openingColors = listOf(Color(0xFF050505), Color(0xFF21090D), Color(0xFF080F20), Color(0xFF071710), Color(0xFF202328), Color(0xFF160E24), Color(0xFF201713), Color(0xFF071C23), Color(0xFF17202B), Color(0xFF12100F))
private val themes = listOf(
    AppTheme("Midnight Blue", Color(0xFF081426), Color(0xFF13243B), Color(0xFF5EA8FF)),
    AppTheme("Black & Green", Color(0xFF080B09), Color(0xFF171F19), Color(0xFF35D07F)),
    AppTheme("Minimal White", Color(0xFFF3F5F7), Color.White, Color(0xFF2364AA)),
    AppTheme("Glassmorphism", Color(0xFF182033), Color(0xFF293650), Color(0xFFB5A2FF)),
    AppTheme("Corporate Blue", Color(0xFF071B35), Color(0xFF102D50), Color(0xFF36A5FF)),
    AppTheme("Dashboard Pro", Color(0xFF101216), Color(0xFF20242B), Color(0xFFFFB84D)),
    AppTheme("Compact Manager", Color(0xFF111318), Color(0xFF1B2028), Color(0xFF56C7C2)),
    AppTheme("Crimson Black", Color(0xFF0E0B0C), Color(0xFF24191D), Color(0xFFFF3B50)),
    AppTheme("Black & Neon Lime", Color(0xFF080A07), Color(0xFF181E13), Color(0xFFC4FF00)),
    AppTheme("Carbon Lime", Color(0xFF111311), Color(0xFF222720), Color(0xFFA3E635)),
    AppTheme("Obsidian Platinum", Color(0xFF050505), Color(0xFF171717), Color(0xFFC4C9D5)),
    AppTheme("Burgundy Private Banking", Color(0xFFF4F0EB), Color(0xFFFFFFFF), Color(0xFF63102D)),
    AppTheme("Arctic Glass", Color(0xFFEAF1F8), Color(0xFFFFFFFF), Color(0xFF225DA0)),
    AppTheme("Midnight Sapphire", Color(0xFF080F20), Color(0xFF142039), Color(0xFF729BEE)),
    AppTheme("Emerald Reserve", Color(0xFF071710), Color(0xFF14281F), Color(0xFF65C59A)),
    AppTheme("Titanium Executive", Color(0xFF202328), Color(0xFF30353C), Color(0xFFB9C5D1)),
    AppTheme("Royal Amethyst", Color(0xFF160E24), Color(0xFF261B38), Color(0xFFB69AE8)),
    AppTheme("Crimson Signature", Color(0xFF19090D), Color(0xFF30151B), Color(0xFFE05D71)),
    AppTheme("Ivory Prestige", Color(0xFFF3EFE6), Color(0xFFFFFFFF), Color(0xFF796A53)),
    AppTheme("Mocha Reserve", Color(0xFF201713), Color(0xFF362822), Color(0xFFD1AC91)),
    AppTheme("Petrol Blue", Color(0xFF071C23), Color(0xFF133039), Color(0xFF65B9C6)),
    AppTheme("Slate Corporate", Color(0xFF17202B), Color(0xFF253343), Color(0xFF91AAC8)),
    AppTheme("Forest Heritage", Color(0xFF142017), Color(0xFF26382B), Color(0xFFA4BF8B)),
    AppTheme("Copper Noir", Color(0xFF12100F), Color(0xFF26201D), Color(0xFFC58E71)),
    AppTheme("Pearl Silver", Color(0xFFE8EAEE), Color(0xFFFFFFFF), Color(0xFF64748B)),
    AppTheme("ABD ONE", Color(0xfff4f6ff), Color.White, Leaf)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = remember { getSharedPreferences("abd_settings", android.content.Context.MODE_PRIVATE) }
            var tour by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(!prefs.getBoolean("tour_06_done",false)) }
            val openingStyle = remember {
                if (prefs.getBoolean("opening_shuffle", false)) {
                    (java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Dubai")).hour % openingColors.size)
                } else prefs.getInt("opening_style", 0).coerceIn(0, 9)
            }
            val openingEnabled = remember { prefs.getBoolean("opening_enabled", true) }
            var opening by remember { mutableStateOf(openingEnabled) }
            LaunchedEffect(Unit) { if (openingEnabled) kotlinx.coroutines.delay(if(openingStyle==0) 2000L else 1200L); opening = false }
            val headings = remember { HeadingFontStore(applicationContext) }
            LaunchedEffect(headings) { headings.load() }
            CompositionLocalProvider(
                LocalHeadingStore provides headings,
                LocalHeadingFamily provides headings.custom
            ) {
                if (tour) Welcome {
                    prefs.edit().putBoolean("tour_06_done",true).apply()
                    opening=false
                    tour=false
                } else if (opening) {
                    if(openingStyle==0) GalaxyLaunch { opening=false } else AbdOpeningArtwork(openingStyle, openingColors[openingStyle], Modifier.fillMaxSize())
                } else AbdApp { tour=true }
            }
        }
    }
}

@Composable
private fun AbdApp(replay:()->Unit) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("abd_settings", android.content.Context.MODE_PRIVATE) }
    val database = remember { AbdDatabase(context.applicationContext) }
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedTheme by remember { mutableIntStateOf(preferences.getInt("abd_one_theme", themes.lastIndex).coerceIn(themes.indices)) }
    var selectedFont by remember { mutableIntStateOf(preferences.getInt("selected_font", 21).coerceIn(0, 21)) }
    var fontPercent by remember { mutableIntStateOf(preferences.getInt("font_percent", 100).coerceIn(85, 120)) }
    var typeStyle by remember { mutableIntStateOf(preferences.getInt("type_style", 0).coerceIn(0, 3)) }
    var graphic by remember { mutableIntStateOf(preferences.getInt("dashboard_graphic", 0).coerceIn(0, 20)) }
    var intensity by remember { mutableIntStateOf(preferences.getInt("graphic_intensity", 30).coerceIn(0, 100)) }
    var compactDashboard by remember { mutableStateOf(preferences.getBoolean("compact_dashboard", true)) }
    val deviceDensity = LocalDensity.current
    val one = selectedTheme == themes.lastIndex
    var dark by remember { mutableStateOf(preferences.getBoolean("dark_galaxy",true)) }
    val theme = if(!one) themes[selectedTheme] else if(dark)
        AppTheme("ABD ONE",Color(0xff030409),Color(0xff13141c),Color(0xff8bddff))
        else AppTheme("ABD ONE",Color(0xfff4f6ff),Color.White,Leaf)
    var dialog by remember { mutableStateOf("") }
    var pos by remember { mutableStateOf<ShopRecord?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var day by remember { mutableStateOf(localDay) }
    LaunchedEffect(Unit) { while(true) { kotlinx.coroutines.delay(30000); day=localDay } }
    val w=remember(revision,selectedTab,day) { WeekView(database,day) }
    fun navigate(target:String) {
        dialog="";pos=null
        when(target) {
            "Replay" -> replay()
            "Collect","Sales","QR Hub","Notifications","About ABD ONE" -> dialog=target
            else -> selectedTab=target
        }
    }
    fun forShop(shop:ShopRecord) { pos=shop;dialog="Collect" }
    androidx.activity.compose.BackHandler(enabled = one && selectedTab != "Home") { selectedTab = "Home" }
    val appFont = appFontFamily(selectedFont)
    CompositionLocalProvider(LocalDensity provides Density(deviceDensity.density, deviceDensity.fontScale * fontPercent / 100f)) {
    val light = if(one) !dark else selectedTheme in listOf(2,11,12,18,24)
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect {
        val window = (context as? android.app.Activity)?.window
        if (window != null) {
            val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = light
            controller.isAppearanceLightNavigationBars = light
            if (android.os.Build.VERSION.SDK_INT < 35) {
                val color = if (light) android.graphics.Color.WHITE else android.graphics.Color.BLACK
                window.statusBarColor = color
                window.navigationBarColor = color
            }
        }
    }
    val baseColors = if (light) lightColorScheme() else darkColorScheme()
    MaterialTheme(typography = appTypography(appFont, typeStyle), colorScheme = baseColors.copy(
        background = theme.background, surface = theme.panel, primary = theme.accent, surfaceVariant = if(one) (if(dark) Color(0xff242742) else Color(0xffe3e9ff)) else if (light) Color(0xFFE4E8ED) else theme.panel, onSurfaceVariant = if (light) Color(0xFF4B5563) else Color(0xFFD3D7DF),
        onPrimary = if (light) Color.White else Color(0xFF08090C), secondaryContainer = theme.accent.copy(alpha = 0.18f), onSecondaryContainer = theme.accent,
        onBackground = if (one) (if(dark) Color(0xfff7f8ff) else Color(0xff161931)) else if (light) Color(0xFF17202A) else Color.White,
        onSurface = if (one) (if(dark) Color(0xfff7f8ff) else Color(0xff161931)) else if (light) Color(0xFF17202A) else Color.White
    )) {
        if(dialog.isNotBlank()) EntrySheet(dialog,w,pos,{dialog="";pos=null},{
            revision++
            android.widget.Toast.makeText(context,if(dialog=="Sales") "Sales saved" else "Collection saved",android.widget.Toast.LENGTH_SHORT).show()
            dialog="";pos=null
        },::navigate)
        Scaffold(
            containerColor = theme.background,
            topBar = { if(one) WorkspaceHeader(dark,{
                dark=!dark
                preferences.edit().putBoolean("dark_galaxy",dark).apply()
            },::navigate) },
            bottomBar = {
                if (one) OneNavigation(selectedTab,::navigate)
                else NavigationBar(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).then(Modifier.background(theme.panel, RoundedCornerShape(28.dp))).then(Modifier.clip(RoundedCornerShape(28.dp))), containerColor = theme.panel, tonalElevation = 0.dp) {
                    val tabs = listOf("Home", "Shops", "Payments", "Cash Submit", "Reports", "Settings")
                    val icons = listOf(Icons.Default.Home, Icons.Default.Store, Icons.Default.Payments, Icons.Default.AccountBalanceWallet, Icons.Default.Assessment, Icons.Default.Settings)
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(icons[index], contentDescription = tab) },
                            label = { Text(if (tab == "Cash Submit") "Cash" else tab, fontSize = 9.sp, fontStyle = FontStyle.Normal, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = theme.accent, selectedTextColor = theme.accent, indicatorColor = theme.accent.copy(alpha = 0.14f), unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                when (selectedTab) {
                    "Home" -> Column(Modifier.weight(1f).fillMaxWidth().dashboardGraphic(graphic, intensity).verticalScroll(rememberScrollState())) {
                        if (one) OneDashboard(w,theme,compactDashboard,::navigate)
                        else HomeScreen(theme, compactDashboard) { selectedTab = it }
                    }
                    "Shops", "Collected", "Pending" -> key(selectedTab) {
                        if (one) Directory(w,theme,if(selectedTab=="Shops") "All" else selectedTab,{navigate("Directory")},{revision++},::forShop)
                        else ShopsScreen(database,theme,selectedTab=="Pending")
                    }
                    "Directory" -> ShopsScreen(database,theme)
                    "Route" -> RoutePage(w,::forShop)
                    "Workspace" -> MorePage(w,::navigate)
                    "History" -> Column(Modifier.verticalScroll(rememberScrollState())) {
                        OneHeading("Collection history",fontSize=26.sp)
                        SmallText(w.caption,Modifier.padding(vertical=10.dp))
                        HistoryRows(w)
                    }
                    "Commission" -> Column(Modifier.verticalScroll(rememberScrollState())) {
                        OneHeading("Commission",fontSize=27.sp)
                        BonusPaymentPanel(database,w.shops,theme) { revision++ }
                        PairLine("Weekly commission","AED "+fmt(w.commission))
                    }
                    "Closing" -> Column(Modifier.verticalScroll(rememberScrollState())) { WeeklyClosingPanel(database,theme) { revision++ } }
                    "Exports" -> ReportsScreen(database,theme)
                    "Work Done" -> WorkDoneScreen(database, theme)
                    "Import Center" -> ImportCenterScreen(database, theme) { selectedTab = "Directory" }
                    "Payments", "Collect", "Expenses" -> key(selectedTab) { PaymentsScreen(database, theme, selectedTab) }
                    "Cash Submit" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Spacer(Modifier.height(12.dp))
                        OneHeading("Cash Submit", fontSize = 23.sp)
                        CashSubmissionSection(database, theme) { revision++ }
                        HeadingRow("Cash history")
                        w.cash.asReversed().forEach { PairLine(it[0],"AED "+fmt(it[2].toDouble())) }
                        ShortagePanel(database,theme) { revision++ }
                    }
                    "Reports" -> if(one) Analytics(w,::navigate) else {
                        WeeklyClosingPanel(database, theme) { }
                        ReportsScreen(database, theme)
                    }
                    "Settings" -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { SettingsScreen(database, { selectedTab = if(it=="Shops") "Directory" else it }, selectedTheme, { index -> selectedTheme = index; preferences.edit().putInt("abd_one_theme", index).apply() }, selectedFont, { index -> selectedFont = index; preferences.edit().putInt("selected_font", index).apply() }, theme, compactDashboard, { compactDashboard = it; preferences.edit().putBoolean("compact_dashboard", it).apply() }, fontPercent, graphic, intensity, { graphic = it; preferences.edit().putInt("dashboard_graphic", it).apply() }, { intensity = it; preferences.edit().putInt("graphic_intensity", it).apply() }, typeStyle, { value -> typeStyle = value; preferences.edit().putInt("type_style", value).apply() }) { value -> fontPercent = value; preferences.edit().putInt("font_percent", value).apply() } }
                }
            }
        }
    }
    }
}

@Composable
private fun HomeScreen(theme: AppTheme, compact: Boolean, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val database = remember { AbdDatabase(context.applicationContext) }
    val shops = remember { database.allShops() }
    val totalDue = shops.sumOf { it.totalDue }
    val collected = shops.sumOf { it.collection }
    val today = database.dailySummary()
    var showToday by remember { mutableStateOf(true) }
    val pending = shops.sumOf { (it.totalDue - it.collection).coerceAtLeast(0.0) }
    val positiveDue = shops.sumOf { it.totalDue.coerceAtLeast(0.0) }
    val recovered = shops.sumOf { it.collection.coerceIn(0.0, it.totalDue.coerceAtLeast(0.0)) }
    val progress = if (positiveDue > 0) (recovered / positiveDue).toFloat().coerceIn(0f, 1f) else 0f
    val date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai"))
    val gap = if (compact) 10.dp else 16.dp
    Spacer(Modifier.height(gap))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BrandImage(AbdIconStudio.logoResource(LocalContext.current), Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            OneHeading("ABD ONE", fontSize = 20.sp)
            Text(date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.US)), fontSize = 11.sp, color = theme.accent)
        }
        Surface(shape = RoundedCornerShape(10.dp), color = theme.panel) {
            Text("${shops.size} POS", modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), fontSize = 11.sp, color = theme.accent)
        }
    }
    val quotes = listOf("Consistency creates progress.", "Every detail matters.", "Small steps build lasting results.", "Stay focused on what matters.", "Discipline delivers results.", "Make today count.", "Progress begins with action.")
    if (context.getSharedPreferences("abd_settings", android.content.Context.MODE_PRIVATE).getBoolean("daily_quote", true)) {
        Text(quotes[date.dayOfYear % quotes.size], fontSize = 11.sp, fontStyle = FontStyle.Italic, color = theme.accent, modifier = Modifier.padding(top = 6.dp))
    }
    Spacer(Modifier.height(gap))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OneHeading("COLLECTION OVERVIEW", Modifier.weight(1f), fontSize = 11.sp, color = theme.accent)
        Text(if (database.isActiveWeekClosed()) "CLOSED" else if (database.activeWeek() == null) "NO WEEK" else "OPEN", fontSize = 10.sp, color = theme.accent)
    }
    Spacer(Modifier.height(8.dp))
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = theme.panel) {
        Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf("TODAY", "THIS WEEK").forEachIndexed { index, title ->
                val selected = showToday == (index == 0)
                Surface(modifier = Modifier.weight(1f).clickable { showToday = index == 0 }, shape = RoundedCornerShape(9.dp), color = if (selected) theme.accent else theme.panel) {
                    Text(title, modifier = Modifier.padding(vertical = 9.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = theme.panel, border = androidx.compose.foundation.BorderStroke(1.dp, theme.accent.copy(alpha = 0.25f))) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(theme.accent))
            Column(Modifier.weight(1f).padding(if (compact) 14.dp else 20.dp)) {
                OneHeading(if (showToday) "NET CASH TODAY" else "WEEKLY COLLECTION", color = theme.accent, fontSize = 11.sp)
                Spacer(Modifier.height(5.dp))
                Text(money(if (showToday) today.netCollection else collected), fontSize = if (compact) 30.sp else 34.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Normal)
                Spacer(Modifier.height(5.dp))
                Text(database.activeWeek()?.let { "Week of $it" } ?: "Import weekly balances to begin", fontSize = 11.sp, color = theme.accent)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    val figures = if (showToday) listOf("Collection" to today.collections, "Commission" to today.commissions, "Expenses" to today.expenses, "Weekly pending" to pending)
        else listOf("Total due" to totalDue, "Collected" to collected, "Pending" to pending)
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = theme.panel) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            figures.forEachIndexed { index, figure ->
                if (index > 0) HorizontalDivider(color = theme.accent.copy(alpha = 0.12f))
                Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 7.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(figure.first, Modifier.weight(1f), fontSize = 12.sp, fontStyle = FontStyle.Normal)
                    Text(money(figure.second), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Normal)
                }
            }
        }
    }
    Spacer(Modifier.height(gap))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OneHeading("WEEKLY RECOVERY", Modifier.weight(1f), color = theme.accent, fontSize = 10.sp)
        Text("${(progress * 100).roundToInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
    Spacer(Modifier.height(5.dp))
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)), color = theme.accent, trackColor = theme.accent.copy(alpha = 0.12f))
    Spacer(Modifier.height(gap))
    Button(onClick = { onNavigate("Shops") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) {
        Icon(Icons.Default.AddCard, null)
        Spacer(Modifier.width(8.dp))
        OneHeading("START COLLECTION", fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, null)
    }
    Spacer(Modifier.height(8.dp))
    val actions = listOf(Triple("Payments", Icons.Default.Payments, "Payments"), Triple("Cash submit", Icons.Default.AccountBalanceWallet, "Cash Submit"), Triple("Import center", Icons.Default.Description, "Import Center"), Triple("Work done", Icons.Default.CheckCircle, "Work Done"))
    actions.chunked(2).forEach { group ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.forEach { action ->
                Surface(Modifier.weight(1f).clickable { onNavigate(action.third) }, shape = RoundedCornerShape(12.dp), color = theme.panel) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = if (compact) 11.dp else 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(action.second, null, tint = theme.accent, modifier = Modifier.size(19.dp))
                        Text(action.first, Modifier.weight(1f), fontSize = 11.sp, fontStyle = FontStyle.Normal)
                        Icon(Icons.Default.ChevronRight, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    ShortagePanel(database, theme)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ShopsScreen(database: AbdDatabase, theme: AppTheme, pendingOnly: Boolean = false) {
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var selectedShop by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    val importContext = LocalContext.current
    val importScope = rememberCoroutineScope()
    var importRows by remember { mutableStateOf<List<ShopRecord>>(emptyList()) }
    var importWeek by remember { mutableStateOf(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.FRIDAY)).toString()) }
    var importing by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            importScope.launch {
                try {
                    importRows = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        importContext.contentResolver.openInputStream(uri)?.use { WeeklyExcel.read(it) } ?: error("Cannot open file")
                    }
                } catch (e: Exception) { message = e.message ?: "Import failed" }
                finally { importing = false }
            }
        }
    }
    var dayFilter by remember { mutableStateOf(if (pendingOnly) "Monday pending" else "All") }
    var assignDay by remember { mutableStateOf<String?>(null) }
    var editArea by remember { mutableStateOf<ShopRecord?>(null) }
    val routePrefs = importContext.getSharedPreferences("abd_skipped_shops", android.content.Context.MODE_PRIVATE)
    val weekKey = database.activeWeek() ?: "unassigned"
    var skipped by remember(weekKey) { mutableStateOf(routePrefs.getStringSet(weekKey, emptySet())?.toSet() ?: emptySet()) }
    val allShops = remember(refresh) { database.allShops() }
    val activeSkipped = skipped.filter { pos -> allShops.any { it.posId == pos && kotlin.math.abs(it.totalDue - it.collection) > 0.005 } }.toSet()
    fun updateSkipped(pos: String, skip: Boolean) {
        skipped = if (skip) skipped + pos else skipped - pos
        routePrefs.edit().putStringSet(weekKey, skipped).apply()
    }
    val shops = remember(query, refresh, dayFilter, skipped) {
        database.searchShops(query).filter {
            dayFilter == "All" || (dayFilter == "Monday pending" && it.totalDue - it.collection > 0.005) ||
            (dayFilter == "Unassigned" && it.collectionDay.isBlank()) || (dayFilter == "Skipped" && it.posId in activeSkipped) ||
            it.collectionDay == dayFilter
        }.sortedBy { it.shopName.lowercase(Locale.ROOT) }
    }
    fun nextShop(pos: String): String? {
        val index = shops.indexOfFirst { it.posId == pos }
        if (index < 0) return null
        return shops.drop(index + 1).firstOrNull { kotlin.math.abs(it.totalDue - it.collection) > 0.005 && (dayFilter == "Skipped" || it.posId !in skipped) }?.posId
    }
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            OneHeading("Shops", fontSize = 23.sp)
            Text("${shops.size} shops in this view", color = Color.Gray, fontSize = 12.sp)
        }
        Button(onClick = { showAdd = true }, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(5.dp))
            Text("Add shop")
        }
    }
    OutlinedButton(enabled = !importing, onClick = { picker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }, modifier = Modifier.fillMaxWidth()) { Text(if (importing) "Reading Excel..." else "Import weekly Excel") }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = query, onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        placeholder = { Text("Search shop name or POS ID") },
        singleLine = true
    )
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("All", "Friday", "Saturday", "Sunday", "Monday pending", "Skipped", "Unassigned").forEach { day ->
            FilterChip(selected = dayFilter == day, onClick = { dayFilter = day }, label = { Text(if (day == "Skipped") "Skipped (${activeSkipped.size})" else if (day == "Monday pending") "Pending" else day, fontSize = 12.sp) })
        }
    }
    if (dayFilter in listOf("Friday", "Saturday", "Sunday")) {
        OutlinedButton(onClick = { assignDay = dayFilter }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, null)
            Text("Select shops for $dayFilter")
        }
    }
    assignDay?.let { target ->
        var search by remember(target) { mutableStateOf("") }
        var area by remember(target) { mutableStateOf("") }
        val selected = remember(target) { mutableStateListOf<String>() }
        val candidates = remember(search, refresh, target) { database.searchShops(search).filter { it.collectionDay.isBlank() } }
        AlertDialog(onDismissRequest = { assignDay = null }, title = { OneHeading("Select shops for $target") }, text = {
            Column {
                OutlinedTextField(search, { search = it }, label = { Text("Search shop or POS") }, singleLine = true)
                OutlinedTextField(area, { area = it }, label = { Text("Area name for selected shops") }, singleLine = true)
                Text("${selected.size} selected • Unassigned shops only", fontSize = 12.sp)
                LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    items(candidates, key = { it.posId }) { shop ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(shop.posId in selected, { if (it) selected.add(shop.posId) else selected.remove(shop.posId) })
                            Column(Modifier.weight(1f)) {
                                Text(shop.shopName, fontSize = 13.sp)
                                Text("POS ${shop.posId}", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(enabled = selected.isNotEmpty() && area.isNotBlank(), onClick = {
            try {
                selected.forEach { database.updateShopArea(it, area.trim(), target) }
                message = "${selected.size} shops assigned to $target"
            } catch (e: Exception) { message = e.message ?: "Assignment incomplete; check saved shops" }
            refresh++
            assignDay = null
        }) { Text("Assign shops") } }, dismissButton = { TextButton(onClick = { assignDay = null }) { Text("Cancel") } })
    }
    if (message.isNotBlank()) {
        Text(message, color = theme.accent, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
    Spacer(Modifier.height(10.dp))
    if (shops.isEmpty()) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
            Column(Modifier.padding(20.dp)) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = theme.accent)
                Spacer(Modifier.height(8.dp))
                Text(if (query.isNotBlank()) "No matching shops" else if (dayFilter == "All") "No shops added yet" else "No shops in $dayFilter", fontWeight = FontWeight.Bold)
                Text(if (dayFilter in listOf("Friday", "Saturday", "Sunday")) "Use Select shops to assign existing shops to this day." else "Add a shop or import your weekly Excel file.", color = Color.Gray, fontSize = 12.sp)
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
            items(shops, key = { it.posId }) { shop ->
                Card(Modifier.fillMaxWidth().clickable { selectedShop = shop.posId }, colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(11.dp)) {
                        Text(shop.shopName, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontStyle = FontStyle.Normal)
                        Text("POS ID: ${shop.posId}" + if (shop.bindWith.isNotBlank()) "  •  ${shop.bindWith}" else "", color = Color.Gray, fontSize = 11.sp)
                        Text("${shop.collectionDay.ifBlank { "Unassigned" }} • ${shop.area.ifBlank { "No area" }}" + if (shop.posId in activeSkipped) " • SKIPPED" else "", fontSize = 11.sp)
                        
                        Spacer(Modifier.height(5.dp))
                        ShopAmount("TOTAL DUE", shop.totalDue, theme)
                        HorizontalDivider(Modifier.padding(vertical = 7.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) { ShopAmount("COLLECTION", shop.collection, theme) }
                            Box(Modifier.weight(1f)) { ShopAmount(if (shop.totalDue - shop.collection < -0.005) "CREDIT" else "PENDING", kotlin.math.abs(shop.totalDue - shop.collection), theme) }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { editArea = shop }) { Text("Area / day", fontSize = 11.sp) }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { selectedShop = shop.posId }) { Text("Collect", fontSize = 12.sp); Icon(Icons.Default.ChevronRight, null, Modifier.size(16.dp)) }
                        }
                    }
                }
            }
        }
    }
    selectedShop?.let { pos ->
        val shop = remember(pos, refresh) { database.getShop(pos) }
        if (shop != null) {
            var amount by remember(pos) { mutableStateOf("") }
            var saved by remember(pos) { mutableStateOf(false) }
            var error by remember(pos) { mutableStateOf("") }
            val balance = shop.totalDue - shop.collection
            AlertDialog(onDismissRequest = { selectedShop = null }, title = { Text(shop.shopName) }, text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("POS ${shop.posId} • ${shop.area.ifBlank { "Unassigned" }}")
                    ShopAmount("TOTAL DUE", shop.totalDue, theme)
                    ShopAmount("COLLECTION", shop.collection, theme)
                    ShopAmount(if (balance < 0) "CREDIT BALANCE" else "PENDING", kotlin.math.abs(balance), theme)
                    if (saved) Text("Collection saved", color = theme.accent)
                    else if (kotlin.math.abs(balance) > 0.005) {
                        OutlinedTextField(amount, { amount = it }, label = { Text(if (balance < 0) "Credit payout (AED)" else "Collection (AED)") }, singleLine = true)
                        OutlinedButton(onClick = { amount = String.format(Locale.US, "%.2f", kotlin.math.abs(balance)) }) { Text("Full balance") }
                        Button(onClick = {
                            val value = amount.toDoubleOrNull()
                            if (value == null || !value.isFinite() || value <= 0 || value > kotlin.math.abs(balance) + 0.000001) error = "Enter an amount within the remaining balance."
                            else try {
                                database.recordCollection(pos, if (balance < 0) -value else value)
                                saved = true
                                if (kotlin.math.abs(balance) - value < 0.005) updateSkipped(pos, false)
                                error = ""
                                refresh++
                            } catch (e: Exception) { error = e.message ?: "Unable to save collection" }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Confirm payment") }
                    } else Text("Balance settled")
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            }, confirmButton = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = { selectedShop = null }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("BACK", fontSize = 11.sp) }
                    Button(onClick = {
                        val next = nextShop(pos)
                        if (kotlin.math.abs(balance) > 0.005) updateSkipped(pos, true)
                        selectedShop = next
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE5AD55), contentColor = Color(0xFF20150B)), contentPadding = PaddingValues(4.dp)) { Text("SKIP", fontSize = 11.sp) }
                    Button(onClick = {
                        updateSkipped(pos, false)
                        selectedShop = nextShop(pos)
                    }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("NEXT", fontSize = 11.sp) }
                }
            })
        }
    }
    if (importRows.isNotEmpty()) {
        AlertDialog(onDismissRequest = { importRows = emptyList() }, title = { OneHeading("Confirm weekly import") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(importWeek, { importWeek = it }, label = { Text("Friday date (YYYY-MM-DD)") }, singleLine = true)
                Text("Shops: ${importRows.size}")
                Text("Positive dues: ${money(importRows.sumOf { it.totalDue.coerceAtLeast(0.0) })}")
                Text("Shop credits: ${money(-importRows.sumOf { it.totalDue.coerceAtMost(0.0) })}")
                importRows.take(10).forEach { Text("${it.posId} • ${it.shopName}: ${money(it.totalDue)}", fontSize = 12.sp) }
                if (importRows.size > 10) Text("Showing first 10 shops")
            }
        }, confirmButton = { TextButton(onClick = {
            try {
                val count = database.importWeeklyShops(importWeek.trim(), importRows)
                message = "Imported $count shops"
                importRows = emptyList()
                refresh++
            } catch (e: Exception) { message = e.message ?: "Import failed"; importRows = emptyList() }
        }) { Text("Confirm import") } }, dismissButton = { TextButton(onClick = { importRows = emptyList() }) { Text("Cancel") } })
    }
    editArea?.let { shop ->
        var area by remember(shop.posId) { mutableStateOf(shop.area) }
        var day by remember(shop.posId) { mutableStateOf(shop.collectionDay.ifBlank { "Friday" }) }
        AlertDialog(onDismissRequest = { editArea = null }, title = { OneHeading("Assign collection area") }, text = {
            Column {
                OutlinedTextField(area, { area = it }, label = { Text("Area name") }, singleLine = true)
                listOf("Friday", "Saturday", "Sunday").forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = day == option, onClick = { day = option }); Text(option) }
                }
            }
        }, confirmButton = { TextButton(enabled = area.isNotBlank(), onClick = { try { database.updateShopArea(shop.posId, area, day); refresh++; editArea = null } catch (e: Exception) { message = e.message ?: "Unable to save area"; editArea = null } }) { Text("Save") } }, dismissButton = { TextButton(onClick = { editArea = null }) { Text("Cancel") } })
    }
    if (showAdd) {
        AddShopDialog(theme, onDismiss = { showAdd = false }, onSave = { pos, name, bind, due ->
            try {
                require(database.getShop(pos) == null) { "POS ID already exists" }
                database.upsertImportedShop(ShopRecord(pos, name, bind, due))
                refresh++
                message = "Shop saved successfully."
                showAdd = false
            } catch (e: Exception) {
                message = e.message ?: "Unable to save shop."
            }
        })
    }
}

@Composable
internal fun AddShopDialog(theme: AppTheme, onDismiss: () -> Unit, onSave: (String, String, String, Double) -> Unit) {
    var posId by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var bindWith by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { OneHeading("Add shop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(posId, { posId = it }, label = { Text("POS ID") }, singleLine = true)
                OutlinedTextField(shopName, { shopName = it }, label = { Text("Shop name") }, singleLine = true)
                OutlinedTextField(bindWith, { bindWith = it }, label = { Text("Bind with (optional)") }, singleLine = true)
                OutlinedTextField(due, { due = it }, label = { Text("Total due (AED)") }, singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = due.toDoubleOrNull()
                when {
                    posId.isBlank() || shopName.isBlank() -> error = "POS ID and shop name are required."
                    amount == null || !amount.isFinite() -> error = "Enter a valid total due."
                    else -> onSave(posId.trim(), shopName.trim(), bindWith.trim(), amount)
                }
            }) { Text("Save", color = theme.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ShopAmount(label: String, amount: Double, theme: AppTheme) {
    Column {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f), fontWeight = FontWeight.Bold)
        Text(money(amount), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun money(value: Double): String = String.format(Locale.US, "AED %,.2f", value)

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier, theme: AppTheme) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f), fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ActionTile(title: String, subtitle: String, icon: ImageVector, theme: AppTheme, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = theme.accent)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SimpleScreen(title: String, description: String) {
    Spacer(Modifier.height(26.dp))
    OneHeading(title, fontSize = 25.sp)
    Spacer(Modifier.height(8.dp))
    Text(description, color = Color.Gray)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
internal fun appFontFamily(index: Int): FontFamily = when (index) {
    1 -> FontFamily(
        Font(R.font.alegreya_variable, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.alegreya_variable, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.alegreya_variable, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.alegreya_variable, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
    )
    21 -> FontFamily(listOf(400,500,600,700,800,900).map { w ->
        Font(R.font.geist_abd, weight=FontWeight(w), variationSettings=FontVariation.Settings(FontVariation.weight(w)))
    })
    2 -> FontFamily.Default
    3 -> FontFamily(Font(R.font.poppins_abd, weight = FontWeight.Bold))
    4 -> FontFamily(Font(R.font.montserrat_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    5 -> FontFamily(Font(R.font.inter_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    6 -> FontFamily(Font(R.font.roboto_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    7 -> FontFamily(Font(R.font.outfit_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    8 -> FontFamily(Font(R.font.manrope_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    9 -> FontFamily(Font(R.font.plusjakartasans_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    10 -> FontFamily(Font(R.font.dmsans_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    11 -> FontFamily(Font(R.font.urbanist_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    12 -> FontFamily(Font(R.font.sora_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    13 -> FontFamily(Font(R.font.rubik_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    14 -> FontFamily(Font(R.font.exo2_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    15 -> FontFamily(Font(R.font.rajdhani_abd, weight = FontWeight.Bold))
    16 -> FontFamily(Font(R.font.barlow_abd, weight = FontWeight.Bold))
    17 -> FontFamily(Font(R.font.oswald_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    18 -> FontFamily(Font(R.font.lato_abd, weight = FontWeight.Bold))
    19 -> FontFamily(Font(R.font.spacegrotesk_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))))
    20 -> FontFamily(
        Font(R.font.lexend_abd, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.lexend_abd, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.lexend_abd, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.lexend_abd, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
    )
    else -> FontFamily(
        Font(R.font.nunito_variable, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.nunito_variable, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.nunito_variable, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(R.font.nunito_variable, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
    )
}

internal fun appTypography(family: FontFamily, style: Int): Typography {
    val weight = if (style == 1 || style == 3) FontWeight.Bold else FontWeight.Normal
    val bodyWeight = if (style == 1 || style == 3) FontWeight.Medium else FontWeight.Normal
    val slant = if (style >= 2) FontStyle.Italic else FontStyle.Normal
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        displayMedium = base.displayMedium.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        headlineLarge = base.headlineLarge.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        headlineMedium = base.headlineMedium.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        titleSmall = base.titleSmall.copy(fontFamily = family, fontWeight = weight, fontStyle = slant),
        bodyLarge = base.bodyLarge.copy(fontFamily = family, fontWeight = bodyWeight, fontStyle = slant),
        bodyMedium = base.bodyMedium.copy(fontFamily = family, fontWeight = bodyWeight, fontStyle = slant),
        bodySmall = base.bodySmall.copy(fontFamily = family, fontWeight = bodyWeight, fontStyle = slant),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = bodyWeight, fontStyle = slant),
        labelMedium = base.labelMedium.copy(fontFamily = family, fontWeight = bodyWeight, fontStyle = slant),
        labelSmall = base.labelSmall.copy(fontFamily = family, fontWeight = bodyWeight, fontStyle = slant)
    )
}

@Composable
private fun SettingsScreen(database: AbdDatabase, navigate: (String) -> Unit, selected: Int, onSelect: (Int) -> Unit, selectedFont: Int, onFontSelect: (Int) -> Unit, theme: AppTheme, compactDashboard: Boolean, onCompactDashboard: (Boolean) -> Unit, fontPercent: Int, graphic: Int, intensity: Int, onGraphic: (Int) -> Unit, onIntensity: (Int) -> Unit, typeStyle: Int, onTypeStyle: (Int) -> Unit, onFontPercent: (Int) -> Unit) {
    val prefs = LocalContext.current.getSharedPreferences("abd_settings", android.content.Context.MODE_PRIVATE)
    var quote by remember { mutableStateOf(prefs.getBoolean("daily_quote", true)) }
    var openingEnabled by remember { mutableStateOf(prefs.getBoolean("opening_enabled", true)) }
    var openingStyle by remember { mutableIntStateOf(prefs.getInt("opening_style", 0).coerceIn(0, 9)) }
    var openingShuffle by remember { mutableStateOf(prefs.getBoolean("opening_shuffle", false)) }
    var previewOpening by remember { mutableStateOf(false) }

    var section by remember { mutableStateOf<String?>(null) }
    var reportTemplate by remember { mutableStateOf(prefs.getString("report_template","Classic Blue") ?: "Classic Blue") }
    Spacer(Modifier.height(12.dp))
    OneHeading("Settings", fontSize = 25.sp)
    Text("Personalisation and business tools", fontSize = 12.sp, color = theme.accent)
    Spacer(Modifier.height(10.dp))
    if (section == null) {
        Surface(Modifier.fillMaxWidth(), color = theme.panel, shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BrandImage(AbdIconStudio.logoResource(LocalContext.current), Modifier.size(54.dp))
                Column(Modifier.weight(1f)) {
                    OneHeading("ABD ONE")
                    Text(themes[selected].name, fontSize = 12.sp, color = theme.accent)
                    Text(database.activeWeek()?.let { "Active week: $it" } ?: "No active week", fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OneHeading("PERSONALISATION", fontSize = 11.sp, color = theme.accent)
        val sections = listOf(
            Triple("Colour themes", themes[selected].name, Icons.Default.Palette),
            Triple("App Icon Studio", "14 launcher designs", Icons.Default.Apps),
            Triple("Opening animation", if (openingEnabled) "Enabled • 10 styles" else "Off", Icons.Default.PlayCircle),
            Triple("Typography", "$fontPercent% • 22 font choices", Icons.Default.TextFields),
            Triple("Dashboard", if (compactDashboard) "Compact Manager" else "Premium Balanced", Icons.Default.Dashboard),
            Triple("Report templates", reportTemplate, Icons.Default.Description),
            Triple("General appearance", "Quote and reset", Icons.Default.Tune)
        )
        sections.forEach { item ->
            SettingsMenuRow(item.first,item.second,item.third,theme) { section = item.first }
        }
        Spacer(Modifier.height(12.dp))
        OneHeading("BUSINESS & DATA", fontSize = 11.sp, color = theme.accent)
        SettingsMenuRow("Shop areas and days","Manage collection assignments",Icons.Default.Store,theme) { navigate("Shops") }
        SettingsMenuRow("Import Center","Excel and verified PDF invoices",Icons.Default.Description,theme) { navigate("Import Center") }
        SettingsMenuRow("Payments & expenses","Bonus, Wi-Fi and expense categories",Icons.Default.Payments,theme) { navigate("Payments") }
        SettingsMenuRow("Weekly closing and reports","Review and export",Icons.Default.Assessment,theme) { navigate("Reports") }
        SettingsMenuRow("Collection corrections","Review and reverse an incorrect entry",Icons.Default.History,theme) { section = "Collection corrections" }
        SettingsMenuRow("Data export","Save an encrypted data snapshot",Icons.Default.Security,theme) { section = "Data export" }
        Spacer(Modifier.height(14.dp))
        Text("Local-first Android app • ABD ONE", fontSize = 11.sp, color = theme.accent)
        Spacer(Modifier.height(14.dp))
    } else {
        TextButton(onClick = { section = null }) { Text("‹  All settings") }
        OneHeading(section.orEmpty(), fontSize = 19.sp)
        when (section) {
            "App Icon Studio" -> { AppIconStudio(theme) }
            "General appearance" -> {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Daily motivational quote", modifier = Modifier.weight(1f))
        Switch(checked = quote, onCheckedChange = { quote = it; prefs.edit().putBoolean("daily_quote", it).apply() })
    }
    OutlinedButton(onClick = { onSelect(themes.lastIndex); onFontSelect(21); onFontPercent(100); onTypeStyle(0); onGraphic(0); onIntensity(30); onCompactDashboard(true); quote = true; prefs.edit().putBoolean("daily_quote", true).apply() }, modifier = Modifier.fillMaxWidth()) { Text("Restore default appearance") }

            }
            "Opening animation" -> {
    Spacer(Modifier.height(20.dp))
    OneHeading("OPENING SCREEN")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Show opening screen", modifier = Modifier.weight(1f))
        Switch(checked = openingEnabled, onCheckedChange = { openingEnabled = it; prefs.edit().putBoolean("opening_enabled", it).apply() })
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Hourly opening colour rotation", modifier = Modifier.weight(1f))
        Switch(checked = openingShuffle, onCheckedChange = { openingShuffle = it; prefs.edit().putBoolean("opening_shuffle", it).apply() })
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        openingColors.forEachIndexed { index, color ->
            Card(onClick = { openingStyle = index; openingShuffle = false; prefs.edit().putInt("opening_style", index).putBoolean("opening_shuffle", false).apply() }, modifier = Modifier.width(110.dp), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if(index==0) GalaxySky(Modifier.fillMaxWidth().height(140.dp),true) else AbdOpeningArtwork(index, color, Modifier.fillMaxWidth().height(140.dp), animate = false)
                    Text(if(index==0) "Galaxy" else openingStyleNames[index], fontSize = 10.sp, modifier = Modifier.padding(4.dp))
                    Text(if (openingStyle == index && !openingShuffle) "Selected" else "Select", color = theme.accent, fontSize = 10.sp, modifier = Modifier.padding(bottom = 6.dp))
                }
            }
        }
    }
    OutlinedButton(onClick = { previewOpening = true }, modifier = Modifier.fillMaxWidth()) { Text("Preview opening animation") }
    if (previewOpening) {
        val previewStyle = if (openingShuffle) java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Dubai")).hour % openingColors.size else openingStyle
        AlertDialog(onDismissRequest = { previewOpening = false }, title = { OneHeading(if(previewStyle==0) "Galaxy" else openingStyleNames[previewStyle]) }, text = {
            if(previewStyle==0) Box(Modifier.fillMaxWidth().height(340.dp)) { GalaxyLaunch { previewOpening=false } } else AbdOpeningArtwork(previewStyle, openingColors[previewStyle], Modifier.fillMaxWidth().height(340.dp))
        }, confirmButton = { TextButton(onClick = { previewOpening = false }) { Text("Done") } })
    }

            }
            "Typography" -> {
    HeadingFontPicker()
    Spacer(Modifier.height(16.dp))
    OneHeading("FONT SIZE: $fontPercent%")
    Slider(value = fontPercent.toFloat(), onValueChange = { onFontPercent(it.roundToInt()) }, valueRange = 85f..120f, steps = 34)
    TextButton(onClick = { onFontPercent(100) }) { Text("Reset to 100%") }
    OneHeading("FONT STYLE")
    listOf("Regular", "Bold", "Italic", "Bold Italic").forEachIndexed { index, label ->
        Row(Modifier.fillMaxWidth().clickable { onTypeStyle(index) }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = typeStyle == index, onClick = { onTypeStyle(index) })
            Text(label, fontWeight = if (index % 2 == 1) FontWeight.Bold else FontWeight.Normal, fontStyle = if (index >= 2) FontStyle.Italic else FontStyle.Normal)
        }
    }
    OneHeading("FONT FAMILY", fontSize = 12.sp)
    Spacer(Modifier.height(9.dp))
    val fontNames = listOf("Nunito", "Alegreya", "System Default", "Poppins", "Montserrat", "Inter", "Roboto", "Outfit", "Manrope", "Plus Jakarta Sans", "DM Sans", "Urbanist", "Sora", "Rubik", "Exo 2", "Rajdhani", "Barlow", "Oswald", "Lato", "Space Grotesk", "Lexend", "Geist")
    fontNames.forEachIndexed { index, fontName ->
        Card(Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onFontSelect(index) }, colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(13.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(fontName, Modifier.weight(1f), fontFamily = appFontFamily(index), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (selectedFont == index) Icon(Icons.Default.CheckCircle, null, tint = theme.accent)
            }
        }
    }

            }
            "Dashboard" -> {
    Spacer(Modifier.height(22.dp))
    OneHeading("DASHBOARD LAYOUT")
    listOf("Premium Balanced", "Compact Manager").forEachIndexed { index, name ->
        Row(Modifier.fillMaxWidth().clickable { onCompactDashboard(index == 1) }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = compactDashboard == (index == 1), onClick = { onCompactDashboard(index == 1) })
            Text(name)
        }
    }
    OneHeading("DASHBOARD BACKGROUND")
    Text("Intensity: $intensity%")
    Slider(value = intensity.toFloat(), onValueChange = { onIntensity(it.roundToInt()) }, valueRange = 0f..100f)
    graphicNames.forEachIndexed { index, name ->
        Row(Modifier.fillMaxWidth().clickable { onGraphic(index) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = graphic == index, onClick = { onGraphic(index) })
            Box(Modifier.size(48.dp, 32.dp).background(theme.background).dashboardGraphic(index, 85))
            Spacer(Modifier.width(10.dp))
            Text(name)
        }
    }

            }
            "Colour themes" -> {
    Spacer(Modifier.height(20.dp))
    OneHeading("COLOUR THEMES", fontSize = 12.sp)
    Text("Choose your app interface theme", color = Color.Gray, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        (listOf(themes.lastIndex) + (0 until themes.lastIndex)).forEach { index ->
            val item = themes[index]
            Card(
                Modifier.fillMaxWidth().clickable { onSelect(index) },
                colors = CardDefaults.cardColors(containerColor = item.panel),
                shape = RoundedCornerShape(13.dp)
            ) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(22.dp).background(item.accent, RoundedCornerShape(7.dp)))
                    Spacer(Modifier.width(12.dp))
                    Text(item.name, Modifier.weight(1f), color = if (index in listOf(2,11,12,18,24,themes.lastIndex)) Color.DarkGray else Color.White)
                    if (selected == index) Icon(Icons.Default.CheckCircle, null, tint = item.accent)
                }
            }
        }
    }
            }
            "Report templates" -> {
                val options = listOf("Classic Blue" to Color(0xFFDCE5EF),"Soft Grey" to Color(0xFFE3E3E3),"Warm Excel" to Color(0xFFF5C8AE))
                options.forEach { (name, tint) ->
                    Card(onClick = { reportTemplate = name; prefs.edit().putString("report_template",name).apply() }, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.size(64.dp,48.dp).background(Color.White).padding(5.dp),verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.fillMaxWidth().height(9.dp).background(tint))
                                repeat(3) { Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFFDDDDDD))) }
                            }
                            Text(name, Modifier.weight(1f),fontWeight = FontWeight.Medium)
                            RadioButton(selected = name == reportTemplate,onClick = { reportTemplate = name; prefs.edit().putString("report_template",name).apply() })
                        }
                    }
                }
                Text("Used as the default for new reports.",fontSize = 12.sp)
            }
            "Collection corrections" -> { CollectionCorrectionPanel(database,theme) }
            "Data export" -> { DataExportPanel(database,theme) }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SettingsMenuRow(title: String, subtitle: String, icon: ImageVector, theme: AppTheme, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(vertical=3.dp).clickable(onClick=onClick), shape=RoundedCornerShape(12.dp), color=theme.panel) {
        Row(Modifier.padding(horizontal=12.dp, vertical=10.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Icon(icon,null,tint=theme.accent,modifier=Modifier.size(23.dp))
            Column(Modifier.weight(1f)) {
                Text(title,fontSize=14.sp,fontWeight=FontWeight.SemiBold,fontStyle=FontStyle.Normal)
                Text(subtitle,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurface.copy(alpha=.72f),fontStyle=FontStyle.Normal)
            }
            Icon(Icons.Default.ChevronRight,null,tint=theme.accent)
        }
    }
}

private val graphicNames = listOf("Off", "Crimson Flow", "Red Cyber Matrix", "Royal Red Marble", "Crimson Particles", "Neon Lime Waves", "Digital Lime", "Carbon Lime", "Lime Energy", "Midnight Geometry", "Digital Finance", "Electric Ocean", "Titanium Matrix", "Emerald Silk", "Liquid Glass", "Black Platinum", "Royal Aurora", "Platinum White", "Stealth Black", "Holographic Fusion", "Solar Eclipse")
private val graphicColors = listOf(Color(0xFFFF405A), Color(0xFFFF4747), Color(0xFFF58A9B), Color(0xFFFF496C), Color(0xFFC4FF00), Color(0xFFAAFF33), Color(0xFFA3E635), Color(0xFFD4FF43), Color(0xFF5EA8FF), Color(0xFF36A5FF), Color(0xFF38E4FF), Color(0xFFCBD5E1), Color(0xFF34D399), Color(0xFFB5A2FF), Color(0xFFE5E7EB), Color(0xFFD18AFF), Color(0xFF2364AA), Color(0xFFC4C9CF), Color(0xFFA5B4FC), Color(0xFFFF9345))
private fun Modifier.dashboardGraphic(index: Int, intensity: Int): Modifier = drawBehind {
    if (index in 1..20 && intensity > 0) {
        val tint = graphicColors[index - 1]
        val alpha = intensity / 100f * 0.38f
        val w = size.width
        val h = size.height
        if (w > 0f && h > 0f) {
            drawRect(brush = Brush.radialGradient(listOf(tint.copy(alpha = alpha), Color.Transparent), center = Offset(w * 0.8f, h * 0.2f), radius = maxOf(w, h) * 0.7f))
            when (index) {
                1, 3, 5, 11, 13, 15, 16 -> for (i in 0..8) {
                    val y = h * i / 8f
                    val path = Path().apply { moveTo(0f, y); cubicTo(w * .35f, y - h * .22f, w * .65f, y + h * .22f, w, y) }
                    drawPath(path, tint.copy(alpha = alpha * .65f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                }
                2, 6, 10, 12 -> for (i in 0..10) {
                    val x = w * i / 10f
                    drawLine(tint.copy(alpha = alpha * .5f), Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                    drawCircle(tint.copy(alpha = alpha), 3.dp.toPx(), Offset(x, h * ((i * 7) % 11) / 11f))
                }
                4 -> for (i in 0..45) drawCircle(tint.copy(alpha = alpha), (1 + i % 4).dp.toPx(), Offset(w * ((i * 37) % 97) / 97f, h * ((i * 23) % 89) / 89f))
                7, 9, 17, 18 -> for (i in -8..16) drawLine(tint.copy(alpha = alpha * .45f), Offset(w * i / 8f, 0f), Offset(w * (i + 5) / 8f, h), 1.dp.toPx())
                else -> drawCircle(brush = Brush.radialGradient(listOf(tint.copy(alpha = alpha), Color.Transparent), center = Offset(w * .2f, h * .8f), radius = maxOf(w,h) * .6f), radius = maxOf(w,h) * .6f, center = Offset(w * .2f, h * .8f))
            }
        }
    }
}


@Composable
private fun WeeklyClosingPanel(database: AbdDatabase, theme: AppTheme, onChanged: () -> Unit) {
    var revision by remember { mutableIntStateOf(0) }
    val week = remember(revision) { database.activeWeek() }
    val closed = remember(revision) { database.isActiveWeekClosed() }
    var showReview by remember { mutableStateOf(false) }
    var showReopen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Card(Modifier.fillMaxWidth().padding(top = 12.dp), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
        Column(Modifier.padding(14.dp)) {
            OneHeading("WEEKLY CLOSING")
            Text(week?.let { "$it to ${java.time.LocalDate.parse(it).plusDays(6)}" } ?: "Import weekly Excel to start")
            Text(if (week == null) "No active week" else if (closed) "Closed" else "Open")
            if (week != null) Button(onClick = { if (closed) showReopen = true else showReview = true }) { Text(if (closed) "Reopen week" else "Review and close week") }
            if (message.isNotBlank()) Text(message, fontSize = 12.sp)
        }
    }
    if (showReview) {
        val checks = listOf("Friday collections reviewed", "Saturday collections reviewed", "Sunday collections reviewed", "Monday pending collections reviewed", "Bonus commission and expenses checked", "Cash submissions and denominations checked", "Pending shop reasons and remarks reviewed", "Outstanding cash shortages reviewed", "Weekly reports reviewed", "Backup saved")
        val checked = remember { mutableStateListOf<Boolean>().apply { repeat(checks.size) { add(false) } } }
        AlertDialog(onDismissRequest = { showReview = false }, title = { OneHeading("Weekly review checklist") }, text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                Text("Confirm each item manually. This checklist does not automatically verify your records.", fontSize = 12.sp)
                checks.forEachIndexed { index, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked[index], { checked[index] = it })
                        Text(label, Modifier.weight(1f), fontSize = 13.sp)
                    }
                }
            }
        }, confirmButton = { TextButton(enabled = checked.all { it }, onClick = {
            try { database.closeActiveWeek(true); revision++; onChanged(); message = "Week closed and archived" }
            catch (e: Exception) { message = e.message ?: "Closing failed" }
            showReview = false
        }) { Text("Confirm closing") } }, dismissButton = { TextButton(onClick = { showReview = false }) { Text("Cancel") } })
    }
    if (showReopen) AlertDialog(onDismissRequest = { showReopen = false }, title = { OneHeading("Reopen accounting week?") }, text = { Text("Existing records will be preserved. Review and close the week again after corrections.") }, confirmButton = {
        TextButton(onClick = {
            try { database.reopenActiveWeek(); revision++; onChanged(); message = "Week reopened" }
            catch (e: Exception) { message = e.message ?: "Unable to reopen" }
            showReopen = false
        }) { Text("Reopen") }
    }, dismissButton = { TextButton(onClick = { showReopen = false }) { Text("Cancel") } })
}


@Composable
internal fun ShortagePanel(database: AbdDatabase, theme: AppTheme, onSettled: () -> Unit = {}) {
    var revision by remember { mutableIntStateOf(0) }
    val shortages = remember(revision) { database.outstandingShortages() }
    val cash = remember(revision) { database.availableSettlementCash() }
    val today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).toString()
    val week = database.activeWeek() ?: java.time.LocalDate.parse(today).with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.FRIDAY)).toString()
    val end = java.time.LocalDate.parse(week).plusDays(6).toString()
    var selected by remember { mutableStateOf<AbdDatabase.OutstandingShortage?>(null) }
    var message by remember { mutableStateOf("") }
    Card(Modifier.fillMaxWidth().padding(top = 12.dp), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
        Column(Modifier.padding(14.dp)) {
            OneHeading("CASH SHORTAGES")
            Text("Today: ${money(shortages.filter { it.date == today }.sumOf { it.remaining })}")
            Text("Current week: ${money(shortages.filter { it.date in week..end }.sumOf { it.remaining })}")
            Text("Previous weeks: ${money(shortages.filter { it.date < week }.sumOf { it.remaining })}")
            Text("All outstanding: ${money(shortages.sumOf { it.remaining })}", color = theme.accent, fontWeight = FontWeight.Bold)
            Text("Unallocated extra cash: ${money(cash.sumOf { it.available })}", fontSize = 12.sp)
            shortages.forEach { shortage ->
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(shortage.date)
                        Text("Remaining: ${money(shortage.remaining)}", fontSize = 12.sp)
                    }
                    TextButton(enabled = !database.isActiveWeekClosed(), onClick = { selected = shortage }) { Text("Settle") }
                }
            }
            if (message.isNotBlank()) Text(message, fontSize = 12.sp)
        }
    }
    selected?.let { shortage ->
        val eligible = cash.filter { it.date >= shortage.date && it.id != shortage.submissionId }
        var cashId by remember(shortage.submissionId) { mutableStateOf<Long?>(null) }
        var amount by remember(shortage.submissionId) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { selected = null }, title = { OneHeading("Settle cash shortage") }, text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                Text("Outstanding: ${money(shortage.remaining)}")
                if (eligible.isEmpty()) Text("No extra submitted cash available. Record actual cash submission first.")
                eligible.forEach { source ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = cashId == source.id, onClick = { cashId = source.id; amount = minOf(source.available, shortage.remaining).toString() })
                        Text("${source.date} • #${source.id} • ${money(source.available)}")
                    }
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Settlement amount (AED)") }, singleLine = true)
            }
        }, confirmButton = { TextButton(enabled = cashId != null && (amount.toDoubleOrNull() ?: 0.0) > 0, onClick = {
            try { database.allocateShortageSettlement(shortage.submissionId, cashId!!, amount.toDouble()); revision++; onSettled(); message = "Settlement recorded" }
            catch (e: Exception) { message = e.message ?: "Settlement failed" }
            selected = null
        }) { Text("Confirm settlement") } }, dismissButton = { TextButton(onClick = { selected = null }) { Text("Cancel") } })
    }
}

@Composable
private fun ColumnScope.WorkDoneScreen(database: AbdDatabase, theme: AppTheme) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("abd_work_requests", android.content.Context.MODE_PRIVATE) }
    var refresh by remember { mutableIntStateOf(0) }
    var doneTab by remember { mutableStateOf(false) }
    var add by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val records = remember(refresh) {
        val array = org.json.JSONArray(prefs.getString("requests", "[]") ?: "[]")
        (0 until array.length()).map { array.getJSONObject(it) }
    }
    fun persist(rows: List<org.json.JSONObject>) {
        val array = org.json.JSONArray()
        rows.forEach { array.put(it) }
        check(prefs.edit().putString("requests", array.toString()).commit()) { "Unable to save request" }
        refresh++
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OneHeading("Work Done", fontSize = 23.sp, modifier = Modifier.weight(1f))
        Button(onClick = { add = true }) { Text("+ New") }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !doneTab, onClick = { doneTab = false }, label = { Text("PENDING (${records.count { !it.optBoolean("done") }})") }, modifier = Modifier.weight(1f))
        FilterChip(selected = doneTab, onClick = { doneTab = true }, label = { Text("DONE (${records.count { it.optBoolean("done") }})") }, modifier = Modifier.weight(1f))
    }
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    val visible = records.filter { it.optBoolean("done") == doneTab }.reversed()
    if (visible.isEmpty()) Text(if (doneTab) "No completed requests" else "No pending requests", modifier = Modifier.padding(vertical = 20.dp))
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
        items(visible, key = { it.getString("id") }) { item ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.optString("shop"), fontWeight = FontWeight.Bold)
                    Text("POS " + item.optString("pos"), fontSize = 11.sp, color = theme.accent)
                    Text(item.optString("request"))
                    Text("Created: " + item.optString("created"), fontSize = 11.sp)
                    if (doneTab) Text("Completed: " + item.optString("completed"), fontSize = 11.sp)
                    else Button(onClick = {
                        try {
                            val updated = records.map { row ->
                                if (row.getString("id") == item.getString("id")) org.json.JSONObject(row.toString()).put("done", true).put("completed", java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).toString()) else row
                            }
                            persist(updated)
                            error = ""
                        } catch (e: Exception) { error = e.message ?: "Unable to complete request" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("WORK DONE") }
                }
            }
        }
    }
    if (add) {
        var query by remember { mutableStateOf("") }
        var selected by remember { mutableStateOf<ShopRecord?>(null) }
        var request by remember { mutableStateOf("") }
        var dialogError by remember { mutableStateOf("") }
        val candidates = remember(query) { database.searchShops(query) }
        AlertDialog(onDismissRequest = { add = false }, title = { OneHeading("New shop request") }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(query, { query = it; selected = null }, label = { Text("Search shop / POS") }, singleLine = true)
                if (selected == null) LazyColumn(Modifier.heightIn(max = 180.dp)) {
                    items(candidates, key = { it.posId }) { shop ->
                        Text("${shop.shopName} • ${shop.posId}", modifier = Modifier.fillMaxWidth().clickable { selected = shop }.padding(10.dp), fontSize = 13.sp)
                    }
                } else Text(selected!!.shopName, fontWeight = FontWeight.Bold)
                OutlinedTextField(request, { request = it }, label = { Text("Request details") }, minLines = 2)
                if (dialogError.isNotBlank()) Text(dialogError, color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = {
            TextButton(enabled = selected != null && request.isNotBlank(), onClick = {
                try {
                    val shop = selected ?: error("Select a shop")
                    val row = org.json.JSONObject().put("id", java.util.UUID.randomUUID().toString()).put("pos", shop.posId).put("shop", shop.shopName).put("request", request.trim()).put("done", false).put("created", java.time.LocalDate.now(java.time.ZoneId.of("Asia/Dubai")).toString())
                    persist(records + row)
                    doneTab = false
                    add = false
                } catch (e: Exception) { dialogError = e.message ?: "Unable to save request" }
            }) { Text("Save request") }
        }, dismissButton = { TextButton(onClick = { add = false }) { Text("Cancel") } })
    }
}

@Composable
private fun ImportCenterScreen(database: AbdDatabase, theme: AppTheme, openWeekly: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var fingerprint by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<List<Triple<String, Double, Double>>>(emptyList()) }
    var invoices by remember { mutableStateOf<List<Pair<InvoicePreview, String>>>(emptyList()) }
    var rejected by remember { mutableStateOf<List<String>>(emptyList()) }
    var progress by remember { mutableStateOf("") }
    var savedCount by remember { mutableStateOf(database.verifiedInvoiceCount()) }
    var confirmInvoices by remember { mutableStateOf(false) }
    val eligible = invoices.filter { it.second == "POS and current due match" && it.first.date.toString() == database.activeWeek() }.map { it.first }


    val collectionPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            preview = emptyList()
            fingerprint = ""
            message = ""
            busy = true
            scope.launch {
                try {
                    val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                require(out.size() + n <= 16 * 1024 * 1024) { "File too large" }
                                out.write(buffer, 0, n)
                            }
                            out.toByteArray()
                        } ?: error("Cannot open file")
                        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
                        val shops = database.allShops()
                        val rows = WeeklyExcel.readCollections(bytes.inputStream()).map { row ->
                            val shop = if (row.pos.isNotBlank()) shops.singleOrNull { it.posId == row.pos } else shops.singleOrNull { it.shopName.trim().equals(row.name.trim(), true) }
                            require(shop != null) { "Unknown or ambiguous shop: ${row.name}" }
                            require(shop.shopName.trim().equals(row.name.trim(), true)) { "POS/name mismatch: ${row.name}" }
                            Triple(shop.posId, row.amount, row.expense)
                        }
                        require(rows.map { it.first }.distinct().size == rows.size) { "Duplicate POS in file" }
                        hash to rows
                    }
                    fingerprint = result.first
                    preview = result.second
                    message = ""
                } catch (e: Exception) { message = e.message ?: "Import failed" }
                finally { busy = false }
            }
        }
    }
    val pdfPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            invoices = emptyList()
            rejected = emptyList()
            message = ""
            if (uris.size > 150) {
                message = "Select up to 150 invoices per batch."
            } else {
                busy = true
                scope.launch {
                    try {
                        val shops = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { database.allShops() }
                        val seen = mutableSetOf<String>()
                        val seenPos = mutableSetOf<String>()
                        val accepted = mutableListOf<Pair<InvoicePreview, String>>()
                        val errors = mutableListOf<String>()
                        for ((index, uri) in uris.withIndex()) {
                            progress = "Reading invoice ${index + 1} of ${uris.size}"
                            try {
                                val invoice = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { InvoiceOcr.read(context, uri) }
                                require(invoice.invoice !in seen && "${invoice.date}:${invoice.pos}" !in seenPos) { "Duplicate invoice or POS in batch: ${invoice.pos}" }
                                seen.add(invoice.invoice)
                                seenPos.add("${invoice.date}:${invoice.pos}")
                                val shop = shops.singleOrNull { it.posId == invoice.pos }
                                val status = when {
                                    shop == null -> "Unknown POS - review"
                                    !shop.shopName.trim().equals(invoice.shop.trim(), true) -> "Shop name differs - review"
                                    kotlin.math.abs(shop.totalDue - invoice.due.toDouble()) > 0.005 -> "Due differs from current shop: " + money(shop.totalDue)
                                    else -> "POS and current due match"
                                }
                                accepted.add(invoice to status)
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                errors.add("File ${index + 1}: " + (e.message ?: "Cannot read invoice"))
                            }
                        }
                        invoices = accepted.toList()
                        rejected = errors.toList()
                        message = "${accepted.size} of ${uris.size} statements reconciled. Preview only; no records changed."
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = e.message ?: "Invoice batch failed"
                    } finally {
                        busy = false
                        progress = ""
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.height(12.dp))
        OneHeading("Import Center", fontSize = 24.sp)
        Text("Review documents before updating records", fontSize = 12.sp)
        Text("Saved invoices this week: $savedCount", fontSize = 12.sp)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = openWeekly, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Weekly balance Excel") }
                Text("Opens the weekly import in Shops.", fontSize = 11.sp)
                OutlinedButton(onClick = { collectionPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Collection Excel") }
                OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Single / bulk PDF invoices") }
                Text("Offline OCR • reconcile and compare before any update", fontSize = 11.sp)
                OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Special target bonus Excel") }
                Text("Awaiting company spreadsheet format", fontSize = 11.sp)
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotBlank()) Text(message, color = theme.accent)
        if (progress.isNotBlank()) Text(progress, fontSize = 12.sp)
        if (invoices.isNotEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OneHeading("INVOICE REVIEW")
                    Text("Statements: ${invoices.size}")
                    Text("Total sales: " + money(invoices.sumOf { it.first.sales.toDouble() }))
                    Text("Statement commission: " + money(invoices.sumOf { it.first.commission.toDouble() }))
                    Text("Total due (signed): " + money(invoices.sumOf { it.first.due.toDouble() }))
                    Text("Statement commission is already deducted from due. Saving invoices does not record cash or change balances.", fontSize = 12.sp)
                    Text("Eligible to save: ${eligible.size} of ${invoices.size}", fontSize = 12.sp)
                    Button(onClick = { confirmInvoices = true }, enabled = !busy && eligible.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Save matching invoices") }
                    if (invoices.map { it.first.date }.distinct().size > 1) Text("Mixed invoice weeks - review separately.", color = MaterialTheme.colorScheme.error)
                }
            }
            invoices.forEach { (invoice, status) ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = theme.panel)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("POS ${invoice.pos}  •  #${invoice.invoice}", fontWeight = FontWeight.Bold)
                        Text(invoice.shop)
                        Text(invoice.customer, fontSize = 12.sp)
                        Text("${invoice.from} to ${invoice.to}  |  ${invoice.date}", fontSize = 11.sp)
                        Text("Sales: " + money(invoice.sales.toDouble()) + "  |  Commission: " + money(invoice.commission.toDouble()), fontSize = 12.sp)
                        Text("Redeemed: " + money(invoice.redeem.toDouble()), fontSize = 12.sp)
                        Text((if (invoice.due.signum() < 0) "Credit: " else "Due: ") + money(invoice.due.toDouble()), fontWeight = FontWeight.Bold)
                        Text(status, color = if (status.startsWith("POS and")) theme.accent else MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        }
        rejected.forEach { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        if (invoices.isNotEmpty() || rejected.isNotEmpty()) {
            OutlinedButton(onClick = { invoices = emptyList(); rejected = emptyList(); message = "" }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Clear preview") }
        }

    }
    if (confirmInvoices) AlertDialog(
        onDismissRequest = { confirmInvoices = false },
        title = { OneHeading("Save verified invoices?") },
        text = { Text("Save ${eligible.size} matching statements for the active week. Unmatched or older invoices are excluded. Existing collection, expense and due amounts will not change.") },
        confirmButton = { TextButton(onClick = {
            confirmInvoices = false
            val rows = eligible.toList()
            busy = true
            scope.launch {
                try {
                    val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val counts = database.saveVerifiedInvoices(rows)
                        Triple(counts.first, counts.second, database.verifiedInvoiceCount())
                    }
                    savedCount = result.third
                    message = "${result.first} saved, ${result.second} already saved. No cash or balances changed."
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { message = e.message ?: "Save failed" }
                finally { busy = false }
            }
        }) { Text("Confirm save") } },
        dismissButton = { TextButton(onClick = { confirmInvoices = false }) { Text("Cancel") } }
    )
    if (preview.isNotEmpty()) AlertDialog(onDismissRequest = { preview = emptyList() }, title = { OneHeading("Review collection import") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Entries: ${preview.size}")
            Text("Collection: " + money(preview.sumOf { it.second }))
            Text("Expenses: " + money(preview.sumOf { it.third }))
            Text("Import as new transactions today. Expenses use the Other category.", fontSize = 12.sp)
            preview.take(15).forEach { row -> Text("POS ${row.first}: " + money(row.second), fontSize = 12.sp) }
        }
    }, confirmButton = {
        TextButton(onClick = {
            try {
                database.importCollectionEntries(preview, fingerprint)
                message = "Collection import saved."
                preview = emptyList()
            } catch (e: Exception) { message = e.message ?: "Import failed"; preview = emptyList() }
        }) { Text("Confirm import") }
    }, dismissButton = { TextButton(onClick = { preview = emptyList() }) { Text("Cancel") } })
}
