package com.starin.qin.deux.nativeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Canvas = Color(0xFFFFFDF5)
val Ink = Color(0xFF1E293B)
val MutedInk = Color(0xFF64748B)
val Violet = Color(0xFF7C3AED)
val Rose = Color(0xFFF472B6)
val Sun = Color(0xFFFBBF24)
val Mint = Color(0xFF34D399)
val Mist = Color(0xFFEDE9FE)
val Line = Color(0xFFCBD5E1)

private val DeuxColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    secondary = Rose,
    onSecondary = Ink,
    background = Canvas,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = MutedInk,
    outline = Line,
    error = Color(0xFFB3261E),
)

@Composable
fun DeuxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DeuxColors,
        typography = androidx.compose.material3.Typography(
            displaySmall = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                letterSpacing = (-0.8).sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp,
                lineHeight = 33.sp,
                letterSpacing = (-0.4).sp,
            ),
            titleLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                lineHeight = 25.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            ),
            labelMedium = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
            ),
        ),
        content = content,
    )
}
