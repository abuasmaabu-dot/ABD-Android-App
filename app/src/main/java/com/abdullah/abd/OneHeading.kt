package com.abdullah.abd

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// Deliberately separate from the body font and the typography used for amounts.
internal val LocalHeadingFamily = staticCompositionLocalOf<FontFamily?> { null }

@Composable
internal fun OneHeading(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = LocalTextStyle.current.fontSize,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null
) {
    val family = LocalHeadingFamily.current
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontFamily = family ?: LocalTextStyle.current.fontFamily,
        fontWeight = if (family == null) (if(fontSize.isSp && fontSize.value>=23f) FontWeight.ExtraBold else FontWeight.Bold) else FontWeight.Normal,
        fontStyle = FontStyle.Normal,
        letterSpacing = if(family==null && fontSize.isSp && fontSize.value>=16) (-fontSize.value*.032f).sp else 0.sp,
        lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight else
            if (fontSize.isSp) (fontSize.value * 1.3f).sp else TextUnit.Unspecified,
        textAlign = textAlign
    )
}
