package com.toolcute.swemory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.toolcute.swemory.data.HopeMilestones
import com.toolcute.swemory.data.HopeResult
import com.toolcute.swemory.data.HopeState
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.launch

private enum class HopeMode { Menu, Assign, Exchange, ApplyDonors, ApplyTarget }

@Composable
fun HopeDialog(
    memories: List<MemoryEntity>,
    hope: HopeState,
    onDismiss: () -> Unit,
    onAssign: suspend (Long) -> HopeResult,
    onExchange: suspend (Long, Long) -> HopeResult,
    onApply: suspend (Long, Long, Long) -> HopeResult,
) {
    val palette = LocalSwemory.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(HopeMode.Menu) }
    var selected by remember { mutableStateOf<List<Long>>(emptyList()) }
    var donors by remember { mutableStateOf<List<Long>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val title = when (mode) {
        HopeMode.Menu -> "Надежда"
        HopeMode.Assign -> "Назначить Надежду"
        HopeMode.Exchange -> "Обмен на Надежду"
        HopeMode.ApplyDonors -> "Две метки для одного"
        HopeMode.ApplyTarget -> "Выберите тихое фото"
    }
    val subtitle = when (mode) {
        HopeMode.Menu -> "${hope.balance} свободных меток на руках"
        HopeMode.Assign -> "Метка останется на фото навсегда"
        HopeMode.Exchange -> "Выберите два особых фото, по одной метке с каждого"
        HopeMode.ApplyDonors -> "Шаг 1 из 2: доноры, у которых есть особые метки"
        HopeMode.ApplyTarget -> "Шаг 2 из 2: обычное фото, которое станет двойным особым"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(palette.surface)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 28.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 42.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.border),
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.Top) {
                    if (mode != HopeMode.Menu) {
                        Box(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh)
                                .clickable {
                                    if (mode == HopeMode.ApplyTarget) {
                                        mode = HopeMode.ApplyDonors
                                        selected = emptyList()
                                    } else {
                                        mode = HopeMode.Menu
                                        selected = emptyList()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = palette.text, modifier = Modifier.size(17.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, color = palette.text, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(3.dp))
                        Text(subtitle, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceHigh)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = palette.muted, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))

                if (mode == HopeMode.Menu) {
                    MenuContent(
                        memories = memories,
                        hope = hope,
                        message = message,
                        onAssign = {
                            selected = emptyList()
                            message = null
                            mode = HopeMode.Assign
                        },
                        onExchange = {
                            selected = emptyList()
                            message = null
                            mode = HopeMode.Exchange
                        },
                        onApply = {
                            selected = emptyList()
                            donors = emptyList()
                            message = null
                            mode = HopeMode.ApplyDonors
                        },
                    )
                } else {
                    val selectable: (MemoryEntity) -> Boolean = when (mode) {
                        HopeMode.Assign -> { memory -> memory.specialMarks < 2 }
                        HopeMode.Exchange -> { memory -> memory.specialMarks >= 1 }
                        HopeMode.ApplyDonors -> { memory -> memory.specialMarks >= 1 }
                        HopeMode.ApplyTarget -> { memory ->
                            memory.specialMarks == 0 && memory.id !in donors
                        }
                        HopeMode.Menu -> { _ -> false }
                    }
                    val limit = when (mode) {
                        HopeMode.Assign -> 1
                        HopeMode.Exchange -> 2
                        HopeMode.ApplyDonors -> 2
                        HopeMode.ApplyTarget -> 1
                        HopeMode.Menu -> 0
                    }
                    val confirmText = when (mode) {
                        HopeMode.Assign -> "Назначить Надежду"
                        HopeMode.Exchange -> "Обменять на 1 Надежду"
                        HopeMode.ApplyDonors -> "Далее"
                        HopeMode.ApplyTarget -> "Вложить 2 метки"
                        HopeMode.Menu -> ""
                    }
                    Text(
                        when (mode) {
                            HopeMode.Assign -> "Фото с двумя метками уже нельзя усилить."
                            HopeMode.Exchange -> "Метки снимаются с доноров навсегда. Надежда появится сразу."
                            HopeMode.ApplyDonors -> "Подойдут фото с одной или двумя метками."
                            else -> "Фото получит две метки. Доноры потеряют по одной."
                        },
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (message != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(message!!, color = palette.accent, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = rememberLazyGridState(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(memories, key = { it.id }) { memory ->
                            val usable = selectable(memory)
                            val isSelected = memory.id in selected
                            MemoryTile(
                                memory = memory,
                                onClick = {
                                    if (!usable) return@MemoryTile
                                    selected = if (isSelected) {
                                        selected - memory.id
                                    } else if (selected.size < limit) {
                                        selected + memory.id
                                    } else {
                                        selected.drop(1) + memory.id
                                    }
                                },
                                selected = isSelected,
                                dimmed = !usable,
                                showSelectRing = usable,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            )
                        }
                        if (memories.isEmpty()) {
                            item {
                                Text(
                                    "Здесь пока пусто. Снимите первое воспоминание.",
                                    color = palette.muted,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${selected.size} из $limit",
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Spacer(Modifier.weight(1f))
                        AccentButton(
                            text = confirmText,
                            enabled = !busy && selected.size == limit &&
                                (mode != HopeMode.ApplyTarget || donors.size == 2),
                            onClick = {
                                scope.launch {
                                    busy = true
                                    when (mode) {
                                        HopeMode.Assign -> {
                                            val result = onAssign(selected.first())
                                            message = when (result) {
                                                HopeResult.Ok -> "Готово. Метка теперь на фото."
                                                HopeResult.NotEnough -> "Свободных Надежд нет."
                                                HopeResult.AlreadyFull -> "У фото уже две метки."
                                                HopeResult.InvalidSelection -> "Не получилось. Попробуйте снова."
                                            }
                                            if (result == HopeResult.Ok) {
                                                mode = HopeMode.Menu
                                                selected = emptyList()
                                            }
                                        }
                                        HopeMode.Exchange -> {
                                            val result = onExchange(selected[0], selected[1])
                                            message = when (result) {
                                                HopeResult.Ok -> "Обмен получился. +1 Надежда."
                                                HopeResult.NotEnough -> "Свободных Надежд нет."
                                                HopeResult.AlreadyFull -> "У фото уже две метки."
                                                HopeResult.InvalidSelection -> "Нужны два разных особых фото."
                                            }
                                            if (result == HopeResult.Ok) {
                                                mode = HopeMode.Menu
                                                selected = emptyList()
                                            }
                                        }
                                        HopeMode.ApplyDonors -> {
                                            donors = selected
                                            selected = emptyList()
                                            mode = HopeMode.ApplyTarget
                                        }
                                        HopeMode.ApplyTarget -> {
                                            val result = onApply(donors[0], donors[1], selected[0])
                                            message = when (result) {
                                                HopeResult.Ok -> "Две метки собраны на одном фото."
                                                HopeResult.NotEnough -> "Свободных Надежд нет."
                                                HopeResult.AlreadyFull -> "Фото уже особое."
                                                HopeResult.InvalidSelection -> "Не получилось. Проверьте выбор."
                                            }
                                            if (result == HopeResult.Ok) {
                                                mode = HopeMode.Menu
                                                selected = emptyList()
                                                donors = emptyList()
                                            }
                                        }
                                        HopeMode.Menu -> Unit
                                    }
                                    busy = false
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuContent(
    memories: List<MemoryEntity>,
    hope: HopeState,
    message: String?,
    onAssign: () -> Unit,
    onExchange: () -> Unit,
    onApply: () -> Unit,
) {
    val palette = LocalSwemory.current
    val specialCount = memories.count { it.isSpecial }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        if (message != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.accent.copy(alpha = 0.13f))
                    .padding(12.dp),
            ) {
                Text(message, color = palette.accent, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
        }
        HopeActionCard(
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accent) },
            title = "Назначить Надежду",
            subtitle = if (hope.balance > 0) {
                "Сделать любое фото особенным. Осталось ${hope.balance}."
            } else {
                "Свободных меток нет. Обменяйте особые фото или дождитесь вехи."
            },
            enabled = hope.balance > 0 && memories.isNotEmpty(),
            onClick = onAssign,
        )
        Spacer(Modifier.height(10.dp))
        HopeActionCard(
            icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = palette.accent) },
            title = "2 особых на 1 Надежду",
            subtitle = "Возьмите по метке с двух особых фото и получите свободную Надежду.",
            enabled = specialCount >= 2,
            onClick = onExchange,
        )
        Spacer(Modifier.height(10.dp))
        HopeActionCard(
            icon = { Icon(Icons.Rounded.CallMerge, contentDescription = null, tint = palette.accent) },
            title = "Собрать две метки на одном фото",
            subtitle = "Два особых фото станут обычными, а выбранное получит две метки.",
            enabled = specialCount >= 2,
            onClick = onApply,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceHigh.copy(alpha = 0.6f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                "Метку нельзя снять с фото. Можно только передать её дальше через обмен.",
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(22.dp))
        Text("Вехи Надежды", color = palette.text, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Баланс: ${hope.balance} · всего фото: ${memories.size}",
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        val next = HopeMilestones.steps.firstOrNull { it.photos !in hope.claimedSteps }
        HopeMilestones.steps.forEach { step ->
            val claimed = step.photos in hope.claimedSteps
            val isNext = step == next
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (claimed) palette.accent else palette.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (claimed) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                    } else {
                        Text(
                            "${HopeMilestones.steps.indexOf(step) + 1}",
                            color = palette.muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        step.title,
                        color = if (claimed || isNext) palette.text else palette.muted,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    if (isNext) {
                        val left = (step.photos - memories.size).coerceAtLeast(0)
                        Text(
                            "ещё $left фото",
                            color = palette.accent,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Text(
                    if (claimed) "получена" else if (isNext) "следующая" else "впереди",
                    color = if (isNext) palette.accent else palette.muted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (isNext) {
                val previous = HopeMilestones.steps.getOrNull(HopeMilestones.steps.indexOf(step) - 1)?.photos ?: 0
                val span = (step.photos - previous).coerceAtLeast(1)
                val done = (memories.size - previous).coerceIn(0, span)
                LinearProgressIndicator(
                    progress = { done.toFloat() / span },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 34.dp, end = 2.dp)
                        .height(3.dp)
                        .clip(CircleShape),
                    color = palette.accent,
                    trackColor = palette.surfaceHigh,
                )
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun HopeActionCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surfaceHigh.copy(alpha = if (enabled) 0.85f else 0.35f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (enabled) palette.accent.copy(alpha = 0.16f) else palette.surface),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) palette.text else palette.muted,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
