package com.toolcute.swemory.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolcute.swemory.R
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.theme.LocalSwemory

@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(palette.bg, palette.bgAlt)),
        ),
    ) {
        content()
    }
}

@Composable
fun SwemoryCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    border: Boolean = true,
    corner: Int = 24,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalSwemory.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(corner.dp))
            .background(color)
            .then(
                if (border) Modifier.border(1.dp, palette.border.copy(alpha = 0.55f), RoundedCornerShape(corner.dp))
                else Modifier,
            ),
        content = content,
    )
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalSwemory.current
    val base = modifier
        .clip(CircleShape)
        .background(palette.surface.copy(alpha = 0.86f))
        .border(1.dp, palette.border.copy(alpha = 0.6f), CircleShape)
    Row(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        },
    )
}

@Composable
fun AccentButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    val bg by animateColorAsState(
        if (enabled) palette.accent else palette.surfaceHigh,
        label = "button",
    )
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) palette.onAccent else palette.muted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
        }
        Text(
            text,
            color = if (enabled) palette.onAccent else palette.muted,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun IconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Int = 42,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(palette.surface.copy(alpha = 0.9f))
            .border(1.dp, palette.border.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = palette.text, modifier = Modifier.size((size * 0.45f).dp))
    }
}

private fun vibeDrawable(vibeId: Int): Int? = when (vibeId) {
    2 -> R.drawable.vibe_solnecny
    3 -> R.drawable.vibe_nochnoy
    4 -> R.drawable.vibe_nezny
    6 -> R.drawable.vibe_svezhy
    7 -> R.drawable.vibe_prany
    8 -> R.drawable.vibe_tihy
    9 -> R.drawable.vibe_solnecny
    else -> null
}

@Composable
fun VibeIcon(vibeId: Int, size: Dp, modifier: Modifier = Modifier) {
    val drawable = vibeDrawable(vibeId)
    if (drawable != null) {
        Image(
            painter = painterResource(drawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    } else {
        Icon(
            imageVector = SwemoryIcons.vibe(vibeId),
            contentDescription = null,
            tint = Color(Vibes.byId(vibeId).color),
            modifier = modifier.size(size),
        )
    }
}

@Composable
fun VibeDot(vibeId: Int, size: Int = 15) {
    VibeIcon(vibeId, size.dp)
}

@Composable
fun VibeChip(vibeId: Int, modifier: Modifier = Modifier, prefix: String? = null) {
    val palette = LocalSwemory.current
    val vibe = Vibes.byId(vibeId)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.9f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        VibeDot(vibeId, 15)
        Text(
            text = listOfNotNull(prefix, vibeName(vibe.id)).joinToString(" · "),
            color = palette.text,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    val palette = LocalSwemory.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = palette.text,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val palette = LocalSwemory.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
        Text(
            title,
            color = palette.text,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun KeyValueRow(label: String, value: String) {
    val palette = LocalSwemory.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            label,
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            color = palette.text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f),
        )
    }
}

@Composable
fun SwemorySwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    val track by animateColorAsState(if (checked) palette.accent else palette.surfaceHigh, label = "track")
    val dot by animateColorAsState(if (checked) palette.onAccent else palette.muted, label = "dot")
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(CircleShape)
            .background(track)
            .clickable { onCheckedChange(!checked) }
            .padding(4.dp),
    ) {
        val offset = if (checked) 18.dp else 0.dp
        Box(
            modifier = Modifier
                .padding(start = offset)
                .size(20.dp)
                .clip(CircleShape)
                .background(dot),
        )
    }
}

@Composable
fun BetaBadge(modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    Text(
        "Beta",
        modifier = modifier
            .clip(CircleShape)
            .background(palette.accent.copy(alpha = 0.18f))
            .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        color = palette.accent,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
    )
}
