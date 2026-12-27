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

internal val Pine = Color(0xff15251d)
internal val Lime = Color(0xffcaff97)
private val Paper = Color(0xfff8faf5)
private val Mint = Color(0xffe8f0e7)

@Composable
internal fun Ribbon(modifier: Modifier) {
    Canvas(modifier.aspectRatio(1.39f)) {
        val x = size.width / 150f
        val y = size.height / 108f
        val back = Path().apply {
            moveTo(x*75,y*22); lineTo(x*119,y*11); lineTo(x*147,y*73)
            cubicTo(x*154,y*89,x*144,y*101,x*129,y*101)
            lineTo(x*105,y*101); close()
        }
        drawPath(back,Brush.linearGradient(listOf(Pine,Color(0xff195d42),Color(0xff63ba6c),Lime),Offset(x*90,y*25),Offset(x*144,y*105)))
        val front = Path().apply {
            moveTo(0f,y*108); lineTo(x*68,y*10)
            quadraticBezierTo(x*75,0f,x*85,0f);lineTo(x*103,0f)
            quadraticBezierTo(x*119,0f,x*124,y*16);lineTo(x*133,y*40)
            cubicTo(x*121,y*20,x*102,y*25,x*89,y*46)
            lineTo(x*57,y*92);quadraticBezierTo(x*46,y*108,x*26,y*108);close()
        }
        drawPath(front, Brush.verticalGradient(listOf(Color(0xffdfffae),Color(0xffb2f679),Color(0xff389965))))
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
                drawOval(Color(0xffbccfbc),Offset(size.width*(1-.76f*v)/2,size.height*(1-v)/2),
                    Size(size.width*.76f*v,size.height*v),style=androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
            }
        }
        Box(Modifier.width(220.dp).height(126.dp).rotate(17f)
            .background(Brush.linearGradient(listOf(Color(0xffa2d9ab),Color(0xffe7f6df))),RoundedCornerShape(15.dp)))
        Box(Modifier.offset(y=shift.dp).rotate(if(success) -7f else -9f).widthIn(max=280.dp)
            .fillMaxWidth(.87f).aspectRatio(1.96f).shadow(10.dp,RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xff344d3f),Color(0xff101b17),Color(0xff1e382d))),RoundedCornerShape(16.dp))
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
    MaterialTheme(colorScheme=lightColorScheme(primary=Pine,background=Paper,onBackground=Pine), typography=appTypography(appFontFamily(21),0)) {
        Surface(color=Paper,contentColor=Pine,modifier=Modifier.fillMaxSize()) {
            AnimatedContent(page, transitionSpec={ (fadeIn(tween(310))+slideInHorizontally { it/8 }) togetherWith fadeOut(tween(160)) },label="welcome") { target ->
                BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                    val available = maxHeight
                    val narrow = maxWidth < 360.dp
                    if(target==0) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Brush.radialGradient(listOf(Color(0xffe5f3dc),Paper),radius=size.height*.49f))
                            for(c in listOf(Offset(-size.width*.3f,-size.height*.12f),Offset(size.width*1.32f,size.height*1.15f))) {
                                listOf(.74f,.78f).forEach { drawCircle(Color(0xffd4e7d4),size.width*it,c,style=androidx.compose.ui.graphics.drawscope.Stroke(if(it<.76f) 13.dp.toPx() else 3.dp.toPx())) }
                            }
                        }
                        LaunchedEffect(Unit) { kotlinx.coroutines.delay(4300); if(page==0) page=1 }
                    }
                    Column(Modifier.fillMaxSize().then(if(target==0) Modifier.clickable { page=1 } else Modifier)
                        .verticalScroll(rememberScrollState()).heightIn(min=available).padding(horizontal=24.dp,vertical=18.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        if(target in 1..4) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            IconButton(onClick={back()},modifier=Modifier.background(Mint,CircleShape)) { Icon(Icons.Outlined.ChevronLeft,"Back") }
                            if(target==1) TextButton(onClick={page=2},colors=ButtonDefaults.textButtonColors(containerColor=Mint)) { Text("Skip") }
                        }
                        when(target) {
                            0 -> {
                                val reveal=remember { Animatable(0f) }
                                LaunchedEffect(Unit) { reveal.animateTo(1f,tween(850)) }
                                Column(Modifier.heightIn(min=available*.86f).graphicsLayer { alpha=reveal.value; translationY=(1f-reveal.value)*42f },
                                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                    Ribbon(Modifier.width(150.dp))
                                    Text("ABD ONE",fontSize=if(narrow) 49.sp else 59.sp,lineHeight=70.sp,letterSpacing=(-3).sp,fontWeight=FontWeight.Black)
                                    Spacer(Modifier.height(48.dp))
                                    WelcomeText("Smarter routes.\nSeamless collections.","Secure access for your\nbusiness workspace.")
                                }
                                Text("Tap to continue",fontSize=11.sp,color=Color.DarkGray)
                            }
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
                                WelcomeText("Get secure access","Continue with your preferred method to access your business workspace.",false)
                                Spacer(Modifier.height(22.dp))
                                listOf("Google","Email","Mobile Number").forEachIndexed { i,label ->
                                    Surface(onClick={when(i){0->access("Google");1->page=3;else->page=4}},
                                        color=Color.White,shadowElevation=2.dp,shape=CircleShape,modifier=Modifier.fillMaxWidth().padding(vertical=5.dp)) {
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
                                Icon(Icons.Outlined.Check,null,Modifier.size(68.dp).background(Mint,RoundedCornerShape(20.dp)).padding(14.dp),tint=Color(0xff207755))
                                Spacer(Modifier.height(18.dp))
                                WelcomeText("You've got access","Your ABD ONE workspace\nis ready to go.")
                                Spacer(Modifier.height(32.dp));Pass(true)
                                Spacer(Modifier.height((available-635.dp).coerceAtLeast(26.dp)))
                                Next("Continue",done)
                                Text(method+" · Simulated access",Modifier.padding(top=12.dp),fontSize=11.sp)
                            }
                        }
                        if(target<=1) Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                            repeat(3) { i -> Box(Modifier.padding(vertical=10.dp).size(8.dp).background(if(i==target) Color(0xff207659) else Color(0xffcdd4d0),CircleShape).clickable { page=i }) }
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
    Text(sub,Modifier.fillMaxWidth(),fontSize=14.sp,lineHeight=22.sp,color=Color(0xff606866),textAlign=align)
}
