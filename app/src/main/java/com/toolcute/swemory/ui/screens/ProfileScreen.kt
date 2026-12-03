package com.toolcute.swemory.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush as GraphicsBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.R
import com.toolcute.swemory.data.HopeMilestones
import com.toolcute.swemory.data.SpecialChance
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.UserProfile
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.image.AvatarStore
import com.toolcute.swemory.image.CardPalette
import com.toolcute.swemory.image.ProfileCardRenderer
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.MemoryStats
import com.toolcute.swemory.ui.TopStat
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.AvatarImage
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.KeyValueRow
import com.toolcute.swemory.ui.components.PhotoChooserDialog
import com.toolcute.swemory.ui.components.PixelEditorDialog
import com.toolcute.swemory.ui.components.SectionTitle
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.formatShortDay
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onOpenCamera: () -> Unit,
) {
    val palette = LocalSwemory.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val hope by viewModel.hope.collectAsStateWithLifecycle()
    val deletion by viewModel.deletion.collectAsStateWithLifecycle()
    val stats = remember(memories) { viewModel.computeStats(memories) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var showShare by remember { mutableStateOf(false) }
    var showName by remember { mutableStateOf(false) }
    var showAvatarMenu by remember { mutableStateOf(false) }
    var showPhotoPicker by remember { mutableStateOf(false) }
    var showPixelEditor by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showHeaderPicker by remember { mutableStateOf(false) }
    var showChance by remember { mutableStateOf(false) }
    var statDetail by remember { mutableStateOf<StatDetail?>(null) }
    var sharing by remember { mutableStateOf(false) }
    var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 150.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SWEET MEMORY",
                    color = palette.accent,
                    fontSize = 9.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Memory of Me",
                    color = palette.text,
                    style = MaterialTheme.typography.displayLarge,
                )
            }
            IconCircleButton(SwemoryIcons.Settings, "Настройки", onClick = onOpenSettings)
        }
        Spacer(Modifier.height(16.dp))

        SwemoryCard(corner = 30) {
            Box(Modifier.fillMaxWidth().height(158.dp)) {
                HeaderBanner(
                    profile = profile,
                    memories = memories,
                    onClick = { showHeaderMenu = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                        .clickable { showAvatarMenu = true },
                ) {
                    AvatarImage(profile = profile, memories = memories, size = 96)
                }
            }
            Column(Modifier.padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.name.ifBlank { "Без имени" },
                                color = palette.text,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Spacer(Modifier.size(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceHigh)
                                    .clickable {
                                        nameDraft = profile.name
                                        showName = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(SwemoryIcons.Edit, contentDescription = "Изменить имя", tint = palette.muted, modifier = Modifier.size(12.dp))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "@${profile.idWord}",
                                color = palette.accent,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Spacer(Modifier.size(5.dp))
                            Icon(SwemoryIcons.Lock, contentDescription = null, tint = palette.muted, modifier = Modifier.size(10.dp))
                            Spacer(Modifier.size(3.dp))
                            Text("ID не меняется", color = palette.muted, fontSize = 10.sp)
                        }
                    }
                    IconCircleButton(
                        icon = SwemoryIcons.Share,
                        contentDescription = "Поделиться профилем",
                        onClick = { showShare = true },
                    )
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    ProfileMetric(stats.total.toString(), "воспоминаний", Modifier.weight(1f))
                    ProfileMetric(stats.special.toString(), "особых", Modifier.weight(1f))
                    ProfileMetric(formatShortDay(profile.firstLaunch), "первый день", Modifier.weight(1f))
                }
                HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                Spacer(Modifier.height(16.dp))
                AccentButton(
                    text = "Поделиться профилем",
                    modifier = Modifier.fillMaxWidth(),
                    icon = SwemoryIcons.Share,
                    onClick = { showShare = true },
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("Статистика")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = "Любимый день",
                value = stats.topWeekday?.label ?: "пока нет",
                detail = stats.topWeekday?.let { "${it.percent}% · ${it.count} фото" } ?: "снимите кадр",
                icon = SwemoryIcons.Calendar,
                onClick = { statDetail = StatDetail("Любимый день", stats.weekdayBreakdown) },
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "Любимый час",
                value = stats.topHour?.label ?: "пока нет",
                detail = stats.topHour?.let { "${it.percent}% · ${it.count} фото" } ?: "время подскажет",
                icon = SwemoryIcons.Clock,
                onClick = { statDetail = StatDetail("Любимый час", stats.hourBreakdown) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = "Любимый город",
                value = stats.topCity?.label ?: "пока нет",
                detail = stats.topCity?.let { "${it.percent}% · ${it.count} фото" }
                    ?: if (stats.located > 0) "город не определён" else "нужна геометка",
                icon = SwemoryIcons.Globe,
                onClick = { statDetail = StatDetail("Любимый город", stats.cityBreakdown) },
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "Любимая страна",
                value = stats.topCountry?.label ?: "пока нет",
                detail = stats.topCountry?.let { "${it.percent}% · ${it.count} фото" }
                    ?: if (stats.located > 0) "страна не определена" else "нужна геометка",
                icon = SwemoryIcons.Globe,
                onClick = { statDetail = StatDetail("Любимая страна", stats.countryBreakdown) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Особые воспоминания",
                        color = palette.text,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${stats.specialPercent}%",
                        color = palette.accent,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceHigh),
                ) {
                    if (stats.total > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth(stats.special.toFloat() / stats.total)
                                .height(9.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        SwemoryCard(
            modifier = Modifier.clickable { showChance = true },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Sparkle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Шанс особого", color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text("На следующий кадр", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    SpecialChance.formatPercent(stats.total),
                    color = palette.accent,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Text("Вайбы", color = palette.text, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Vibes.all.forEach { vibe ->
                    val vibeId = vibe.id
                    val stat = stats.vibeStats.firstOrNull { it.vibeId == vibeId }
                    val count = stat?.count ?: 0
                    val percent = stat?.percent ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VibeDot(vibeId, 16)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            Vibes.byId(vibeId).title,
                            color = if (count > 0) palette.text else palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1.05f),
                        )
                        Box(
                            Modifier
                                .weight(1.2f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(percent / 100f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(Vibes.byId(vibeId).color)),
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "$percent%",
                            color = if (count > 0) palette.text else palette.muted,
                            fontSize = 11.sp,
                            modifier = Modifier.width(34.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Text("Хранилище", color = palette.text, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                KeyValueRow("Все фото", "${stats.total}")
                KeyValueRow("Занято", formatSize(stats.totalBytes))
                KeyValueRow("В среднем", formatSize(stats.averageBytes))
                KeyValueRow("С геометкой", "${stats.located} из ${stats.total}")
                KeyValueRow("Сегодня", "${stats.photosToday}")
                KeyValueRow("Дней со мной", "${stats.daysActive}")
                KeyValueRow("Удаления на неделе", "${deletion.remaining} из ${deletion.limit}")
            }
        }

        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Надежды",
                color = palette.text,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SwemoryIcons.Hope, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
                Spacer(Modifier.size(4.dp))
                Text("${hope.balance}", color = palette.accent, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        hope.balance.toString(),
                        color = palette.accent,
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        "свободных меток на руках",
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                val next = HopeMilestones.steps.firstOrNull { it.photos !in hope.claimedSteps }
                val current = HopeMilestones.steps
                    .filter { it.photos in hope.claimedSteps }
                    .maxByOrNull { it.photos }
                val shown = listOfNotNull(current, next).distinctBy { it.photos }
                shown.forEach { step ->
                    val claimed = step.photos in hope.claimedSteps
                    val isNext = step == next
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (claimed) palette.accent else palette.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (claimed) {
                                Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(12.dp))
                            } else {
                                Text((HopeMilestones.steps.indexOf(step) + 1).toString(), color = palette.muted, fontSize = 9.sp)
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                        Text(
                            step.title,
                            color = palette.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (claimed) "получена" else "следующая",
                            color = if (isNext) palette.accent else palette.muted,
                            fontSize = 10.sp,
                        )
                    }
                    if (isNext) {
                        val previous = current?.photos ?: 0
                        val left = (step.photos - stats.total).coerceAtLeast(0)
                        val span = (step.photos - previous).coerceAtLeast(1)
                        val done = (stats.total - previous).coerceIn(0, span)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ещё $left фото", color = palette.accent, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(palette.surfaceHigh),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(done.toFloat() / span)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "by CuteTool!!!",
            color = palette.muted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }

    if (showShare) {
        ShareProfileDialog(
            profile = profile,
            stats = stats,
            memories = memories,
            sharing = sharing,
            onDismiss = { showShare = false },
            onShare = {
                scope.launch {
                    sharing = true
                    val bitmap = withContext(Dispatchers.Default) {
                        renderProfileCard(context, profile, stats, memories, palette)
                    }
                    ShareHelper.shareProfileCard(context, bitmap, profile.idWord)
                    bitmap.recycle()
                    sharing = false
                }
            },
        )
    }

    if (showName) {
        SwemoryDialog(
            onDismiss = { showName = false },
            title = "Ваше имя",
            subtitle = "Его можно менять когда угодно",
        ) {
            OutlinedTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 24) nameDraft = it },
                singleLine = true,
                placeholder = { Text("Например, Аня", color = palette.muted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    cursorColor = palette.accent,
                    focusedContainerColor = palette.surfaceHigh.copy(alpha = 0.4f),
                    unfocusedContainerColor = palette.surfaceHigh.copy(alpha = 0.4f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            AccentButton(
                text = "Сохранить",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    viewModel.setName(nameDraft)
                    showName = false
                },
            )
        }
    }

    if (showAvatarMenu) {
        SwemoryCenterCard(
            onDismiss = { showAvatarMenu = false },
            title = "Аватар",
            subtitle = "Фото из пантри или рисунок 16 × 16",
        ) {
            AvatarOption(
                icon = SwemoryIcons.Camera,
                title = "Из воспоминаний",
                subtitle = "Выберите любой готовый кадр",
                onClick = {
                    showAvatarMenu = false
                    showPhotoPicker = true
                },
            )
            Spacer(Modifier.height(10.dp))
            AvatarOption(
                icon = SwemoryIcons.Brush,
                title = "Пиксельный редактор",
                subtitle = "Сетка 16 × 16, кисть, ластик и очистка",
                onClick = {
                    showAvatarMenu = false
                    showPixelEditor = true
                },
            )
            if (profile.hasCustomAvatar) {
                Spacer(Modifier.height(10.dp))
                AvatarOption(
                    icon = SwemoryIcons.Lock,
                    title = "Убрать аватар",
                    subtitle = "Вернётся буква из вашего ID",
                    onClick = {
                        viewModel.clearAvatar()
                        showAvatarMenu = false
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showPhotoPicker) {
        PhotoChooserDialog(
            memories = memories,
            onDismiss = { showPhotoPicker = false },
            onSelect = { memory ->
                viewModel.usePhotoAsAvatar(memory.id)
                showPhotoPicker = false
            },
        )
    }

    if (showHeaderMenu) {
        SwemoryCenterCard(
            onDismiss = { showHeaderMenu = false },
            title = "Шапка профиля",
            subtitle = "Кадр, который встречает вас в профиле",
        ) {
            AvatarOption(
                icon = SwemoryIcons.Pantry,
                title = "Из воспоминаний",
                subtitle = "Выберите готовый кадр из пантри",
                onClick = {
                    showHeaderMenu = false
                    showHeaderPicker = true
                },
            )
            Spacer(Modifier.height(10.dp))
            AvatarOption(
                icon = SwemoryIcons.Camera,
                title = "Снять новое фото",
                subtitle = "Камера откроется сразу для шапки",
                onClick = {
                    showHeaderMenu = false
                    viewModel.requestHeaderCapture()
                    onOpenCamera()
                },
            )
            Spacer(Modifier.height(10.dp))
            AvatarOption(
                icon = SwemoryIcons.RandomPhoto,
                title = "Случайный фон",
                subtitle = "Один из трёх тёплых кадров Swemory",
                onClick = {
                    viewModel.randomizeDefaultHeader()
                    showHeaderMenu = false
                },
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showHeaderPicker) {
        PhotoChooserDialog(
            memories = memories,
            title = "Кадр для шапки",
            subtitle = "Он станет фоном профиля",
            onDismiss = { showHeaderPicker = false },
            onSelect = { memory ->
                viewModel.setHeaderPhoto(memory.id)
                showHeaderPicker = false
            },
        )
    }

    if (showPixelEditor) {
        PixelEditorDialog(
            initial = AvatarStore.loadGrid(profile.avatarPath) ?: AvatarStore.defaultArt(),
            onDismiss = { showPixelEditor = false },
            onSave = { pixels ->
                scope.launch {
                    withContext(Dispatchers.Default) { viewModel.savePixelAvatar(pixels) }
                }
                showPixelEditor = false
            },
        )
    }

    if (showChance) {
        SwemoryCenterCard(
            onDismiss = { showChance = false },
            title = "Шанс особого",
            subtitle = "Как выпадает редкое воспоминание",
        ) {
            KeyValueRow("Сейчас", SpecialChance.formatPercent(stats.total))
            KeyValueRow("База", "0,1%")
            KeyValueRow("После 100 фото", "+0,025% за каждый кадр")
            KeyValueRow("Всего фото", stats.total.toString())
            KeyValueRow("Потолок", "10%")
            Spacer(Modifier.height(10.dp))
            Text(
                "Шанс считается для следующего кадра. После 100 фото он растёт линейно и останавливается на 10%. Индикатор в камере честно показывает вайб будущего снимка.",
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (statDetail != null) {
        SwemoryCenterCard(
            onDismiss = { statDetail = null },
            title = statDetail!!.title,
            subtitle = "${statDetail!!.items.sumOf { it.count }} фото",
        ) {
            if (statDetail!!.items.isEmpty()) {
                Text("Пока нет данных", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            } else {
                statDetail!!.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(item.label, color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Box(
                            Modifier.weight(1.1f).height(5.dp).clip(CircleShape).background(palette.surfaceHigh),
                        ) {
                            Box(Modifier.fillMaxWidth(item.percent / 100f).height(5.dp).clip(CircleShape).background(palette.accent))
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("${item.percent}%", color = palette.accent, fontSize = 11.sp)
                        Spacer(Modifier.size(6.dp))
                        Text("${item.count}", color = palette.muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderBanner(
    profile: UserProfile,
    memories: List<MemoryEntity>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Box(modifier.background(palette.surfaceHigh)) {
        HeaderPhoto(
            profile = profile,
            memories = memories,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.35f),
                    ),
                ),
        )
        GlassPill(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            onClick = onClick,
        ) {
            Icon(
                SwemoryIcons.Camera,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.size(5.dp))
            Text(
                "Шапка",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun HeaderPhoto(
    profile: UserProfile,
    memories: List<MemoryEntity>,
    modifier: Modifier = Modifier,
) {
    val photoPath = remember(profile.headerPhotoId, memories) {
        profile.headerPhotoId?.let { id -> memories.firstOrNull { it.id == id }?.filePath }
    }
    if (photoPath != null) {
        AsyncImage(
            model = File(photoPath),
            contentDescription = "Шапка профиля",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(defaultHeaderRes(profile.defaultHeader)),
            contentDescription = "Шапка профиля",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

private fun defaultHeaderRes(index: Int): Int = when (index.mod(3)) {
    0 -> R.drawable.header_prim1
    1 -> R.drawable.header_prim2
    else -> R.drawable.header_prim3
}

@Composable
private fun ProfileMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = palette.text, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(2.dp))
        Text(label, color = palette.muted, fontSize = 10.sp)
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    SwemoryCard(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(5.dp))
                Text(label, color = palette.muted, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                color = palette.text,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(detail, color = palette.muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        }
    }
}

@Composable
private fun AvatarOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surfaceHigh.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ShareProfileDialog(
    profile: UserProfile,
    stats: MemoryStats,
    memories: List<MemoryEntity>,
    sharing: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
) {
    val palette = LocalSwemory.current
    SwemoryDialog(
        onDismiss = onDismiss,
        title = "Карточка профиля",
        subtitle = "Так вас увидят другие",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.surfaceHigh),
        ) {
            Column {
                Box(Modifier.fillMaxWidth().height(84.dp)) {
                    HeaderPhoto(
                        profile = profile,
                        memories = memories,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.35f),
                                ),
                            ),
                    )
                }
                Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    Box(Modifier.offset(y = (-30).dp)) {
                        AvatarImage(profile = profile, memories = memories, size = 68)
                    }
                    Text(
                        profile.name.ifBlank { "Без имени" },
                        color = palette.text,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.offset(y = (-20).dp),
                    )
                    Text(
                        "@${profile.idWord}",
                        color = palette.accent,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.offset(y = (-20).dp),
                    )
                    Row(Modifier.fillMaxWidth().offset(y = (-12).dp)) {
                        ProfileMetric(stats.total.toString(), "воспоминаний", Modifier.weight(1f))
                        ProfileMetric(stats.special.toString(), "особых", Modifier.weight(1f))
                        ProfileMetric(formatShortDay(profile.firstLaunch), "первый день", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VibeDot(stats.topVibe?.vibeId ?: 0, 15)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "чаще всего: ${stats.topVibe?.let { Vibes.byId(it.vibeId).title } ?: "пока нет"}",
                            color = palette.muted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Spacer(Modifier.weight(1f))
                        Text("by Swemory", color = palette.muted, fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AccentButton(
            text = if (sharing) "Готовим карточку..." else "Поделиться карточкой",
            modifier = Modifier.fillMaxWidth(),
            icon = SwemoryIcons.Share,
            enabled = !sharing,
            onClick = onShare,
        )
    }
}

private fun renderProfileCard(
    context: android.content.Context,
    profile: UserProfile,
    stats: MemoryStats,
    memories: List<MemoryEntity>,
    palette: com.toolcute.swemory.ui.theme.SwemoryPalette,
): Bitmap {
    val avatar: Bitmap? = when {
        profile.avatarPhotoId != null -> {
            val path = memories.firstOrNull { it.id == profile.avatarPhotoId }?.filePath
            path?.let { BitmapFactory.decodeFile(it) }
        }
        profile.avatarPath != null -> AvatarStore.load(profile.avatarPath)
        else -> null
    }
    val cardPalette = CardPalette(
        bg = palette.bg.toArgb(),
        surface = palette.surface.toArgb(),
        text = palette.text.toArgb(),
        muted = palette.muted.toArgb(),
        accent = palette.accent.toArgb(),
        accent2 = palette.accentSoft.toArgb(),
        onAccent = palette.onAccent.toArgb(),
    )
    val header: Bitmap? = if (profile.headerPhotoId != null) {
        val path = memories.firstOrNull { it.id == profile.headerPhotoId }?.filePath
        path?.let { BitmapFactory.decodeFile(it) }
    } else {
        BitmapFactory.decodeResource(context.resources, defaultHeaderRes(profile.defaultHeader))
    }
    val result = ProfileCardRenderer.render(
        context = context,
        profile = profile,
        memories = stats.total,
        special = stats.special,
        topVibe = stats.topVibe?.let { Vibes.byId(it.vibeId).title } ?: "пока нет",
        palette = cardPalette,
        avatar = avatar,
        header = header,
    )
    if (header != null && header !== avatar) header.recycle()
    avatar?.recycle()
    return result
}

private data class StatDetail(val title: String, val items: List<TopStat>)
