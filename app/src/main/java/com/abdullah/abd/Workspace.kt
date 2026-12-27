package com.abdullah.abd

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abdullah.abd.data.AbdDatabase
import com.abdullah.abd.data.ShopRecord
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

internal fun orderedStops(w:WeekView,ctx:Context):List<ShopRecord> {
    val saved=ctx.getSharedPreferences("route_order",0).getString(w.start,"[]")
    val order=runCatching { val arr=org.json.JSONArray(saved); (0 until arr.length()).associate { arr.getString(it) to it } }.getOrDefault(emptyMap())
    return w.pending.sortedWith(compareBy<ShopRecord> { order[it.posId]?:Int.MAX_VALUE }.thenBy { it.area }.thenBy { it.shopName })
}

@Composable
internal fun RoutePage(w:WeekView,collect:(ShopRecord)->Unit) {
    val ctx=LocalContext.current
    var order by remember(w) { mutableStateOf(orderedStops(w,ctx)) }
    var day by rememberSaveable { mutableStateOf(if(localDay.dayOfWeek.value==1) "Mon" else "All") }
    var area by rememberSaveable { mutableStateOf("All") }
    var menu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    fun matches(s:ShopRecord)=(day in listOf("Mon","All") || s.collectionDay.startsWith(day,true)) &&
        (area=="All" || s.area.ifBlank { "Unassigned" }==area)
    val stops=order.filter(::matches)
    val shops=w.shops.filter(::matches)
    val paid=shops.count { it.paid }
    fun move(index:Int,by:Int) {
        val next=order.toMutableList()
        java.util.Collections.swap(next,next.indexOf(stops[index]),next.indexOf(stops[index+by]))
        order=next
        ctx.getSharedPreferences("route_order",0).edit().putString(w.start,org.json.JSONArray(next.map { it.posId }).toString()).apply()
    }
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { OneHeading("Smart Route",fontSize=29.sp); SmallText("Plan field visits · "+w.caption) }
        item { Panel {
            PairLine("Weekly schedule","Choose a day",true)
            listOf("All","Mon","Tue","Wed","Thu","Fri","Sat","Sun").chunked(4).forEach { group ->
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    group.forEach { label ->
                        Box(Modifier.weight(1f).height(43.dp).clip(RoundedCornerShape(10.dp))
                            .background(if(label==day) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {day=label},contentAlignment=Alignment.Center) {
                            Text(label,fontSize=13.sp,color=if(label==day) MaterialTheme.colorScheme.onPrimary else LocalContentColor.current)
                        }
                    }
                }
            }
            Box {
                OutlinedButton(onClick={menu=true},modifier=Modifier.fillMaxWidth()) { Text("Area · "+area); Icon(Icons.Outlined.ExpandMore,null) }
                DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                    (listOf("All")+w.shops.map { it.area.ifBlank { "Unassigned" } }).distinct().forEach { name->
                        DropdownMenuItem(text={Text(name)},onClick={area=name;menu=false})
                    }
                }
            }
            SmallText("Monday shows all pending stops. Assign days in Shops.",size=11)
        } }
        item { Panel { OneHeading("Weekly progress",fontSize=16.sp);PairLine("Collected · "+paid,"Pending · "+stops.size);ProgressTrack(paid,shops.size) } }
        item {
            HeadingRow("Planned stops · "+stops.size,if(stops.isEmpty()) "" else "Open Maps") {
                val s=stops.first()
                val q=Uri.encode(listOf(s.shopName,s.area,"Dubai").filter { it.isNotBlank() }.joinToString(", "))
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+q))) }
                catch(e:android.content.ActivityNotFoundException) { error="No map app available." }
            }
            if(error.isNotBlank()) SmallText(error)
            if(stops.isEmpty()) SmallText("No pending stops for this filter.")
        }
        itemsIndexed(stops,key={_,s->s.posId}) { i,s->
            Panel(click={collect(s)}) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text((i+1).toString()+". "+s.shopName,fontWeight=FontWeight.Bold)
                        SmallText(s.posId+" · "+s.area.ifBlank { "Unassigned" })
                        SmallText("AED "+fmt(s.balance),bold=true)
                    }
                    IconButton(enabled=i>0,onClick={move(i,-1)}) { Icon(Icons.Outlined.ArrowUpward,"Move earlier") }
                    IconButton(enabled=i<stops.lastIndex,onClick={move(i,1)}) { Icon(Icons.Outlined.ArrowDownward,"Move later") }
                }
            }
        }
    }
}

