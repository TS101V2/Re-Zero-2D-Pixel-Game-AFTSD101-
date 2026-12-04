package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SilkscreenFontFamily

val RetroNavyTop = Color(0xEB15285E)
val RetroNavyBot = Color(0xF208102B)
val RetroNavySlot = Color(0xE60C183D)
val RetroNavySelected = Color(0xF5213C87)
val RetroPixelRim = Color(0xFFDCE6FF)
val RetroPixelGold = Color(0xFFE9C46A)
val RetroPixelOuter = Color(0xFF050917)

/**
 * Classic 16-bit retro-RPG dark-blue semi-transparent panel with double crisp pixel border & corner rivets.
 */
@Composable
fun RetroPixelBox(
    modifier: Modifier = Modifier,
    borderColor: Color = RetroPixelRim,
    topColor: Color = RetroNavyTop,
    bottomColor: Color = RetroNavyBot,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(1.5.dp, RetroPixelOuter, RoundedCornerShape(2.dp))
            .padding(1.5.dp)
            .border(1.5.dp, borderColor, RoundedCornerShape(1.dp))
            .drawBehind {
                // Crisp 16-bit corner pixel rivets
                val dot = 3.dp.toPx()
                drawRect(RetroPixelGold, Offset(2f, 2f), Size(dot, dot))
                drawRect(RetroPixelGold, Offset(size.width - dot - 2f, 2f), Size(dot, dot))
                drawRect(RetroPixelGold, Offset(2f, size.height - dot - 2f), Size(dot, dot))
                drawRect(RetroPixelGold, Offset(size.width - dot - 2f, size.height - dot - 2f), Size(dot, dot))
            }
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun RetroPixelBar(
    progress: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Color(0xFF050917))
            .border(1.dp, RetroPixelRim.copy(alpha = 0.7f))
            .padding(1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height - 2.dp)
                .background(fillColor)
        )
    }
}

@Composable
fun RetroPixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(2.dp),
        border = BorderStroke(1.5.dp, if (accent) RetroPixelGold else RetroPixelRim),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (accent) Color(0xFF1F3C88) else Color(0xFF0E1D47),
            contentColor = if (accent) RetroPixelGold else Color.White,
            disabledContainerColor = Color(0xFF0B132B),
            disabledContentColor = Color(0xFF7B87A8)
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            fontFamily = SilkscreenFontFamily,
            fontWeight = FontWeight.Normal,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun RetroPixelMenuRow(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) RetroNavySelected else RetroNavySlot)
            .border(1.5.dp, if (selected) RetroPixelGold else RetroPixelRim.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.CenterStart,
        content = content
    )
}
