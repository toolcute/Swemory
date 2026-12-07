package com.toolcute.swemory.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.UpdateInfo

/**
 * A soft bottom card that appears after launch when a newer release exists.
 * Downloading and installing happen right here, without a browser.
 */
@Composable
fun UpdatePrompt(
    update: UpdateInfo,
    modifier: Modifier = Modifier,
    downloading: Boolean,
    progress: Int,
    error: String?,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
) {
    val palette = LocalSwemory.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        ) {
            SwemoryCard(corner = 28) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .width(4.dp)
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("Новая версия Swemory", "A new Swemory is here", "新しいSwemoryがあります"),
                                color = palette.text,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "v${update.version}",
                                color = palette.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(palette.surfaceHigh)
                                .clickable(onClick = onLater)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(tr("Позже", "Later", "あとで"), color = palette.muted, fontSize = 10.sp)
                        }
                    }
                    if (update.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            update.notes.take(220),
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                        )
                    }
                    Spacer(Modifier.height(11.dp))
                    if (downloading) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            color = palette.accent,
                            trackColor = palette.surfaceHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                        Spacer(Modifier.height(7.dp))
                        Text(
                            tr("Скачиваем и установим прямо здесь · $progress%", "Downloading and installing right here · $progress%", "ここでダウンロードしてインストール · $progress%"),
                            color = palette.muted,
                            fontSize = 9.sp,
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                tr("Откроется страница релиза на GitHub", "The GitHub release page will open", "GitHubのリリースページが開きます"),
                                color = palette.muted,
                                fontSize = 9.sp,
                                modifier = Modifier.weight(1f),
                            )
                            AccentButton(
                                text = tr("Скачать", "Download", "ダウンロード"),
                                modifier = Modifier.width(156.dp),
                                icon = SwemoryIcons.Refresh,
                                onClick = onUpdate,
                            )
                        }
                    }
                    if (error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(error, color = palette.accent, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
