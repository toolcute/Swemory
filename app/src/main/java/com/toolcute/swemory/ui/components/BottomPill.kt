package com.toolcute.swemory.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolcute.swemory.ui.theme.LocalSwemory

enum class SwemoryTab(val route: String, val label: String, val icon: ImageVector) {
    Pantry("pantry", "Pantry", Icons.Rounded.PhotoLibrary),
    Camera("camera", "Camera", Icons.Rounded.PhotoCamera),
    Map("map", "Map", Icons.Rounded.Public),
    Me("me", "Me", Icons.Rounded.Person),
}

@Composable
fun BottomPill(
    selected: SwemoryTab,
    onSelect: (SwemoryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.surface.copy(alpha = 0.96f),
                        palette.surface.copy(alpha = 0.88f),
                    ),
                ),
            )
            .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SwemoryTab.entries.forEach { tab ->
            TabItem(
                tab = tab,
                selected = tab == selected,
                onClick = { onSelect(tab) },
            )
        }
    }
}

@Composable
private fun TabItem(tab: SwemoryTab, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    val width by animateDpAsState(if (selected) 104.dp else 50.dp, label = "tabWidth")
    val bg by animateColorAsState(
        if (selected) palette.accent else androidx.compose.ui.graphics.Color.Transparent,
        label = "tabBg",
    )
    val tint by animateColorAsState(if (selected) palette.onAccent else palette.muted, label = "tabTint")
    Row(
        modifier = Modifier
            .size(width = width, height = 48.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
        }
        if (selected) {
            Text(
                tab.label,
                color = tint,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}
