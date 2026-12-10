package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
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
import com.toolcute.swemory.data.Levels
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
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val trinkets by viewModel.trinkets.collectAsStateWithLifecycle()
    val deletion by viewModel.deletion.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val mySocialUser by viewModel.mySocialUser.collectAsStateWithLifecycle()
    val likesTotal by viewModel.myLikesTotal.collectAsStateWithLifecycle()
    val stats = remember(memories) { viewModel.computeStats(memories) }
    var detail by remember { mutableStateOf<StatDetail?>(null) }

    LaunchedEffect(Unit) { viewModel.refreshMe() }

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
                Metric(progress.level.toString(), "уровень", Modifier.weight(1f))
                Metric(trinkets.owned.size.toString(), "безделушек", Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionTitle(tr("Достижение", "Achievement", "実績"))
        Spacer(Modifier.height(10.dp))
        SwemoryCard(corner = 26) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val collected = likesTotal >= 500 || mySocialUser?.likes500 == true
                val shown = likesTotal.coerceAtMost(500)
                if (collected) {
                    Box(
                        Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.16f))
                            .border(2.dp, palette.accent.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SwemoryIcons.Heart, contentDescription = null, tint = palette.accent, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Бейдж за 500 лайков получен!", "500-like badge unlocked!", "500いいねバッジを獲得！"),
                        color = palette.text,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            "Сердечко появится рядом с именем, если у профиля нет более приоритетной роли.",
                            "The heart appears next to your name when no higher-priority role is shown.",
                            "優先度の高い役割がない場合、名前の横にハートが表示されます。",
                        ),
                        color = palette.muted,
                        fontSize = 9.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                } else {
                    Text(
                        tr("Бейдж за 500 лайков", "500-like badge", "500いいねバッジ"),
                        color = palette.text,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (account.isRegistered) "$shown / 500"
                        else tr("Войди в аккаунт, чтобы копить лайки", "Sign in to collect likes", "ログインしていいねを集めよう"),
                        color = palette.accent,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(palette.surfaceHigh)) {
                        Box(
                            Modifier
                                .fillMaxWidth((shown / 500f).coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr(
                            "Когда счётчик дойдёт до 500, он исчезнет и появится сердечко-бейдж.",
                            "At 500 the counter disappears and the heart badge appears.",
                            "500に達するとカウンターが消え、ハートバッジが表示されます。",
                        ),
                        color = palette.muted,
                        fontSize = 9.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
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
            Text(tr("Уровень и опыт", "Level and experience", "レベルと経験値"), color = palette.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Row(
                Modifier.clip(CircleShape).background(palette.accent.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SwemoryIcons.Experience, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
                Spacer(Modifier.size(4.dp))
                Text("Lv. ${progress.level}", color = palette.accent, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                KeyValueRow(tr("Всего опыта", "Total XP", "合計経験値"), progress.experience.toString())
                KeyValueRow(tr("Уровень", "Level", "レベル"), progress.level.toString())
                KeyValueRow(tr("Монеты", "Coins", "コイン"), com.toolcute.swemory.ui.i18n.coinText(progress.coinsCents))
                KeyValueRow(tr("Безделушки", "Trinkets", "トリンケット"), "${trinkets.owned.size} / ${com.toolcute.swemory.data.Trinkets.realIds.size}")
                Spacer(Modifier.height(8.dp))
                val next = Levels.nextThreshold(progress.experience)
                Text(
                    if (next == null) tr("Максимальный уровень", "Maximum level", "最大レベル")
                    else tr("До следующего уровня: ${next - progress.experience} XP", "${next - progress.experience} XP to the next level", "次のレベルまで ${next - progress.experience} XP"),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(palette.surfaceHigh)) {
                    Box(
                        Modifier
                            .fillMaxWidth(Levels.levelProgress(progress.experience))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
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