@Composable
internal fun Directory(w:WeekView,theme:AppTheme,initial:String,manage:()->Unit,refresh:()->Unit,collect:(ShopRecord)->Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable(initial) { mutableStateOf(initial) }
    var add by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val found=w.shops.filter { s->
        listOf(s.shopName,s.posId,s.area,s.bindWith).any { it.contains(query.trim(),true) } &&
            when(filter) { "Collected"->s.paid; "Partial"->s.partial; "Pending"->s.balance>.005;else->true }
    }
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(11.dp)) {
        item { Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { OneHeading("Shops & POS",fontSize=27.sp);SmallText("Manage your agent network") }
            Button(onClick={add=true},shape=RoundedCornerShape(13.dp)) { Text("+ Add shop") }
        } }
        item { Surface(color=Pine,contentColor=Color.White,shape=RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row { listOf("Total POS" to w.shops.size,"Pending" to w.pending.size).forEach { (label,n) ->
                    Column(Modifier.weight(1f)) { SmallText(label);Text(n.toString(),fontSize=22.sp,fontWeight=FontWeight.Bold) }
                } }
                HorizontalDivider(color=Color.White.copy(.23f))
                SmallText("Remaining due · AED")
                Text(fmt(w.daily.pendingBalance),fontWeight=FontWeight.Bold,fontSize=23.sp)
            }
        } }
        item { OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text("Search name, POS ID, area or Bind With",fontSize=13.sp)},singleLine=true,shape=RoundedCornerShape(14.dp)) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("All","Pending","Partial","Collected").forEach { name -> FilterChip(filter==name,{filter=name},{Text(name,fontSize=12.sp)},shape=CircleShape) }
            }
            HeadingRow("Shop directory · "+found.size,"Area / day"){manage()}
            if(found.isEmpty()) SmallText("No matching shops. Use Workspace to import weekly Excel.")
            if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
        }
        items(found,key={it.posId}) { s->
            Panel(click={collect(s)}) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Storefront,null,Modifier.size(38.dp).background(MaterialTheme.colorScheme.surfaceVariant,RoundedCornerShape(11.dp)).padding(8.dp),tint=theme.accent)
                    Column(Modifier.weight(1f).padding(horizontal=9.dp)) {
                        Text(s.shopName,fontSize=14.sp,fontWeight=FontWeight.Bold)
                        SmallText(s.posId+" · "+s.area.ifBlank { "Unassigned" },size=11)
                    }
                    SmallText(s.stateLabel,size=11,bold=true)
                }
                SmallText("Bind with: "+s.bindWith+"   "+s.collectionDay,size=11)
                HorizontalDivider()
                Row {
                    listOf("Total due" to s.totalDue,"Collected" to s.collection,"Remaining" to s.balance).forEach { (label,v)->
                        Column(Modifier.weight(1f)) { SmallText(label,size=11);Text(fmt(v),fontSize=12.sp,fontWeight=FontWeight.Bold) }
                    }
                }
                ProgressTrack(if(s.totalDue>0) (100*s.collection/s.totalDue).toInt() else 0,100)
            }
        }
    }
    if(add) AddShopDialog(theme,{add=false}) { pos,name,bind,due ->
        add=false
        try {
            require(w.db.getShop(pos)==null) { "POS ID already exists" }
            w.db.upsertImportedShop(ShopRecord(pos,name,bind,due));refresh()
        } catch(e:Exception) { error=e.message?:"Unable to save" }
    }
}

