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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

internal val Pine = Color(0xff242157)
internal val Lime = Color(0xff89e2ff)
private val Paper = Color(0xff04050b)
private val Mint = Color(0xff181b2c)

@Composable
internal fun Ribbon(modifier: Modifier) {
    Canvas(modifier.aspectRatio(1.2f)) {
        val sx=size.width/120f
        val sy=size.height/100f
        run {
            val left=Path().apply {
                moveTo(10*sx,96*sy)
                quadraticBezierTo(-6*sx,85*sy,6*sx,65*sy)
                lineTo(43*sx,8*sy)
                quadraticBezierTo(55*sx,-7*sy,76*sx,8*sy)
                lineTo(61*sx,28*sy); close()
            }
            drawPath(left,Brush.verticalGradient(listOf(Color(0xff453de0),Lime)))
            val lower=Path().apply {
                moveTo(17*sx,99*sy);lineTo(36*sx,69*sy)
                quadraticBezierTo(42*sx,58*sy,60*sx,58*sy)
                lineTo(99*sx,58*sy);lineTo(107*sx,88*sy);lineTo(64*sx,88*sy)
                quadraticBezierTo(56*sx,99*sy,45*sx,99*sy);close()
            }
            drawPath(lower,Brush.horizontalGradient(listOf(Lime,Color(0xff829cff),Color(0xff4328a4))))
            val right=Path().apply {
                moveTo(42*sx,10*sy)
                quadraticBezierTo(60*sx,-10*sy,77*sx,9*sy)
                lineTo(116*sx,68*sy)
                quadraticBezierTo(124*sx,81*sy,107*sx,88*sy)
                lineTo(59*sx,18*sy);quadraticBezierTo(52*sx,7*sy,42*sx,10*sy);close()
            }
            drawPath(right,Brush.verticalGradient(listOf(Lime,Color(0xff9694ff),Color(0xffb989ff))))
        }
    }
}

@Composable
internal fun Wordmark(size: Int, white: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Ribbon(Modifier.width((size*1.23f).dp))
        Spacer(Modifier.width((size*.26f).dp))
        Text("ABD ONE", fontWeight = FontWeight.Black, fontSize = size.sp, lineHeight = (size*1.16f).sp,
            letterSpacing = (-size*.056f).sp, color = if (white) Color.White else LocalContentColor.current)
    }
}

@Composable
private fun Pass(success: Boolean) {
    val cycle = rememberInfiniteTransition(label="float")
    val shift by cycle.animateFloat(-5f,5f,infiniteRepeatable(tween(1850),RepeatMode.Reverse),label="ticket")
    Box(Modifier.fillMaxWidth().height(248.dp),contentAlignment=Alignment.Center) {
        if (!success) Canvas(Modifier.size(214.dp).rotate(31f)) {
            listOf(.96f,.88f).forEach { v ->
                drawOval(Color(0xff504b90),Offset(size.width*(1-.76f*v)/2,size.height*(1-v)/2),
                    Size(size.width*.76f*v,size.height*v),style=androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
            }
        }
        Box(Modifier.width(220.dp).height(126.dp).rotate(17f)
            .background(Brush.linearGradient(listOf(Color(0xff1d88fa),Color(0xff9062ed))),RoundedCornerShape(15.dp)))
        Box(Modifier.offset(y=shift.dp).rotate(if(success) -7f else -9f).widthIn(max=280.dp)
            .fillMaxWidth(.87f).aspectRatio(1.96f).shadow(10.dp,RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xff1846a4),Color(0xff090e24),Color(0xff462487))),RoundedCornerShape(16.dp))
            .drawWithContent {
                drawContent()
                listOf(0f,size.width).forEach { drawCircle(Paper,10.dp.toPx(),Offset(it,size.height/2)) }
            },contentAlignment=Alignment.Center) {
            if(success) Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Wordmark(25,true)
                HorizontalDivider(Modifier.width(146.dp).padding(vertical=11.dp),color=Color.White.copy(.25f))
                Text("ACCESS PASS",color=Color.White,letterSpacing=4.sp,fontSize=11.sp)
            } else Row(verticalAlignment=Alignment.CenterVertically) {
                Wordmark(21,true)
                VerticalDivider(Modifier.padding(horizontal=13.dp).height(42.dp),color=Color.White.copy(.3f))
                Icon(Icons.Outlined.CenterFocusWeak,null,tint=Color.White,modifier=Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun Next(label:String, click:()->Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min=54.dp).clip(CircleShape).background(Pine).clickable(onClick=click).padding(7.dp),
        contentAlignment=Alignment.Center) {
        Text(label,Modifier.padding(horizontal=42.dp),fontSize=15.sp,fontWeight=FontWeight.Bold,color=Color.White,textAlign=TextAlign.Center)
        Box(Modifier.align(Alignment.CenterEnd).size(40.dp).background(Lime,CircleShape),contentAlignment=Alignment.Center) {
            Icon(Icons.Outlined.ArrowForward,null,tint=Pine)
        }
    }
}

