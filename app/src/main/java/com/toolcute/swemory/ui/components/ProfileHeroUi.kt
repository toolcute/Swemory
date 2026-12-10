package com.toolcute.swemory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolcute.swemory.data.social.SocialUser
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory

data class ProfileStatTile(
    val value: String,
    val label: String,
    val highlighted: Boolean = false,
)

@Composable
fun ProfileHeroHeader(
    user: SocialUser,
    isOwn: Boolean,
    header: @Composable () -> Unit,
    avatar: @Composable () -> Unit,
    onHeaderClick: (() -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    onEditName: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Box(modifier.fillMaxWidth().height(246.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(184.dp)
                .clip(RoundedCornerShape(34.dp))
                .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier),
        ) {
            header()
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.32f),
                        ),
                    ),
            )
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = 126.dp)
                .size(120.dp)
                .clip(CircleShape)
                .background(palette.surface)
                .border(3.dp, palette.accent.copy(alpha = 0.8f), CircleShape)
                .padding(6.dp)
                .then(if (onAvatarClick != null) Modifier.clickable(onClick = onAvatarClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            avatar()
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                user.name.ifBlank { "@${user.id}" },
                color = palette.text,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            if (onEditName != null) {
                Spacer(Modifier.size(6.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceHigh)
                        .clickable(onClick = onEditName),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Edit, contentDescription = tr("Изменить имя", "Edit name", "名前を変更"), tint = palette.muted, modifier = Modifier.size(12.dp))
                }
            }
            Spacer(Modifier.size(6.dp))
            RoleBadge(user, 19.dp)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (isOwn) "@${user.id} · ${tr("ID не меняется", "ID is permanent", "IDは変更できません")}"
            else "@${user.id}",
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun ProfileStatsTiles(
    tiles: List<ProfileStatTile>,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.take(3).forEach { tile ->
            val highlighted = tile.highlighted
            Column(
                Modifier
                    .weight(1f)
                    .height(96.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (highlighted) palette.accent else palette.surfaceHigh.copy(alpha = 0.42f),
                    )
                    .border(
                        1.dp,
                        if (highlighted) Color.Transparent else palette.border.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    tile.value,
                    color = if (highlighted) palette.onAccent else palette.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    tile.label,
                    color = if (highlighted) palette.onAccent.copy(alpha = 0.8f) else palette.muted,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
fun ProfileXpBlock(
    experience: Long,
    coinsText: String,
    levelProgress: Float,
    buttonText: String,
    onButton: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$experience XP", color = palette.accent, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            Text(coinsText, color = palette.accent, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(palette.surfaceHigh),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(levelProgress.coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
            )
        }
        Spacer(Modifier.height(14.dp))
        AccentButton(
            text = buttonText,
            modifier = Modifier.fillMaxWidth(),
            onClick = onButton,
        )
    }
}

@Composable
fun ProfileSectionLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    Text(
        text,
        color = palette.muted,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.2.sp,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}
