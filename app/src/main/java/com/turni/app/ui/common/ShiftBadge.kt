package com.turni.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.turni.app.data.ShiftType

/** Colori proposti per i turni. */
val ShiftPalette: List<Int> = listOf(
    0xFFF2B33D, 0xFFE8743B, 0xFFD64545, 0xFFC2417F,
    0xFF8E4FB8, 0xFF5B4FB8, 0xFF3D8BF2, 0xFF2AA7B8,
    0xFF2E9E6A, 0xFF7BC47F, 0xFF8D7B68, 0xFF6B7280,
).map { it.toInt() }

/** Testo nero o bianco, quello che si legge meglio sul colore. */
fun onColor(color: Color): Color = if (color.luminance() > 0.5f) Color.Black else Color.White

@Composable
fun ShiftBadge(type: ShiftType, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val bg = Color(type.color)
    Box(
        modifier = modifier
            .size(size)
            .background(bg, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = type.code,
            color = onColor(bg),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun ColorDot(color: Int, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Box(modifier.size(size).background(Color(color), CircleShape))
}