@Composable
internal fun Welcome(done:()->Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var method by rememberSaveable { mutableStateOf("") }
    fun back() { page = if(page>=3) 2 else (page-1).coerceAtLeast(0) }
    fun access(name:String) { method=name; page=5 }
    BackHandler(page>0) { back() }
    MaterialTheme(colorScheme=darkColorScheme(primary=Lime,background=Paper,onBackground=Color.White,surface=Mint,onSurface=Color.White), typography=appTypography(appFontFamily(21),0)) {
        Surface(color=Paper,contentColor=Color.White,modifier=Modifier.fillMaxSize()) {
            AnimatedContent(page, transitionSpec={ (fadeIn(tween(310))+slideInHorizontally { it/8 }) togetherWith fadeOut(tween(160)) },label="welcome") { target ->
                BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                    val available = maxHeight
                    val narrow = maxWidth < 360.dp
                    if(target==0) {
                        LaunchedEffect(Unit) { kotlinx.coroutines.delay(2250); if(page==0) page=1 }
                        GalaxyLaunch { page=1 }
                    } else Column(Modifier.fillMaxSize()
                        .verticalScroll(rememberScrollState()).heightIn(min=available).padding(horizontal=24.dp,vertical=18.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        if(target in 1..4) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            IconButton(onClick={back()},modifier=Modifier.background(Mint,CircleShape)) { Icon(Icons.Outlined.ChevronLeft,"Back") }
                            if(target==1) TextButton(onClick={page=2},colors=ButtonDefaults.textButtonColors(containerColor=Mint)) { Text("Skip") }
                        }
                        when(target) {
                            1 -> {
                                Spacer(Modifier.height(available*.055f))
                                Pass(false)
                                Spacer(Modifier.height(available*.065f))
                                WelcomeText("Your business workspace,\nin one place.","Manage collections, track sales, plan routes\nand stay in control.")
                                Spacer(Modifier.height((available-650.dp).coerceAtLeast(28.dp)))
                                Next("Get Started") { page=2 }
                            }
                            2 -> {
                                Spacer(Modifier.height(14.dp));Wordmark(if(narrow) 28 else 34);Spacer(Modifier.height(18.dp))
                                WelcomeText("Open your workspace","Continue with your preferred method to access your business workspace.",false)
                                Spacer(Modifier.height(22.dp))
                                listOf("Google","Email","Mobile Number").forEachIndexed { i,label ->
                                    Surface(onClick={when(i){0->access("Google");1->page=3;else->page=4}},
                                        color=Mint,contentColor=Color.White,shadowElevation=2.dp,shape=CircleShape,modifier=Modifier.fillMaxWidth().padding(vertical=5.dp)) {
                                        Row(Modifier.heightIn(min=54.dp).padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically) {
                                            if(i==0) Text("G",fontWeight=FontWeight.Black,color=Color(0xff246ad5),fontSize=20.sp)
                                            else Icon(if(i==1) Icons.Outlined.Email else Icons.Outlined.PhoneAndroid,null)
                                            Text("Continue with "+label,Modifier.weight(1f).padding(horizontal=10.dp),fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                                            Icon(Icons.Outlined.ChevronRight,null)
                                        }
                                    }
                                }
                                Row(Modifier.padding(vertical=24.dp),verticalAlignment=Alignment.CenterVertically) {
                                    HorizontalDivider(Modifier.weight(1f)); Text(" Or use your device ",fontSize=12.sp); HorizontalDivider(Modifier.weight(1f))
                                }
                                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                    listOf("Face Unlock" to Icons.Outlined.Face,"Fingerprint" to Icons.Outlined.Fingerprint).forEach { (name,icon) ->
                                        Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Mint).clickable { access(name) }.padding(vertical=18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                            Icon(icon,null,Modifier.size(30.dp));Text(name,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                                        }
                                    }
                                }
                                Text("Preview only · No account or biometric data used.",Modifier.padding(top=12.dp),fontSize=11.sp,textAlign=TextAlign.Center)
                                TextButton(onClick=done) { Text("Open local workspace") }
                            }
                            3,4 -> {
                                Spacer(Modifier.height(42.dp))
                                if(target==3) WelcomeText("Continue with email","This preview does not require your personal details.",false)
                                else WelcomeText("Continue with mobile number","This preview simulates mobile verification. No real number or SMS code is needed.",false)
                                Spacer(Modifier.height(36.dp))
                                Next(if(target==3) "Preview email access" else "Preview mobile access") { access(if(target==3) "Email" else "Mobile number") }
                            }
                            5 -> {
                                Spacer(Modifier.height(28.dp))
                                Icon(Icons.Outlined.Check,null,Modifier.size(68.dp).background(Mint,RoundedCornerShape(20.dp)).padding(14.dp),tint=Color(0xff89e2ff))
                                Spacer(Modifier.height(18.dp))
                                WelcomeText("You've got access","Your ABD ONE workspace\nis ready to go.")
                                Spacer(Modifier.height(32.dp));Pass(true)
                                Spacer(Modifier.height((available-635.dp).coerceAtLeast(26.dp)))
                                Next("Continue",done)
                                Text(method+" · Simulated access",Modifier.padding(top=12.dp),fontSize=11.sp)
                            }
                        }
                        if(target<=1) Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                            repeat(3) { i -> Box(Modifier.padding(vertical=10.dp).size(8.dp).background(if(i==target) Color(0xff89e2ff) else Color(0xff494659),CircleShape).clickable { page=i }) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeText(title:String,sub:String,center:Boolean=true) {
    val align=if(center) TextAlign.Center else TextAlign.Start
    OneHeading(title,Modifier.fillMaxWidth(),fontSize=28.sp,lineHeight=32.sp,textAlign=align)
    Spacer(Modifier.height(12.dp))
    Text(sub,Modifier.fillMaxWidth(),fontSize=14.sp,lineHeight=22.sp,color=Color(0xffc4c8d7),textAlign=align)
}
