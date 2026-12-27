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

internal val Leaf = Color(0xff20745c)
internal val localDay get() = LocalDate.now(ZoneId.of("Asia/Dubai"))
internal fun fmt(value: Double) = String.format(Locale.US,"%,.2f",value)
internal val ShopRecord.balance get() = totalDue - collection
internal val ShopRecord.paid get() = collection > 0.005 && balance <= 0.005
internal val ShopRecord.partial get() = collection > 0.005 && balance > 0.005
internal val ShopRecord.stateLabel get() = when {
    paid -> "Collected"
    partial -> "Partial"
    balance < -0.005 -> "Credit"
    balance > 0.005 -> "Pending"
    else -> "Settled"
}
internal class WeekView(val db:AbdDatabase,val today:LocalDate) {
    val start = db.activeWeek() ?: today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.FRIDAY)).toString()
    val end = LocalDate.parse(start).plusDays(6).toString()
    val caption = if(db.activeWeek()==null) "No active week" else start+" · "+if(db.isActiveWeekClosed()) "Closed" else "Open"
    val shops = db.allShops()
    val pending = shops.filter { it.balance > .005 }
    val paid = shops.count { it.paid }
    val daily = db.dailySummary(today.toString())
    val history = db.reportLedger("collection", start,end).asReversed()
    val cash = db.reportLedger("cash",start,end)
    val submitted = cash.sumOf { it[2].toDouble() }
    val collected = shops.sumOf { it.collection }
    val expenses = db.reportLedger("expense",start,end).sumOf { it[3].toDouble() }
    val commission = db.readableDatabase.rawQuery("SELECT COALESCE(SUM(amount),0) FROM commissions WHERE substr(recorded_at,1,10) BETWEEN ? AND ?",arrayOf(start,end)).use { it.moveToFirst();it.getDouble(0) }
    val net = collected-commission-expenses
    val awaiting = net-submitted
    val outstanding = db.outstandingShortages().sumOf { it.remaining }
    val sales = db.salesForWeek(start)
    val amounts get() = listOf("Collected" to collected,"Pending due" to daily.pendingBalance,"Commission" to commission,"Expenses" to expenses)
}

@Composable
internal fun BrandImage(resource:Int,modifier:Modifier) {
    if(resource==R.drawable.ribbon_mark) Box(modifier.background(Color(0xfff5f7f3),RoundedCornerShape(24)),contentAlignment=Alignment.Center) {
        Ribbon(Modifier.fillMaxWidth(.76f))
    } else Image(androidx.compose.ui.res.painterResource(resource),"ABD ONE",modifier.clip(RoundedCornerShape(24)).scale(if(resource==R.drawable.abd_one_logo) 1.49f else 1f))
}

@Composable
internal fun SmallText(text:String,modifier:Modifier=Modifier,size:Int=12,bold:Boolean=false,color:Color=LocalContentColor.current.copy(alpha=.75f)) {
    Text(text,modifier,fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=if(bold) FontWeight.SemiBold else FontWeight.Normal,color=color)
}

@Composable
internal fun Panel(modifier:Modifier=Modifier,click:(()->Unit)?=null,content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(16.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
        .border(1.dp,LocalContentColor.current.copy(.09f),shape)
        .then(if(click==null) Modifier else Modifier.clickable { click() }).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(7.dp),content=content)
}

@Composable
internal fun PairLine(name:String,value:String,bold:Boolean=false) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        SmallText(name,Modifier.weight(1f),if(bold) 14 else 12,bold)
        SmallText(value,size=if(bold) 15 else 13,bold=true,color=LocalContentColor.current)
    }
}

