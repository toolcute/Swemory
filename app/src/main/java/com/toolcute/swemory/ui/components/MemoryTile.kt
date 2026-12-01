package com.toolcute.swemory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.ui.theme.LocalSwemory
import java.io.File

@Composable
fun MemoryTile(
    memory: MemoryEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    selected: Boolean = false,
    dimmed: Boolean = false,
    showBadge: Boolean = true,
    showSelectRing: Boolean = false,
    corner: Int = 10,
) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner.dp))
            .background(palette.surfaceHigh)
            .clickable(enabled = !dimmed, onClick = onClick)
            .then(
                if (selected) Modifier.border(2.dp, palette.accent, RoundedCornerShape(corner.dp))
                else Modifier,
            ),
    ) {
        AsyncImage(
            model = File(memory.filePath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        if (dimmed) {
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.7f)))
        }
        if (memory.isSpecial && showBadge) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    com.toolcute.swemory.ui.icons.SwemoryIcons.Sparkle,
                    contentDescription = null,
                    tint = Color(0xFFF6D7B8),
                    modifier = Modifier.size(9.dp),
                )
                if (memory.specialMarks > 1) {
                    Text(
                        "x2",
                        color = Color(0xFFF6D7B8),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    com.toolcute.swemory.ui.icons.SwemoryIcons.Check,
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size(13.dp),
                )
            }
        } else if (showSelectRing && !dimmed) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
            )
        }
    }
}
