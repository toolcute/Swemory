package com.toolcute.swemory.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.data.HopeMilestones
import com.toolcute.swemory.data.SpecialChance
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.TopStat
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.KeyValueRow
import com.toolcute.swemory.ui.components.SectionTitle
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory

@Composable
fun StatsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val palette = LocalSwemory.current
    val uiLang = LocalLang.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val hope by viewModel.hope.collectAsStateWithLifecycle()
    val deletion by viewModel.deletion.collectAsStateWithLifecycle()
    val stats = remember(memories) { viewModel.computeStats(memories) }
    var detail by remember { mutableStateOf<StatDetail?>(null) }
    var showChance by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 30.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton(SwemoryIcons.ArrowBack, "Назад", onClick = onBack)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Статистика", "Statistics", "統計"), color = palette.text, style = MaterialTheme.typography.displayMedium)
                Text(tr("Вся память в цифрах", "All your memories in numbers", "思い出を数字で"), color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(18.dp))
        SwemoryCard(corner = 28) {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Metric(stats.total.toString(), "воспоминаний", Modifier.weight(1f))
                Metric(stats.special.toString(), "особых", Modifier.weight(1f))
                Metric(if (stats.total > 0) "${stats.specialPercent}%" else "0%", "особых", Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionTitle(tr("Любимое", "Favourites", "お気に入り"))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = tr("Любимый день", "Favourite day", "好きな曜日"),
                value = stats.topWeekday?.label ?: tr("Пока нет", "Not yet", "まだありません"),
                detail = stats.topWeekday?.let { "${it.percent}% · ${it.count} фото" } ?: tr("снимите пару кадров", "take a few photos", "写真を撮ってみてください"),
                icon = SwemoryIcons.Calendar,
                onClick = { detail = StatDetail(trFor(uiLang, "Любимый день", "Favourite day", "好きな曜日"), stats.weekdayBreakdown) },
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = tr("Любимый час", "Favourite hour", "好きな時間"),
                value = stats.topHour?.label ?: tr("Пока нет", "Not yet", "まだありません"),
                detail = stats.topHour?.let { "${it.percent}% · ${it.count} фото" } ?: tr("время покажет", "time will tell", "時間が教えてくれます"),
                icon = SwemoryIcons.Clock,
                onClick = { detail = StatDetail(trFor(uiLang, "Любимый час", "Favourite hour", "好きな時間"), stats.hourBreakdown) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = tr("Любимый город", "Favourite city", "好きな街"),
                value = stats.topCity?.label ?: tr("Пока нет", "Not yet", "まだありません"),
                detail = stats.topCity?.let { "${it.percent}% · ${it.count} фото" } ?: tr("нужна геолокация", "location needed", "位置情報が必要"),
                icon = SwemoryIcons.Globe,
                onClick = { detail = StatDetail(trFor(uiLang, "Любимый город", "Favourite city", "好きな街"), stats.cityBreakdown) },
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = tr("Любимая страна", "Favourite country", "好きな国"),
                value = stats.topCountry?.label ?: tr("Пока нет", "Not yet", "まだありません"),
                detail = stats.topCountry?.let { "${it.percent}% · ${it.count} фото" } ?: tr("нужна геолокация", "location needed", "位置情報が必要"),
                icon = SwemoryIcons.Globe,
                onClick = { detail = StatDetail(trFor(uiLang, "Любимая страна", "Favourite country", "好きな国"), stats.countryBreakdown) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(16.dp))
        SwemoryCard(modifier = Modifier.clickable { showChance = true }) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Sparkle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Шанс особого воспоминания", "Special memory chance", "特別な思い出の確率"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text(tr("Открыть механику", "See how it works", "仕組みを見る"), color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                Text(SpecialChance.formatPercent(stats.total), color = palette.accent, style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionTitle(tr("Вайбы", "Vibes", "雰囲気"))
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Vibes.all.forEach { vibe ->
                    val stat = stats.vibeStats.firstOrNull { it.vibeId == vibe.id }
                    val count = stat?.count ?: 0
                    val percent = stat?.percent ?: 0
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        VibeDot(vibe.id, 16)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            vibeName(vibe.id),
                            color = if (count > 0) palette.text else palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1.05f),
                        )
                        Box(Modifier.weight(1.2f).height(5.dp).clip(CircleShape).background(palette.surfaceHigh)) {
                            Box(Modifier.fillMaxWidth(percent / 100f).height(5.dp).clip(CircleShape).background(Color(vibe.color)))
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("$percent%", color = if (count > 0) palette.text else palette.muted, fontSize = 11.sp, modifier = Modifier.width(34.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionTitle(tr("Хранилище", "Storage", "ストレージ"))
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                KeyValueRow(tr("Всего фото", "Total photos", "写真の合計"), stats.total.toString())
                KeyValueRow(tr("Размер", "Size", "サイズ"), formatSize(stats.totalBytes))
                KeyValueRow(tr("В среднем", "Average", "平均"), formatSize(stats.averageBytes))
                KeyValueRow(tr("С геолокацией", "With location", "位置情報あり"), "${stats.located} из ${stats.total}")
                KeyValueRow(tr("Сегодня", "Today", "今日"), stats.photosToday.toString())
                KeyValueRow(tr("Дней с Swemory", "Days with Swemory", "Swemoryと過ごした日"), stats.daysActive.toString())
                KeyValueRow(tr("Удаления", "Deletions", "削除"), "${deletion.remaining} из ${deletion.limit}")
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Дорога надежды", "Hope road", "希望の道"), color = palette.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Row(
                Modifier.clip(CircleShape).background(palette.accent.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 5.dp),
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
                val next = HopeMilestones.steps.firstOrNull { it.photos !in hope.claimedSteps }
                val current = HopeMilestones.steps.filter { it.photos in hope.claimedSteps }.maxByOrNull { it.photos }
                val shown = listOfNotNull(current, next).distinctBy { it.photos }
                shown.forEach { step ->
                    val claimed = step.photos in hope.claimedSteps
                    val isNext = step == next
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(if (claimed) palette.accent else palette.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (claimed) {
                                Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(12.dp))
                            } else {
                                Text((HopeMilestones.steps.indexOf(step) + 1).toString(), color = palette.muted, fontSize = 9.sp)
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                        Text(step.title, color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(if (claimed) tr("получена", "claimed", "受取済み") else tr("следующая", "next", "次"), color = if (isNext) palette.accent else palette.muted, fontSize = 10.sp)
                    }
                    if (isNext) {
                        val previous = current?.photos ?: 0
                        val left = (step.photos - stats.total).coerceAtLeast(0)
                        val span = (step.photos - previous).coerceAtLeast(1)
                        val done = (stats.total - previous).coerceIn(0, span)
                        Text(tr("ещё $left фото", "$left photos to go", "あと${left}枚"), color = palette.accent, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(palette.surfaceHigh)) {
                            Box(Modifier.fillMaxWidth(done.toFloat() / span).height(6.dp).clip(CircleShape).background(palette.accent))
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

    if (showChance) {
        SwemoryCenterCard(
            onDismiss = { showChance = false },
            title = "Шанс особого",
            subtitle = "Как работает редкая метка",
        ) {
            KeyValueRow(tr("Сейчас", "Now", "現在"), SpecialChance.formatPercent(stats.total))
            KeyValueRow(tr("База", "Base", "基本"), "0,1%")
            KeyValueRow(tr("После 100 фото", "After 100 photos", "100枚以降"), "+0,025% за кадр")
            KeyValueRow(tr("Всего фото", "Total photos", "写真の合計"), stats.total.toString())
            KeyValueRow(tr("Потолок", "Cap", "上限"), "10%")
            Spacer(Modifier.height(10.dp))
            Text(
                "Шанс считается для следующего кадра. После 100 фото он медленно растёт и останавливается на 10%. Округление показывается в статистике, но внутри используется точное значение.",
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (detail != null) {
        SwemoryCenterCard(
            onDismiss = { detail = null },
            title = detail!!.title,
            subtitle = "${detail!!.items.sumOf { it.count }} фото",
        ) {
            if (detail!!.items.isEmpty()) {
                Text(tr("Пока нет данных", "No data yet", "まだデータがありません"), color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            } else {
                detail!!.items.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.label, color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Box(Modifier.weight(1.1f).height(5.dp).clip(CircleShape).background(palette.surfaceHigh)) {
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
private fun Metric(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = palette.text, style = MaterialTheme.typography.titleLarge)
        Text(label, color = palette.muted, fontSize = 10.sp)
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    SwemoryCard(modifier = modifier.then(Modifier.clickable(onClick = onClick))) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(5.dp))
                Text(label, color = palette.muted, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
            Text(value, color = palette.text, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(detail, color = palette.muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        }
    }
}

private data class StatDetail(val title: String, val items: List<TopStat>)
