package com.starin.qin.deux.nativeapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.starin.qin.deux.nativeapp.ui.theme.Canvas
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.Line
import com.starin.qin.deux.nativeapp.ui.theme.Mist
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Violet

val DeuxFieldColors
    @Composable get() = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Violet,
        unfocusedBorderColor = Ink,
        focusedLabelColor = Violet,
        cursorColor = Violet,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
    )

@Composable
fun PaperBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().background(Canvas)) {
        val step = 24.dp.toPx()
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(Violet.copy(alpha = 0.065f), 1.15.dp.toPx(), Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun HardShadowCard(
    modifier: Modifier = Modifier,
    background: Color = Color.White,
    shadow: Color = Ink,
    shape: Shape = RoundedCornerShape(22.dp),
    shadowOffset: Dp = 4.dp,
    contentPadding: Dp = 18.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier.padding(end = shadowOffset, bottom = shadowOffset)) {
        Box(
            Modifier.matchParentSize()
                .padding(start = shadowOffset, top = shadowOffset)
                .clip(shape)
                .background(shadow),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = background,
            shape = shape,
            border = BorderStroke(2.dp, Ink),
        ) {
            Box(Modifier.padding(contentPadding)) { content() }
        }
    }
}

@Composable
fun DeuxPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Violet,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(2.dp, Ink),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 0.dp),
    ) { Text(text, fontWeight = FontWeight.ExtraBold) }
}

@Composable
fun PageHeading(eyebrow: String, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(eyebrow, style = MaterialTheme.typography.labelMedium, color = Violet)
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Ink)
        Text(subtitle, color = MutedInk, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun TicketChip(text: String, modifier: Modifier = Modifier, background: Color = Color.White) {
    Text(
        text,
        modifier.clip(RoundedCornerShape(10.dp)).background(background)
            .border(1.5.dp, Ink, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        color = Ink,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
fun AvatarStamp(name: String, active: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.size(30.dp).clip(CircleShape)
            .background(if (active) Violet else Color.White)
            .border(1.5.dp, Ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1), color = if (active) Color.White else MutedInk, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun EmptyInvitation(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().border(2.dp, Line, RoundedCornerShape(20.dp))
            .background(Mist.copy(alpha = 0.45f), RoundedCornerShape(20.dp)).padding(26.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = MutedInk, textAlign = TextAlign.Center)
    }
}

@Composable
fun SettingsHeader(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        DeuxPrimaryButton(action, onAction)
    }
}
