package com.abdullah.abd

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

private val ice = Color(0xff90e8ff)
private val iris = Color(0xffac86ff)
private val voidInk = Color(0xff03040a)

// Fixed spatial distribution. Animate depth only while entering the screen.
@Composable
internal fun GalaxySky(modifier:Modifier, launch:Boolean=false) {
    val flight = remember { Animatable(0f) }
    LaunchedEffect(launch) {
        flight.animateTo(1f, tween(if(launch) 1900 else 920, easing=LinearOutSlowInEasing))
    }
    val stars = remember {
        val rng=kotlin.random.Random(104)
        List(if(launch) 300 else 105) {
            Triple(rng.nextFloat()*6.283185f, rng.nextFloat(), rng.nextFloat())
        }
    }
    Canvas(modifier.clipToBounds()) {
        val p=flight.value
        val w=size.width
        val h=size.height
        val mid=Offset(w*.5f,h*(if(launch) .44f else .5f))
        drawRect(voidInk)
        fun bloom(c:Offset,r:Float,col:Color) {
            drawCircle(Brush.radialGradient(listOf(col,col.copy(alpha=0f)),c,r),r,c)
        }
        bloom(Offset(w*.88f,h*.08f),w*.63f,Color(0xff292080))
        bloom(Offset(w*.02f,h*.86f),w*.51f,Color(0xff073879))
        stars.forEach { (a,z,lum) ->
            val depth=(z+p*.62f)%1f
            val ray=Offset(cos(a)*w,sin(a)*h)
            val pos=mid+ray*(.024f+depth*depth*.75f)
            val tail=if(launch) .085f*(1-p)*depth else 0f
            drawLine(Color.White.copy(alpha=(.15f+.8f*lum)*sin(3.14159f*depth)), pos,
                pos+ray*tail, (.46f+lum*1.12f)*density, StrokeCap.Round)
        }
        // Two differently lit planetary limbs, with the sunrise on the near one.
        fun limb(c:Offset,r:Float,light:Color,shade:Color) {
            drawCircle(Brush.radialGradient(
                0f to voidInk, .685f to voidInk, .756f to shade,
                .78f to light, .786f to light.copy(.60f), .812f to shade.copy(.56f),
                .88f to shade.copy(.2f), 1f to Color.Transparent,center=c,radius=r),r,c)
        }
        if(launch) {
            limb(Offset(w*1.33f,h*(.10f-.13f*p)),w*1.19f,iris,Color(0xff4327b2))
            val horizon=h*(.91f-.18f*p)
            val r=w*1.6f
            limb(Offset(w*.4f,horizon+r*.78f),r,ice,Color(0xff1050de))
            bloom(Offset(w*.4f,horizon),w*.29f,Color(0x991979ff))
            bloom(Offset(w*.4f,horizon),w*.082f,Color.White.copy(.9f*p))
            rotate(-23f,mid) {
                val orbit=androidx.compose.ui.geometry.Size(w*.84f,w*.34f)
                val origin=mid-Offset(orbit.width/2,orbit.height/2)
                drawArc(Brush.horizontalGradient(listOf(ice,Color.Transparent,iris)),0f,360f*p,false,
                    origin,orbit,style=Stroke(1.dp.toPx()))
                val a=p*6.28f
                val planet=mid+Offset(cos(a)*orbit.width/2,sin(a)*orbit.height/2)
                bloom(planet,22.dp.toPx(),iris)
                drawCircle(Color.White,3.dp.toPx(),planet)
            }
        } else {
            limb(Offset(w*1.42f,h*(-.42f+.22f*p)),w*1.03f,iris,Color(0xff4c22b8))
            limb(Offset(-w*.33f,h*(1.84f-.28f*p)),w*.91f,ice,Color(0xff1260e6))
            drawRect(Brush.horizontalGradient(listOf(Color(0x95020819),Color(0x44000414),Color.Transparent)))
        }
    }
}

@Composable
internal fun GalaxyLaunch(next:()->Unit) {
    val motion=remember { Animatable(0f) }
    LaunchedEffect(Unit) { motion.animateTo(1f,tween(1150,easing=LinearOutSlowInEasing)) }
    Box(Modifier.fillMaxSize().background(voidInk).clickable(onClickLabel="Continue",onClick=next)) {
        GalaxySky(Modifier.matchParentSize(),true)
        Column(Modifier.align(Alignment.Center).offset(y=(-28).dp).graphicsLayer {
            alpha=motion.value
            scaleX=.65f+.35f*motion.value
            scaleY=scaleX
        },horizontalAlignment=Alignment.CenterHorizontally) {
            Ribbon(Modifier.width(88.dp).graphicsLayer { rotationY=80f*(1f-motion.value) })
            Text("ABD ONE",color=Color.White,fontSize=35.sp,fontWeight=FontWeight.Black,letterSpacing=(-1).sp)
        }
        Text("Tap to continue",Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(26.dp),
            color=Color(0xffccd6fa),fontSize=13.sp)
    }
}
