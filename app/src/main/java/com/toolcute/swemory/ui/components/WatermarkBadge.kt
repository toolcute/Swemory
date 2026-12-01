package com.toolcute.swemory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolcute.swemory.ui.icons.SwemoryIcons

private val cream = Color(0xFFF6E7DA)
private val cocoa = Color(0xFF2A160D)
private val peach = Color(0xFFF2B392)

@Composable
fun WatermarkBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .border(0.7.dp, cream.copy(alpha = 0.22f), RoundedCornerShape(11.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(CircleShape)
                .background(peach),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SwemoryIcons.Pantry,
                contentDescription = null,
                tint = cocoa,
                modifier = Modifier.size(12.dp),
            )
        }
        Column {
            Text(
                "by Swemory",
                color = cream,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "sweet memory · 320 px",
                color = cream.copy(alpha = 0.6f),
                fontSize = 6.5.sp,
                letterSpacing = 0.3.sp,
            )
        }
    }
}
