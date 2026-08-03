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
val Ink = Color(0xFF172033)
val MutedInk = Color(0xFF68758B)
val Violet = Color(0xFF7C3AED)
val Rose = Color(0xFFEC62AF)
val Sun = Color(0xFFFFC12E)
val Mist = Color(0xFFF2EDFF)
val Line = Color(0xFFD9D4E5)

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
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                lineHeight = 44.sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
            ),
            titleLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            ),
            labelMedium = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp,
            ),
        ),
        content = content,
    )
}
