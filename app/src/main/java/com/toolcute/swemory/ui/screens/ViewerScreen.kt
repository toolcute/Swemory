package com.toolcute.swemory.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.DeleteResult
import com.toolcute.swemory.data.HopeResult
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.image.VibeProcessor
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.ConfirmationRow
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.KeyValueRow
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.SwemorySwitch
import com.toolcute.swemory.ui.components.VibeIcon
import com.toolcute.swemory.ui.components.WatermarkBadge
import com.toolcute.swemory.ui.formatCoordinates
import com.toolcute.swemory.ui.formatDateTime
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.memoryPlace
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.MediaStoreSaver
import com.toolcute.swemory.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val deletion by viewModel.deletion.collectAsStateWithLifecycle()
    val startIndex = remember(memoryId, memories.size) {
        memories.indexOfFirst { it.id == memoryId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = startIndex) { memories.size }
    val memory = memories.getOrNull(pagerState.currentPage)
    val shareVibe = memory?.let { vibeName(it.vibeId) } ?: ""
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var showInfo by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    fun exportImage() {
        val item = memory ?: return
        val marked = settings.watermark && item.watermarkedPath != null
        scope.launch {
            val source = withContext(Dispatchers.Default) {
                BitmapFactory.decodeFile(if (marked) item.watermarkedPath else item.filePath)
            }
            if (source == null) {
                exportMessage = "Не удалось открыть фото"
                return@launch
            }
            val outgoing = withContext(Dispatchers.Default) {
                if (settings.watermark && !marked) VibeProcessor.withWatermark(context, source) else source
            }
            val saved = withContext(Dispatchers.Default) {
                MediaStoreSaver.save(context, outgoing)
            }
            if (outgoing !== source) outgoing.recycle()
            source.recycle()
            exportMessage = if (saved) "Сохранено в галерею" else "Не удалось сохранить"
        }
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) exportImage() else exportMessage = "Нужен доступ к галерее"
    }

    fun requestExport() {
        val needsLegacyPermission = Build.VERSION.SDK_INT <= 28 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            legacyStorageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            exportImage()
        }
    }

    LaunchedEffect(exportMessage) {
        if (exportMessage != null) {
            delay(2_600)
            exportMessage = null
        }
    }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        if (memories.isEmpty()) {
            Text("Воспоминание не найдено", color = palette.muted, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                ) { page ->
                    val item = memories.getOrNull(page) ?: return@HorizontalPager
                    val file = remember(item.id, settings.watermark) {
                        if (settings.watermark && item.watermarkedPath != null) {
                            File(item.watermarkedPath)
                        } else {
                            File(item.filePath)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    ) {
                        AsyncImage(
                            model = file,
                            contentDescription = tr("Воспоминание", "Memory", "思い出"),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (settings.watermark && item.watermarkedPath == null) {
                            WatermarkBadge(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                memory?.let {
                    ViewerVibePill(vibeId = it.vibeId)
                }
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
                icon = SwemoryIcons.ArrowBack,
                contentDescription = tr("Назад", "Back", "戻る"),
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            if (memory != null) {
                IconCircleButton(
                    icon = SwemoryIcons.Download,
                    contentDescription = tr("Скачать", "Download", "保存"),
                    onClick = { requestExport() },
                )
                Spacer(Modifier.size(8.dp))
                IconCircleButton(
                    icon = SwemoryIcons.Feed,
                    contentDescription = tr("В Memory List", "To Memory List", "メモリーリストへ"),
                    onClick = { viewModel.requestPublish(memory.id) },
                )
                Spacer(Modifier.size(8.dp))
                IconCircleButton(
                    icon = SwemoryIcons.Share,
                    contentDescription = tr("Поделиться", "Share", "共有"),
                    onClick = {
                        ShareHelper.shareMemory(
                            context = context,
                            original = File(memory.filePath),
                            watermarked = memory.watermarkedPath?.let { File(it) },
                            watermark = settings.watermark,
                            vibeTitle = shareVibe,
                        )
                    },
                )
                Spacer(Modifier.size(8.dp))
                IconCircleButton(
                    icon = SwemoryIcons.Info,
                    contentDescription = tr("Информация", "Info", "情報"),
                    onClick = { showInfo = true },
                )
            }
        }

        if (memory != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                exportMessage?.let { message ->
                    GlassPill {
                        Icon(
                            SwemoryIcons.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            message,
                            color = palette.text,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                }
                GlassPill {
                    Icon(
                        SwemoryIcons.Watermark,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.size(7.dp))
                    Text(
                        tr("Водяной знак", "Watermark", "ウォーターマーク"),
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
        SwemoryCenterCard(
            onDismiss = { showInfo = false },
            title = tr("О воспоминании", "About this memory", "この思い出について"),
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tr("Вайб", "Vibe", "雰囲気"),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier.weight(1.2f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.toolcute.swemory.ui.components.VibeDot(memory.vibeId, 16)
                    Spacer(Modifier.size(6.dp))
                    Text(
                        vibeName(vibe.id),
                        color = palette.text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            KeyValueRow(
                tr("Статус", "Status", "状態"),
                if (memory.specialMarks > 0) tr("Особое воспоминание", "Special memory", "特別な思い出") else tr("Обычное воспоминание", "Ordinary memory", "普通の思い出"),
            )
            KeyValueRow(tr("Место", "Place", "場所"), memoryPlace(memory.city, memory.country) ?: if (memory.lat != null) "координаты сохранены" else "нет геометки")
            if (memory.lat != null && memory.lon != null) {
                KeyValueRow(tr("Координаты", "Coordinates", "座標"), formatCoordinates(memory.lat, memory.lon))
            }
            KeyValueRow(tr("Разрешение", "Resolution", "解像度"), "320 × 320 · 1:1")
            KeyValueRow(tr("Размер", "Size", "サイズ"), formatSize(memory.sizeBytes))
            KeyValueRow(tr("Удаления", "Deletions", "削除"), "${deletion.remaining} из ${deletion.limit} на этой неделе")
            Spacer(Modifier.height(10.dp))
            if (memory.specialMarks < 2 && hope.balance > 0) {
                AccentButton(
                    text = tr("Назначить Надежду", "Assign Hope", "希望を割り当てる"),
                    modifier = Modifier.fillMaxWidth(),
                    icon = SwemoryIcons.Hope,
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
                if (deletion.remaining > 0) {
                    Text(
                        "Удалить воспоминание · осталось ${deletion.remaining} на этой неделе",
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
                        Icon(SwemoryIcons.Delete, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "Лимит 5 удалений на этой неделе закончился. Воспоминание останется до понедельника.",
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceHigh.copy(alpha = 0.6f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(SwemoryIcons.Delete, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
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
                text = "Это действие нельзя отменить. После него останется ${(deletion.remaining - 1).coerceAtLeast(0)} из ${deletion.limit} удалений на этой неделе.",
                confirmText = "Удалить",
                onConfirm = {
                    confirmDelete = false
                    scope.launch {
                        when (viewModel.delete(memory)) {
                            DeleteResult.Ok -> onBack()
                            DeleteResult.WeeklyLimit -> infoMessage =
                                "Лимит 5 удалений в неделю уже израсходован. Попробуйте в следующий понедельник."
                            DeleteResult.Special -> infoMessage =
                                "Особое воспоминание нельзя удалить или лишить метки."
                        }
                    }
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

@Composable
private fun ViewerVibePill(vibeId: Int) {
    val palette = LocalSwemory.current
    val vibe = com.toolcute.swemory.data.Vibes.byId(vibeId)
    var expanded by remember { mutableStateOf(false) }
    val iconSize by animateDpAsState(if (expanded) 34.dp else 16.dp, label = "viewerVibeIcon")
    LaunchedEffect(expanded) {
        if (expanded) {
            kotlinx.coroutines.delay(10_000)
            expanded = false
        }
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surfaceHigh.copy(alpha = 0.92f))
            .clickable { expanded = !expanded }
            .animateContentSize()
            .padding(horizontal = if (expanded) 16.dp else 12.dp, vertical = if (expanded) 10.dp else 7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VibeIcon(vibeId, iconSize)
            Spacer(Modifier.size(if (expanded) 10.dp else 6.dp))
            if (expanded) {
                Column {
                    Text(vibeName(vibe.id), color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text(tr("Вайб этого фото!", "The vibe of this photo!", "この写真の雰囲気！"), color = palette.muted, fontSize = 10.sp)
                }
            } else {
                Text(vibeName(vibe.id), color = palette.text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
