package com.toolcute.swemory.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun WatermarkBadge(modifier: Modifier = Modifier) {
    Text(
        "Swemory",
        modifier = modifier,
        color = Color(0xFFF6E7DA),
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        style = MaterialTheme.typography.titleLarge.copy(
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.8f),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f,
            ),
        ),
    )
}
