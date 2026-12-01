package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.HopeResult
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.ConfirmationRow
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.KeyValueRow
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.SwemorySheet
import com.toolcute.swemory.ui.components.SwemorySwitch
import com.toolcute.swemory.ui.components.VibeChip
import com.toolcute.swemory.ui.formatCoordinates
import com.toolcute.swemory.ui.formatDateTime
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.memoryPlace
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.ShareHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ViewerScreen(
    viewModel: MainViewModel,
    memoryId: Long,
    onBack: () -> Unit,
) {
    val palette = LocalSwemory.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hope by viewModel.hope.collectAsStateWithLifecycle()
    val memory = memories.firstOrNull { it.id == memoryId }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var showInfo by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        if (memory == null) {
            Text("Воспоминание не найдено", color = palette.muted, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .clip(RoundedCornerShape(22.dp)),
                ) {
                    AsyncImage(
                        model = File(memory.filePath),
                        contentDescription = "Воспоминание",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)),
                    )
                    if (settings.watermark) {
                        Text(
                            "by Swemory",
                            color = Color(0xFFF6E7DA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.75f),
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 5f,
                                ),
                            ),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                VibeChip(vibeId = memory.vibeId, prefix = "вайб")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Назад",
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            if (memory != null) {
                IconCircleButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Поделиться",
                    onClick = {
                        ShareHelper.shareMemory(
                            context = context,
                            original = File(memory.filePath),
                            watermark = settings.watermark,
                            vibeTitle = Vibes.byId(memory.vibeId).title,
                        )
                    },
                )
                Spacer(Modifier.size(8.dp))
                IconCircleButton(
                    icon = Icons.Rounded.Info,
                    contentDescription = "Информация",
                    onClick = { showInfo = true },
                )
            }
        }

        if (memory != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            ) {
                GlassPill {
                    Text(
                        "Водяной знак",
                        color = palette.text,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.size(10.dp))
                    SwemorySwitch(
                        checked = settings.watermark,
                        onCheckedChange = { viewModel.setWatermark(it) },
                    )
                }
            }
        }
    }

    if (showInfo && memory != null) {
        val vibe = Vibes.byId(memory.vibeId)
        SwemorySheet(
            onDismiss = { showInfo = false },
            title = "О воспоминании",
            subtitle = formatDateTime(memory.createdAt),
        ) {
            if (infoMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent.copy(alpha = 0.12f))
                        .padding(10.dp),
                ) {
                    Text(infoMessage!!, color = palette.accent, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
            }
            KeyValueRow("Вайб", "${vibe.title} · ${vibe.subtitle}")
            KeyValueRow(
                "Статус",
                when {
                    memory.specialMarks >= 2 -> "Особое воспоминание · x2"
                    memory.specialMarks == 1 -> "Особое воспоминание"
                    else -> "Обычное воспоминание"
                },
            )
            KeyValueRow("Место", memoryPlace(memory.city, memory.country) ?: if (memory.lat != null) "координаты сохранены" else "нет геометки")
            if (memory.lat != null && memory.lon != null) {
                KeyValueRow("Координаты", formatCoordinates(memory.lat, memory.lon))
            }
            KeyValueRow("Разрешение", "320 × 320 · 1:1")
            KeyValueRow("Размер", formatSize(memory.sizeBytes))
            if (memory.hintVibeId != null && memory.hintVibeId != memory.vibeId) {
                KeyValueRow("Подсказка обманула", Vibes.byId(memory.hintVibeId).title)
            }
            Spacer(Modifier.height(10.dp))
            if (memory.specialMarks < 2 && hope.balance > 0) {
                AccentButton(
                    text = "Назначить Надежду",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            infoMessage = when (val result = viewModel.assignHope(memory.id)) {
                                HopeResult.Ok -> "Надежда теперь на этом фото. Метку нельзя снять."
                                HopeResult.NotEnough -> "Свободных Надежд больше нет."
                                HopeResult.AlreadyFull -> "У фото уже две метки."
                                HopeResult.InvalidSelection -> "Не получилось."
                            }
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
            if (memory.specialMarks == 0) {
                Text(
                    "Удалить воспоминание",
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(12.dp)
                        .clickable { confirmDelete = true },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceHigh.copy(alpha = 0.6f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        "Особое воспоминание нельзя удалить или лишить метки.",
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }

    if (confirmDelete && memory != null) {
        SwemoryDialog(
            onDismiss = { confirmDelete = false },
            title = "Удалить воспоминание?",
            subtitle = "Файл и метаданные исчезнут с устройства.",
        ) {
            ConfirmationRow(
                text = "Это действие нельзя отменить. Особые метки остаются только на особых фото.",
                confirmText = "Удалить",
                onConfirm = {
                    confirmDelete = false
                    scope.launch {
                        if (viewModel.delete(memory)) onBack()
                    }
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}
