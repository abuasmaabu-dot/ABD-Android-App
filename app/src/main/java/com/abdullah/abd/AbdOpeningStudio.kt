package com.abdullah.abd

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val openingStyleNames = listOf("Obsidian Signature", "Crimson Orbit", "Midnight Grid", "Emerald Horizon", "Titanium Frame", "Amethyst Halo", "Copper Stripes", "Petrol Waves", "Slate Blueprint", "Black Gold")
private val openingAccents = listOf(Color(0xFFC4C9D5), Color(0xFFFF758A), Color(0xFF83AAFF), Color(0xFF68D6C5), Color(0xFFD4D9E2), Color(0xFFC0A0FF), Color(0xFFE4AD82), Color(0xFF64CCD4), Color(0xFF9FB5D1), Color(0xFFE6C67F))

@Composable
internal fun AbdOpeningArtwork(style: Int, background: Color, modifier: Modifier = Modifier, animate: Boolean = true) {
    val index = style.coerceIn(0,9)
    val accent = openingAccents[index]
    val context = LocalContext.current
    val alpha = remember(index, animate) { Animatable(if (animate) 0f else 1f) }
    val scale = remember(index, animate) { Animatable(if (animate) .90f else 1f) }
    LaunchedEffect(index, animate) { if (animate) alpha.animateTo(1f, tween(420)) }
    LaunchedEffect(index, animate) { if (animate) scale.animateTo(1f, tween(550)) }
    BoxWithConstraints(modifier.background(background), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val u = minOf(w,h)
            val ink = accent.copy(alpha = .19f)
            val stroke = (u * .004f).coerceAtLeast(1f)
            when (index) {
                0 -> { drawLine(ink, Offset(w*.08f,h*.16f),Offset(w*.92f,h*.16f),stroke); drawLine(ink,Offset(w*.08f,h*.84f),Offset(w*.92f,h*.84f),stroke) }
                1 -> for (n in 1..4) drawCircle(ink, u*(.24f+n*.11f), Offset(w*.5f,h*.42f), style=Stroke(stroke))
                2 -> { for (n in 1..8) drawLine(ink,Offset(w*n/9f,0f),Offset(w*n/9f,h),stroke); for(n in 1..14) drawLine(ink,Offset(0f,h*n/15f),Offset(w,h*n/15f),stroke) }
                3 -> for (n in 0..5) drawLine(ink,Offset(0f,h*(.60f+n*.055f)),Offset(w,h*(.35f+n*.055f)),stroke*2)
                4 -> { drawRect(ink,topLeft=Offset(w*.08f,h*.08f),size=androidx.compose.ui.geometry.Size(w*.84f,h*.84f),style=Stroke(stroke)); drawRect(ink,topLeft=Offset(w*.12f,h*.12f),size=androidx.compose.ui.geometry.Size(w*.76f,h*.76f),style=Stroke(stroke)) }
                5 -> for (n in 0..6) drawCircle(accent.copy(alpha=.045f),u*(.70f-n*.08f),Offset(w*.5f,h*.43f))
                6 -> for (n in -4..8) drawLine(ink,Offset(w*n/7f,0f),Offset(w*(n+5)/7f,h),stroke*2)
                7 -> for(n in 0..7) { val p=androidx.compose.ui.graphics.Path().apply { moveTo(0f,h*(.64f+n*.035f)); cubicTo(w*.33f,h*.35f,w*.67f,h*.95f,w,h*(.60f+n*.035f)) }; drawPath(p,ink,style=Stroke(stroke*2)) }
                8 -> for(n in 0..38) drawCircle(ink,u*.006f,Offset(w*((n*37)%97)/97f,h*((n*23)%89)/89f))
                9 -> { drawCircle(ink,u*.44f,Offset(w*.5f,h*.44f),style=Stroke(stroke*2)); drawLine(ink,Offset(w*.12f,h*.78f),Offset(w*.88f,h*.78f),stroke*2) }
            }
        }
        val logo = (maxWidth*.46f).coerceAtMost(176.dp)
        val titleSize = if(maxWidth < 180.dp) 12.sp else 24.sp
        Column(Modifier.fillMaxWidth().padding(12.dp).graphicsLayer { this.alpha = alpha.value; scaleX=scale.value; scaleY=scale.value }, horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.spacedBy(if(maxWidth<180.dp) 5.dp else 16.dp)) {
            if(index in listOf(2,4,8)) Text("ABD COLLECTS",color=Color.White,fontSize=titleSize,fontWeight=FontWeight.Bold,letterSpacing=1.sp,textAlign=TextAlign.Center)
            Image(painterResource(AbdIconStudio.logoResource(context)),contentDescription="ABD COLLECTS",modifier=Modifier.size(logo).clip(RoundedCornerShape(18.dp)),contentScale=ContentScale.Fit)
            if(index !in listOf(2,4,8)) Text("ABD COLLECTS",color=Color.White,fontSize=titleSize,fontWeight=FontWeight.Bold,letterSpacing=1.sp,textAlign=TextAlign.Center)
            Box(Modifier.width(if(titleSize == 12.sp) 24.dp else 48.dp).height(3.dp).background(accent,RoundedCornerShape(2.dp)))
        }
    }
}