@Composable
internal fun HeadingRow(title:String,label:String="",click:()->Unit={}) {
    Row(Modifier.fillMaxWidth().heightIn(min=45.dp),verticalAlignment=Alignment.CenterVertically) {
        OneHeading(title,Modifier.weight(1f),fontSize=17.sp)
        if(label.isNotBlank()) TextButton(onClick=click,contentPadding=PaddingValues(3.dp)) {
            SmallText(label+" ›",size=12,bold=true,color=MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun WorkspaceHeader(dark:Boolean,switch:()->Unit,go:(String)->Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=16.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Column(Modifier.weight(1f)) {
            Wordmark(19)
            SmallText("THEME 06 · WORKSPACE",size=9)
        }
        listOf("Switch theme" to if(dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            "Workspace" to Icons.Outlined.MoreHoriz,"QR Hub" to Icons.Outlined.QrCode,
            "Notifications" to Icons.Outlined.Notifications).forEachIndexed { i,(name,icon) ->
            Box(Modifier.size(39.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { if(i==0) switch() else go(name) },contentAlignment=Alignment.Center) {
                Icon(icon,name,Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun OneNavigation(current:String,navigate:(String)->Unit) {
    val tabs=listOf("Home" to Icons.Outlined.Home,"Shops" to Icons.Outlined.Storefront,"Collect" to Icons.Outlined.MoveToInbox,
        "Route" to Icons.Outlined.Route,"Reports" to Icons.Outlined.BarChart)
    Row(Modifier.navigationBarsPadding().padding(horizontal=12.dp,vertical=8.dp).fillMaxWidth()
        .shadow(8.dp,RoundedCornerShape(34.dp)).background(if(MaterialTheme.colorScheme.background.luminance()<.5f) Color(0xff060f0b) else Pine)
        .padding(6.dp),verticalAlignment=Alignment.CenterVertically) {
        tabs.forEach { (label,icon) ->
            val selected=label==current || (label=="Shops" && current in listOf("Pending","Collected","Directory")) || (label=="Reports"&&current=="Exports")
            val tint=if(selected) Pine else Color(0xffe7eee7)
            Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(if(selected) Color(0xffe7f3e4) else Color.Transparent)
                .clickable { navigate(label) }.heightIn(min=63.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                if(label=="Collect") Box(Modifier.size(40.dp).background(Lime,CircleShape),contentAlignment=Alignment.Center) {
                    Icon(icon,null,Modifier.size(23.dp),tint=Pine)
                } else Icon(icon,null,Modifier.size(23.dp),tint=tint)
                SmallText(label,size=10,bold=selected||label=="Collect",color=tint)
            }
        }
    }
}

@Composable
private fun NetPass(w:WeekView) {
    var flip by rememberSaveable { mutableStateOf(false) }
    val angle by animateFloatAsState(if(flip) 180f else 0f,tween(490),label="Net card")
    val shape=RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxWidth().graphicsLayer { rotationY=if(angle>90) angle-180 else angle; cameraDistance=14*density }
        .shadow(9.dp,shape).background(Brush.radialGradient(listOf(Color(0xff2b573d),Color(0xff14261e),Color(0xff0d1612)),
        center=androidx.compose.ui.geometry.Offset(960f,0f),radius=1250f))
        .clickable(onClickLabel="Flip net amount card") { flip=!flip }.heightIn(min=220.dp).padding(20.dp)) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            if(angle<=90f) {
                Ribbon(Modifier.align(Alignment.TopEnd).width(103.dp).alpha(.16f))
                Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text("NET AMOUNT",fontWeight=FontWeight.Bold,fontSize=15.sp,letterSpacing=1.sp,color=Color(0xffd7e2dc))
                    Row(verticalAlignment=Alignment.Bottom) {
                        SmallText("AED  ",Modifier.padding(bottom=5.dp),13,true)
                        val amount=fmt(w.net)
                        Text(amount,fontSize=if(amount.length<10) 35.sp else 26.sp,lineHeight=41.sp,letterSpacing=(-1.4).sp,fontWeight=FontWeight.ExtraBold)
                    }
                    HorizontalDivider(color=Color.White.copy(.16f))
                    Row {
                        listOf(w.paid to "Collected",w.pending.size to "Pending").forEachIndexed { i,(n,title) ->
                            Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                                Text(n.toString(),color=if(i==0) Lime else Color(0xffffdbaa),fontWeight=FontWeight.Bold,fontSize=23.sp)
                                SmallText(title+"\nshops",Modifier.padding(start=8.dp),11)
                            }
                        }
                    }
                    if(w.outstanding>.005) SmallText("Outstanding shortage · AED "+fmt(w.outstanding),color=Color(0xffffcca6))
                }
            } else Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
                SmallText("COLLECTION BREAKDOWN · AED")
                listOf("Total collected" to w.collected,"Commission paid" to w.commission,"Expenses" to w.expenses,"Net amount" to w.net).forEachIndexed { i,(s,v) ->
                    PairLine(s,fmt(v),i==3)
                    if(i<3) HorizontalDivider(color=Color.White.copy(.12f))
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.Outlined.Sync,null,Modifier.size(14.dp));SmallText("  Tap card to flip",size=10)
    }
}

@Composable
internal fun WeekCards(rows:List<Pair<String,Double>>,go:(String)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        rows.forEach { (label,v) ->
            val dest=when(label) { "Collected"->"History"; "Pending due"->"Pending";"Expenses"->"Expenses";else->"Commission" }
            Panel(Modifier.weight(1f),{go(dest)}) {
                Icon(when(dest) {"Pending"->Icons.Outlined.Schedule;"Expenses"->Icons.Outlined.ReceiptLong;else->Icons.Outlined.Payments},
                    null,Modifier.size(26.dp).background(MaterialTheme.colorScheme.surfaceVariant,CircleShape).padding(5.dp),tint=MaterialTheme.colorScheme.primary)
                SmallText(label,size=11)
                SmallText(fmt(v),size=13,bold=true,color=LocalContentColor.current)
                SmallText("AED",size=10)
            }
        }
    }
}

@Composable
internal fun HistoryRows(w:WeekView,limit:Int=Int.MAX_VALUE) {
    if(w.history.isEmpty()) SmallText("No collections recorded this week.")
    w.history.take(limit).forEach { row ->
        val shop=w.shops.firstOrNull { it.posId==row[1] }
        Panel(Modifier.padding(bottom=7.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SmallText(shop?.shopName?:row[1],size=14,bold=true,color=LocalContentColor.current)
                    SmallText(row[1]+" · "+row[0],size=11)
                }
                SmallText("AED "+fmt(row[2].toDouble()),bold=true,color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
internal fun OneDashboard(w:WeekView,theme:AppTheme,compact:Boolean,go:(String)->Unit) {
    val gap=if(compact) 12.dp else 18.dp
    Spacer(Modifier.height(gap))
    OneHeading("Hi, Abdullah",fontSize=29.sp)
    Row(verticalAlignment=Alignment.CenterVertically) {
        SmallText(w.pending.size.toString()+" shops pending this week",Modifier.weight(1f))
        SmallText(w.caption,Modifier.background(MaterialTheme.colorScheme.surfaceVariant,CircleShape).padding(7.dp),10,true,theme.accent)
    }
    Spacer(Modifier.height(gap))
    NetPass(w)
    Spacer(Modifier.height(gap))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("Collected" to Icons.Outlined.Done,"Pending" to Icons.Outlined.Schedule).forEach { (label,icon) ->
            Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(theme.panel).clickable {go(label)}.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                Icon(icon,null,Modifier.size(16.dp),tint=theme.accent)
                SmallText(" "+label+" shops",Modifier.weight(1f),11,true,LocalContentColor.current)
                Text("›")
            }
        }
    }
    Spacer(Modifier.height(gap))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("Collection" to Icons.Outlined.MoveToInbox,"Expense" to Icons.Outlined.ReceiptLong,"Submit cash" to Icons.Outlined.Payments).forEachIndexed { i,(label,icon) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if(i==0) MaterialTheme.colorScheme.surfaceVariant else theme.panel)
                .clickable { go(listOf("Collect","Expenses","Cash Submit")[i]) }.padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Box(Modifier.size(36.dp).background(if(i==0) theme.accent else MaterialTheme.colorScheme.surfaceVariant,CircleShape),contentAlignment=Alignment.Center) {
                    Icon(icon,null,Modifier.size(19.dp),tint=if(i==0) MaterialTheme.colorScheme.onPrimary else theme.accent)
                }
                SmallText(label,Modifier.padding(top=5.dp),11,true,LocalContentColor.current)
            }
        }
    }
    Spacer(Modifier.height(gap))
    HeadingRow("Smart Collection Route","View route"){go("Route")}
    val next=orderedStops(w,LocalContext.current).firstOrNull()
    Panel(Modifier.drawBehind { drawRect(theme.accent,size=androidx.compose.ui.geometry.Size(4.dp.toPx(),size.height)) },{go("Route")}) {
        PairLine((next?.area?.ifBlank { "Deira" }?:"Deira")+" · Planned route",w.paid.toString()+"/"+w.shops.size,true)
        SmallText(next?.let { "Next: "+it.shopName }?:"No pending stops")
        ProgressTrack(w.paid,w.shops.size)
        PairLine(w.pending.size.toString()+" stops remaining","Continue route ›")
    }
    HeadingRow("Today's overview")
    Panel {
        listOf("Collection" to w.daily.collections,"Commission" to w.daily.commissions,"Expenses" to w.daily.expenses,"Net amount" to w.daily.netCollection,"Total pending" to w.daily.pendingBalance).forEach { (n,v)-> PairLine(n,"AED "+fmt(v),n=="Net amount") }
        HorizontalDivider()
        PairLine(if(w.awaiting<0) "Extra submitted · weekly" else "Cash awaiting submission · weekly","AED "+fmt(kotlin.math.abs(w.awaiting)))
        TextButton(onClick={go("Cash Submit")}) { Text("Submit ›") }
    }
    HeadingRow("Weekly overview","See all"){go("Reports")}
    WeekCards(w.amounts.filter { it.first!="Commission" },go)
    HeadingRow("Recent collections","See all"){go("History")}
    HistoryRows(w,3)
    Spacer(Modifier.height(16.dp))
}

@Composable
internal fun ProgressTrack(done:Int,total:Int) {
    val p=if(total>0) (done.toFloat()/total).coerceIn(0f,1f) else 0f
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
    }
}