@Composable
private fun NumField(label:String,v:String,change:(String)->Unit) {
    OutlinedTextField(v,change,Modifier.fillMaxWidth(),label={Text(label)},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,shape=RoundedCornerShape(13.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntrySheet(action:String,w:WeekView,initial:ShopRecord?,close:()->Unit,saved:()->Unit,go:(String)->Unit) {
    val sales=action=="Sales"
    var shop by remember { mutableStateOf(initial) }
    var amount by remember { mutableStateOf("") }
    var secondary by remember { mutableStateOf(if(sales) "" else "0") }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var choosing by remember { mutableStateOf(shop==null) }
    ModalBottomSheet(onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                OneHeading(when(action) { "Sales"->"Record sales";"Collect"->"Record collection";else->action },Modifier.weight(1f),fontSize=18.sp)
                IconButton(onClick=close) { Icon(Icons.Outlined.Close,"Close") }
            }
            when(action) {
                "Notifications" -> {
                    Text(w.pending.size.toString()+" shops pending this week.")
                    PairLine("Outstanding shortage","AED "+fmt(w.outstanding))
                    OutlinedButton(onClick={go("Route")},modifier=Modifier.fillMaxWidth()) { Text("View pending route") }
                    TextButton(onClick={go("Cash Submit")}) { Text("Cash submission & history") }
                }
                "QR Hub" -> QrPanel()
                "About ABD ONE" -> Text("ABD ONE · 1.2\nLocal collection workspace · Dubai\nThe welcome access screens are simulations. They do not lock your records or connect to an account.")
                else -> {
                    val s=shop
                    OutlinedButton(onClick={choosing=!choosing},modifier=Modifier.fillMaxWidth()) { Text(s?.let {it.shopName+" · "+it.posId} ?: "Select shop") }
                    if(choosing) {
                        OutlinedTextField(search,{search=it},Modifier.fillMaxWidth(),label={Text("Shop name or POS ID")},singleLine=true)
                        val options=w.shops.filter { (sales || kotlin.math.abs(it.balance)>.005) && (it.shopName.contains(search,true)||it.posId.contains(search,true)) }
                        if(options.isEmpty()) TextButton(onClick={go("Shops")}) { Text("No matching shops · Open Shops") }
                        LazyColumn(Modifier.heightIn(max=185.dp)) {
                            items(options,key={it.posId}) { item ->
                                TextButton(onClick={shop=item;choosing=false;amount="";err="";secondary=if(sales) "" else "0";note=""},modifier=Modifier.fillMaxWidth()) {
                                    Text(item.shopName+" · "+item.posId,Modifier.weight(1f))
                                    if(!sales) Text(fmt(item.balance))
                                }
                            }
                        }
                    }
                    if(s!=null && !choosing) {
                        if(!sales) PairLine(s.stateLabel,"AED "+fmt(s.balance))
                        if(!sales && kotlin.math.abs(s.balance)<=.005) Text("Balance settled.")
                        else {
                            NumField(if(sales) "Sales amount (AED)" else if(s.balance<0) "Credit payout (AED)" else "Collected amount (AED)",amount){amount=it}
                            NumField(if(sales) "Ticket quantity" else "Commission paid (AED)",secondary){secondary=it}
                            if(!sales) {
                                PairLine("Payment method","Cash")
                                OutlinedTextField(note,{note=it},Modifier.fillMaxWidth(),label={Text("Note (optional)")})
                            } else SmallText("Sales are separate from cash collections.")
                            if(err.isNotBlank()) Text(err,color=MaterialTheme.colorScheme.error)
                            Button(onClick={
                                try {
                                    val v=amount.toDoubleOrNull()?:error("Enter an amount")
                                    require(v.isFinite() && v>0) { "Enter a positive amount" }
                                    if(sales) w.db.addSale(s.posId,secondary.toIntOrNull()?:0,v,w.start)
                                    else w.db.recordCollection(s.posId,if(s.balance<0) -v else v,secondary.ifBlank { "0" }.toDoubleOrNull()?:error("Invalid commission"),note)
                                    saved()
                                } catch(e:Exception) { err=e.message?:"Unable to save" }
                            },modifier=Modifier.fillMaxWidth()) { Text(if(sales) "Save sales" else "Save collection") }
                        }
                    }
                    if(sales) {
                        HeadingRow("Sales history")
                        w.sales.forEach { PairLine(it[0]+" · "+it[1]+" tickets","AED "+fmt(it[2].toDouble())) }
                    } else { HeadingRow("Collection history","See all"){go("History")};HistoryRows(w,3) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QrPanel() {
    val context=LocalContext.current
    val prefs=remember { context.getSharedPreferences("abd_qr",0) }
    var kind by remember { mutableStateOf("Contact") }
    SmallText("Choose what to share. Keep financial records private.")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("Contact","POS Info","Contract","Games","PDFs").forEach { name-> FilterChip(kind==name,{kind=name},{Text(name)},shape=CircleShape) }
    }
    key(kind) {
        val labels=when(kind) { "Contact"->listOf("Contact name","Company","Phone / WhatsApp");"POS Info"->listOf("Shop name","POS ID");else->listOf("Public HTTPS link") }
        val values=remember { labels.map { mutableStateOf(prefs.getString(kind+it,"").orEmpty()) } }
        var qr by remember { mutableStateOf<ImageBitmap?>(null) }
        var error by remember { mutableStateOf("") }
        labels.forEachIndexed { i,label -> OutlinedTextField(values[i].value,{values[i].value=it;qr=null},Modifier.fillMaxWidth(),label={Text(label)},singleLine=true) }
        Button(onClick={
            try {
                val data=values.map { it.value.trim() }
                require(data.first().isNotBlank()) { "Enter "+labels.first() }
                val value=if(labels.size==1) {
                    val link=Uri.parse(data.first())
                    require(link.scheme=="https" && !link.host.isNullOrBlank()) { "Enter a public HTTPS link" }
                    data.first()
                } else labels.indices.joinToString("\n") { labels[it]+": "+data[it] }
                val code=com.google.zxing.qrcode.QRCodeWriter().encode(value,com.google.zxing.BarcodeFormat.QR_CODE,512,512,mapOf(com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"))
                val pixels=IntArray(512*512) { if(code[it%512,it/512]) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
                qr=android.graphics.Bitmap.createBitmap(pixels,512,512,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
                val edit=prefs.edit()
                labels.indices.forEach { edit.putString(kind+labels[it],data[it]) }
                edit.apply();error=""
            } catch(e:Exception) {error=e.message?:"Cannot create QR"}
        },modifier=Modifier.fillMaxWidth()) { Text("Save and generate QR") }
        if(error.isNotEmpty()) Text(error,color=MaterialTheme.colorScheme.error)
        qr?.let { Image(it,"QR code",Modifier.fillMaxWidth().height(260.dp)) }
    }
}

@Composable
internal fun MorePage(w:WeekView,go:(String)->Unit) {
    val rows=listOf("Collection history" to "History","Sales" to "Sales","Commission" to "Commission","Expenses" to "Expenses",
        "Cash submission & history" to "Cash Submit","Weekly closing" to "Closing","Weekly Excel import" to "Import Center",
        "Reports & exports" to "Reports","QR Hub" to "QR Hub","Settings & backup" to "Settings","About ABD ONE" to "About ABD ONE",
        "Replay onboarding" to "Replay","Area / day assignments" to "Directory","Work done" to "Work Done","Payments" to "Payments")
    val icons=listOf(Icons.Outlined.MoveToInbox,Icons.Outlined.ShoppingBag,Icons.Outlined.Percent,Icons.Outlined.ReceiptLong,
        Icons.Outlined.Payments,Icons.Outlined.Schedule,Icons.Outlined.FileUpload,Icons.Outlined.BarChart,Icons.Outlined.QrCode,
        Icons.Outlined.Settings,Icons.Outlined.Info,Icons.Outlined.Replay,Icons.Outlined.Place,Icons.Outlined.TaskAlt,Icons.Outlined.Wallet)
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        item { OneHeading("Workspace",fontSize=29.sp);SmallText("All modules · "+w.caption);Spacer(Modifier.height(10.dp)) }
        itemsIndexed(rows) { i,row ->
            Panel(click={go(row.second)}) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(icons[i],null,Modifier.size(20.dp))
                    Text(row.first,Modifier.weight(1f).padding(horizontal=10.dp),fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                    Icon(Icons.Outlined.ChevronRight,null,Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
internal fun Analytics(w:WeekView,go:(String)->Unit) {
    val context=LocalContext.current
    var message by remember { mutableStateOf("") }
    var archive by remember { mutableStateOf(false) }
    val excel=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri->
        if(uri!=null) message=runCatching { saveLedger(context,uri,w,true); "Excel saved" }.getOrElse { it.message?:"Export failed" }
    }
    val csv=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri->
        if(uri!=null) message=runCatching { saveLedger(context,uri,w,false); "CSV saved" }.getOrElse { it.message?:"Export failed" }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(11.dp)) {
        OneHeading("Reports & Analytics",fontSize=27.sp)
        SmallText(w.caption)
        Panel {
            Text("Net amount",fontWeight=FontWeight.Bold)
            Text("AED "+fmt(w.net),fontSize=27.sp,fontWeight=FontWeight.ExtraBold)
            PairLine("Cash submitted","AED "+fmt(w.submitted))
            PairLine(if(w.awaiting<0) "Extra submitted" else "Cash awaiting","AED "+fmt(kotlin.math.abs(w.awaiting)),true)
        }
        w.amounts.chunked(2).forEach { WeekCards(it,go) }
        Panel {
            OneHeading("Collection breakdown",fontSize=17.sp)
            val max=w.amounts.maxOf { kotlin.math.abs(it.second) }.coerceAtLeast(.01)
            w.amounts.forEach { (name,amount) ->
                PairLine(name,fmt(amount));ProgressTrack((kotlin.math.abs(amount)/max*1000).toInt(),1000)
            }
        }
        Panel {
            OneHeading("Sales overview",fontSize=17.sp)
            PairLine("Tickets",w.sales.sumOf { it[1].toLong() }.toString())
            PairLine("Sales amount","AED "+fmt(w.sales.sumOf { it[2].toDouble() }))
        }
        Panel {
            OneHeading("Daily activity",fontSize=17.sp)
            w.history.groupBy { it[0] }.forEach { (day,rows)-> PairLine(day,fmt(rows.sumOf {it[2].toDouble()})) }
            if(w.history.isEmpty()) SmallText("No collections recorded.")
        }
        Button(onClick={excel.launch("ABD-ONE-"+w.start+".xlsx")},modifier=Modifier.fillMaxWidth()) { Text("Export Excel (.xlsx)") }
        OutlinedButton(onClick={go("Exports")},modifier=Modifier.fillMaxWidth()) { Text("Export PDF report") }
        OutlinedButton(onClick={csv.launch("ABD-ONE-"+w.start+".csv")},modifier=Modifier.fillMaxWidth()) { Text("Export CSV") }
        if(message.isNotBlank()) Text(message)
        OutlinedButton(onClick={archive=!archive},modifier=Modifier.fillMaxWidth()) { Text("Archived weeks") }
        if(archive) Panel {
            val weeks=remember(w) { w.db.readableDatabase.rawQuery("SELECT week_start,SUM(collection) FROM weekly_shop_archive GROUP BY week_start ORDER BY week_start DESC",null).use { c->buildList {while(c.moveToNext()) add(c.getString(0) to c.getDouble(1))} } }
            if(weeks.isEmpty()) SmallText("No archived weeks")
            weeks.forEach { PairLine(it.first,"AED "+fmt(it.second)) }
        }
    }
}

private fun saveLedger(ctx:Context,uri:Uri,w:WeekView,excel:Boolean) {
    val rows=mutableListOf<List<Any>>(listOf("Week","POS NO","STORE NAME","BIND WITH","Area","Day","TOTAL DUE","COLLECTION","EXPENSE","Pending"))
    w.shops.forEach { s->rows.add(listOf(w.start,s.posId,s.shopName,s.bindWith,s.area,s.collectionDay,s.totalDue,s.collection,s.expense,s.balance)) }
    rows.add(emptyList())
    (w.amounts+listOf("Net amount" to w.net,"Cash submitted" to w.submitted,"Cash difference" to w.awaiting)).forEach { rows.add(listOf(it.first,it.second)) }
    rows.add(listOf("Sales POS","Tickets","Sales amount"))
    w.sales.forEach { rows.add(listOf(it[0],it[1].toLong(),it[2].toDouble())) }
    val out=ctx.contentResolver.openOutputStream(uri)?:error("Cannot open export")
    if(!excel) {
        out.bufferedWriter().use { writer->
            writer.write(0xfeff)
            rows.forEach { row->
                writer.write(row.joinToString(",") { v->
                    val s=v.toString()
                    val guard=if(v is String && s.trimStart().firstOrNull() in listOf('=','+','-','@')) "'" else ""
                    "\""+guard+s.replace("\"","\"\"")+"\""
                });writer.newLine()
            }
        }
        return
    }
    java.util.zip.ZipOutputStream(out).use { zip->
        val ns="http://schemas.openxmlformats.org/"
        val sheet=ns+"spreadsheetml/2006/main"
        val rel=ns+"officeDocument/2006/relationships"
        fun part(path:String,body:String) {
            zip.putNextEntry(java.util.zip.ZipEntry(path))
            zip.write(body.toByteArray(Charsets.UTF_8));zip.closeEntry()
        }
        part("[Content_Types].xml","""<Types xmlns="${ns}package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
        fun relationship(kind:String,target:String)="""<Relationships xmlns="${ns}package/2006/relationships"><Relationship Id="rId1" Type="$rel/$kind" Target="$target"/></Relationships>"""
        part("_rels/.rels",relationship("officeDocument","xl/workbook.xml"))
        part("xl/_rels/workbook.xml.rels",relationship("worksheet","worksheets/sheet1.xml"))
        part("xl/workbook.xml","""<workbook xmlns="$sheet" xmlns:r="$rel"><sheets><sheet name="ABD ONE" sheetId="1" r:id="rId1"/></sheets></workbook>""")
        part("xl/worksheets/sheet1.xml",buildString {
            append("""<worksheet xmlns="$sheet"><sheetData>""")
            rows.forEachIndexed { i,row->
                append("""<row r="${i+1}">""")
                row.forEachIndexed { j,v->
                    val ref=('A'+j).toString()+(i+1)
                    if(v is Number) append("""<c r="$ref"><v>$v</v></c>""")
                    else append("""<c r="$ref" t="inlineStr"><is><t>${android.text.TextUtils.htmlEncode(v.toString().filter { it >= ' ' })}</t></is></c>""")
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        })
    }
}
