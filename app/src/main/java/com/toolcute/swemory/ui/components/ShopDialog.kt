package com.toolcute.swemory.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.Banner
import com.toolcute.swemory.data.Rarity
import com.toolcute.swemory.data.TaskDef
import com.toolcute.swemory.data.TaskPeriod
import com.toolcute.swemory.data.TaskState
import com.toolcute.swemory.data.Tasks
import com.toolcute.swemory.data.Trinkets
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.i18n.AppLang
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.coinText
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.delay

private enum class ShopScreen { Main, Tasks, Book }

@Composable
fun ShopDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    startInTasks: Boolean = false,
) {
    val palette = LocalSwemory.current
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val trinkets by viewModel.trinkets.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(if (startInTasks) ShopScreen.Tasks else ShopScreen.Main) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(palette.bgAlt, palette.bg),
                        radius = 2200f,
                    ),
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            when (screen) {
                ShopScreen.Main -> ShopMain(
                    viewModel = viewModel,
                    coinsCents = progress.coinsCents,
                    onBack = onDismiss,
                    onTasks = { screen = ShopScreen.Tasks },
                    onBook = { screen = ShopScreen.Book },
                )
                ShopScreen.Tasks -> TasksBook(
                    viewModel = viewModel,
                    title = tr("Задания", "Tasks", "タスク"),
                    onBack = { screen = ShopScreen.Main },
                )
                ShopScreen.Book -> PhoneBook(
                    owned = trinkets.owned,
                    obtainedAt = trinkets.obtainedAt,
                    customNames = trinkets.customNames,
                    onBack = { screen = ShopScreen.Main },
                )
            }
            BetaOverlay()
        }
    }
}

@Composable
private fun ShopMain(
    viewModel: MainViewModel,
    coinsCents: Long,
    onBack: () -> Unit,
    onTasks: () -> Unit,
    onBook: () -> Unit,
) {
    val palette = LocalSwemory.current
    val lang = LocalLang.current
    val trinkets by viewModel.trinkets.collectAsStateWithLifecycle()
    val currentMonth = remember { java.time.LocalDate.now().monthValue }
    val activeId = Trinkets.activeTemporary(currentMonth).id
    var selectedIndex by remember {
        mutableIntStateOf(
            Trinkets.banners.indexOfFirst { it.id == activeId }.coerceAtLeast(0),
        )
    }
    var resultId by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showChances by remember { mutableStateOf(false) }
    val banner = Trinkets.banners[selectedIndex]
    val available = banner.eternal || banner.id == activeId
    val canAfford = coinsCents >= 10_000L
    val allOwned = banner.items.all { it in trinkets.owned }
    val missingCoins = (10_000L - coinsCents).coerceAtLeast(0L)
    val latestFromBanner = banner.items
        .filter { it in trinkets.owned }
        .maxByOrNull { trinkets.obtainedAt[it] ?: 0L }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(resultId) {
        if (resultId != null) {
            scale.snapTo(0.45f)
            scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Магазин", "Shop", "ショップ"),
                    color = palette.text,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 28.sp,
                )
                Text(
                    coinText(coinsCents),
                    color = palette.accent,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TasksPill(onClick = onTasks)
                IconCircleButton(SwemoryIcons.Close, tr("Закрыть", "Close", "閉じる"), size = 44, onClick = onBack)
            }
        }

        BannerBackdrop(
            banner = banner,
            month = currentMonth,
            lastPulled = latestFromBanner,
            customNames = trinkets.customNames,
        )

        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Trinkets.banners.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Box(
                    Modifier
                        .size(if (selected) 34.dp else 28.dp)
                        .clip(CircleShape)
                        .background(Color(item.color))
                        .then(
                            if (selected) {
                                Modifier.border(2.dp, palette.text, CircleShape)
                            } else {
                                Modifier
                            },
                        )
                        .clickable {
                            selectedIndex = index
                            resultId = null
                            message = null
                        },
                )
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                tr("Деньговыжималка", "Money squeezer", "マネースクイーザー"),
                color = palette.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                bannerTitle(banner),
                color = palette.text.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                when {
                    !available -> tr("Баннер отдыхает — крутка закрыта", "This banner is resting — pulls are closed", "休憩中 — 引けません")
                    allOwned -> tr("Всё собрано", "Everything is collected", "すべて収集済み")
                    !canAfford -> tr("Не хватает ${coinText(missingCoins)}", "Short by ${coinText(missingCoins)}", "あと${coinText(missingCoins)}")
                    else -> tr("Готово к крутке", "Ready to pull", "引けます")
                },
                color = palette.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(14.dp))
            FigmaPillButton(
                text = when {
                    !available -> tr("Не активен", "Not active", "非アクティブ")
                    allOwned -> tr("Всё собрано", "All collected", "すべて収集済み")
                    !canAfford -> tr("Нужно 100 монет", "Need 100 coins", "100コイン必要")
                    else -> tr("Крутить за 100 монет", "Pull for 100 coins", "100コインで引く")
                },
                enabled = available && canAfford && !allOwned,
                onClick = {
                    val result = viewModel.pullTrinket(banner.id)
                    message = when {
                        result.noCoins -> trFor(lang, "Не хватает монет", "Not enough coins", "コインが足りません")
                        result.noItems -> trFor(lang, "В этом баннере всё собрано", "Everything is collected", "このバナーは全部集めました")
                        else -> null
                    }
                    if (result.trinketId != null) resultId = result.trinketId
                },
            )

            if (resultId != null) {
                val id = resultId!!
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(rarityColor(Trinkets.rarityOf(id)).copy(alpha = 0.12f))
                        .border(1.dp, rarityColor(Trinkets.rarityOf(id)).copy(alpha = 0.4f), RoundedCornerShape(26.dp))
                        .padding(12.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        TrinketImage(
                            id,
                            size = 132.dp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = scale.value
                                scaleY = scale.value
                                rotationZ = (1f - scale.value) * 16f
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        RarityBadge(Trinkets.rarityOf(id))
                        Spacer(Modifier.height(4.dp))
                        Text(trinketTitle(id), color = palette.text, style = MaterialTheme.typography.titleMedium)
                        Text(
                            sourceLabel(Trinkets.get(id).source),
                            color = palette.muted,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message!!, color = palette.accent, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(24.dp))
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            ShopEntryCard(
                title = tr("Книжка", "Book", "図鑑"),
                subtitle = tr("Все ${Trinkets.realIds.size} безделушки", "All ${Trinkets.realIds.size} trinkets", "全${Trinkets.realIds.size}個"),
                badge = "${trinkets.owned.size} / ${Trinkets.realIds.size}",
                icon = SwemoryIcons.PhoneBook,
                onClick = onBook,
            )

            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                Text(
                    tr("Расписание", "Schedule", "スケジュール"),
                    color = palette.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    tr("Сейчас: ", "Now: ", "現在: ") + monthName(currentMonth),
                    color = palette.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            ScheduleCard(
                currentMonth = currentMonth,
                selectedIndex = selectedIndex,
                onSelect = {
                    selectedIndex = it
                    resultId = null
                    message = null
                },
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SwemoryIcons.Leaf, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    tr("Бытие работает круглый год", "Being runs all year long", "存在はずっと稼働"),
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(2.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .clickable { showChances = true },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    tr("Шансы на выпадение", "Drop chances", "排出確率"),
                    color = palette.accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showChances) {
        SwemoryDialog(
            onDismiss = { showChances = false },
            title = tr("Шансы на выпадение", "Drop chances", "排出確率"),
            subtitle = bannerTitle(banner),
        ) {
            val legendary = Trinkets.countByRarity(banner, Rarity.LEGENDARY)
            val rare = Trinkets.countByRarity(banner, Rarity.RARE)
            val common = Trinkets.countByRarity(banner, Rarity.COMMON)
            Text(
                tr(
                    "Одна крутка стоит 100 монет. Сначала выбирается редкость, потом случайная безделушка из этой редкости.",
                    "One pull costs 100 coins. Rarity is chosen first, then a random trinket of that rarity.",
                    "1回100コイン。まずレア度を選び、その中からランダムに1つ出ます。",
                ),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
            ChanceRow(tr("Легендарная", "Legendary", "伝説"), legendary, 3, Rarity.LEGENDARY)
            Spacer(Modifier.height(7.dp))
            ChanceRow(tr("Редкая", "Rare", "レア"), rare, 17, Rarity.RARE)
            Spacer(Modifier.height(7.dp))
            ChanceRow(tr("Обычная", "Common", "普通"), common, 80, Rarity.COMMON)
            Spacer(Modifier.height(10.dp))
            Text(
                tr("Особые и уникальные безделушки в баннерах не выпадают.", "Special and unique trinkets never drop from banners.", "特別・ユニークはバナーから出ません。"),
                color = palette.muted,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun TasksPill(onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Row(
        Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(SwemoryIcons.Feed, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
        Text(
            tr("Задания", "Tasks", "タスク"),
            color = palette.onAccent,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun FigmaPillButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(if (enabled) palette.accent else palette.surfaceHigh)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) palette.onAccent else palette.accent.copy(alpha = 0.7f),
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun ShopEntryCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(palette.surface, palette.bg),
                ),
            )
            .border(1.dp, palette.border, RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).background(palette.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = palette.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            badge,
            color = palette.accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.15f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Spacer(Modifier.width(8.dp))
        Icon(SwemoryIcons.External, contentDescription = null, tint = palette.muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ScheduleCard(
    currentMonth: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = LocalSwemory.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(palette.surface, palette.bg)))
            .border(1.dp, palette.border, RoundedCornerShape(26.dp))
            .padding(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
            (1..12).forEach { month ->
                val current = month == currentMonth
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (current) palette.accent else Color.Transparent)
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        monthName(month).uppercase(),
                        color = if (current) palette.onAccent else palette.muted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Trinkets.banners.forEachIndexed { index, item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(index) }
                    .padding(vertical = 5.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(item.color)),
                )
                Text(
                    bannerTitle(item),
                    color = palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                (1..12).forEach { month ->
                    val owns = Trinkets.bannerForMonth(month).id == item.id
                    val current = month == currentMonth
                    Box(
                        Modifier
                            .weight(1f)
                            .height(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (owns) Color(item.color) else Color.White.copy(alpha = 0.07f),
                            )
                            .then(
                                if (current) {
                                    Modifier.border(1.dp, palette.accent, RoundedCornerShape(6.dp))
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
            }
            Spacer(Modifier.height(11.dp))
        }
        Text(
            tr(
                "Текущий месяц подсвечен. Нажми на баннер, чтобы открыть его.",
                "The current month is highlighted. Tap a banner to open it.",
                "現在の月がハイライトされます。タップで開きます。",
            ),
            color = palette.muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun ChanceRow(label: String, count: Int, percent: Int, rarity: Rarity) {
    val palette = LocalSwemory.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rarityColor(rarity).copy(alpha = 0.10f))
            .border(1.dp, rarityColor(rarity).copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RarityBadge(rarity)
        Spacer(Modifier.width(9.dp))
        Text(label, color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            tr("$count шт. · $percent%", "$count pcs · $percent%", "${count}個・${percent}%"),
            color = palette.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun BannerBackdrop(
    banner: Banner,
    month: Int,
    lastPulled: Int?,
    customNames: Map<Int, String>,
) {
    val palette = LocalSwemory.current
    val transition = rememberInfiniteTransition(label = "banner")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bannerPhase",
    )
    var slotStart by remember(banner.id) { mutableIntStateOf(0) }
    LaunchedEffect(banner.id) {
        while (true) {
            delay(4500)
            slotStart = (slotStart + 3) % banner.items.size
        }
    }
    val art = when (banner.id) {
        "satiated" -> "green_waves.jpg"
        "notfunny" -> "red_checker.jpg"
        "multiverse1" -> "pink_dots.jpg"
        "multiverse2" -> "purple_checker.jpg"
        "tasty" -> "stripes.jpg"
        else -> "spirals.jpg"
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .aspectRatio(4f / 4.2f)
            .clip(RoundedCornerShape(44.dp)),
    ) {
        val w = maxWidth
        val h = maxHeight
        AsyncImage(
            model = "file:///android_asset/banners/$art",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1.08f + kotlin.math.sin(phase * kotlin.math.PI.toFloat() * 2f) * 0.02f
                    scaleX = s
                    scaleY = s
                    translationX = kotlin.math.sin(phase * kotlin.math.PI.toFloat() * 2f) * 10f
                    translationY = kotlin.math.cos(phase * kotlin.math.PI.toFloat() * 2f) * 8f
                },
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.46f)),
                    ),
                ),
        )

        val chosen = List(3) { index -> banner.items[(slotStart + index) % banner.items.size] }
        val sizeFracs = listOf(0.254f, 0.322f, 0.264f)
        val cxs = listOf(0.205f, 0.500f, 0.795f)
        val cys = listOf(0.494f, 0.372f, 0.498f)
        chosen.forEachIndexed { index, id ->
            val slot = w * sizeFracs[index]
            val cx = w * cxs[index]
            val cy = h * cys[index]
            val bob = kotlin.math.sin((phase + index * 0.22f) * kotlin.math.PI.toFloat() * 2f) * 5f
            Box(
                Modifier
                    .offset(x = cx - slot / 2, y = cy - slot / 2 + bob.dp)
                    .size(slot)
                    .graphicsLayer {
                        rotationZ = kotlin.math.sin((phase + index * 0.3f) * kotlin.math.PI.toFloat() * 2f) * 3f
                    },
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(
                    targetState = id,
                    animationSpec = tween(650),
                    label = "slot$index",
                ) { shown ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.requiredSize(slot * 2.1f), contentAlignment = Alignment.Center) {
                            TrinketImage(shown, size = slot * 2.1f)
                        }
                        val custom = customNames[shown].orEmpty()
                        if (custom.isNotBlank()) {
                            Text(
                                custom,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.TopStart)
                .padding(w * 0.04f)
                .clip(RoundedCornerShape(w * 0.03f))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = w * 0.034f, vertical = h * 0.018f),
        ) {
            Text(
                bannerTitle(banner),
                color = Color(0xFFFBE6D0),
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 22.sp,
            )
            Text(
                tr("${banner.itemCount} безделушек", "${banner.itemCount} trinkets", "${banner.itemCount}個"),
                color = Color(0xFFA58B7A),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(w * 0.04f)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f))
                .padding(horizontal = w * 0.03f, vertical = h * 0.014f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(w * 0.014f),
        ) {
            Icon(SwemoryIcons.Clock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
            Text(
                bannerTimeLabel(banner, month),
                color = palette.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }

        lastPulled?.let { id ->
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(w * 0.036f)
                    .clip(RoundedCornerShape(w * 0.03f))
                    .background(Color.Black.copy(alpha = 0.60f))
                    .padding(horizontal = w * 0.032f, vertical = h * 0.018f),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    tr("БЕЗДЕЛУШКА", "TRINKET", "トリンケット"),
                    color = Color(0xFFA58B7A),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    customNames[id]?.takeIf { it.isNotBlank() } ?: trinketTitle(id),
                    color = Color(0xFFFBE6D0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(rarityColor(Trinkets.rarityOf(id))),
                    )
                    Text(
                        rarityLabel(Trinkets.rarityOf(id)),
                        color = rarityColor(Trinkets.rarityOf(id)),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun bannerTimeLabel(banner: Banner, month: Int): String {
    val today = java.time.LocalDate.now()
    val active = banner.eternal || banner.id == Trinkets.bannerForMonth(month).id
    return when {
        banner.eternal -> tr("весь год", "all year", "通年")
        active -> {
            val last = today.withDayOfMonth(today.lengthOfMonth())
            val days = java.time.temporal.ChronoUnit.DAYS.between(today, last) + 1
            "$days " + tr("д", "d", "日")
        }
        else -> {
            val next = Trinkets.nextMonthFor(banner.id, month) ?: month
            "01 " + monthName(next)
        }
    }
}

@Composable
private fun TasksBook(viewModel: MainViewModel, title: String, onBack: () -> Unit) {
    val palette = LocalSwemory.current
    val lang = LocalLang.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    var period by remember { mutableStateOf(TaskPeriod.DAILY) }
    var message by remember { mutableStateOf<String?>(null) }
    val list = when (period) {
        TaskPeriod.DAILY -> Tasks.daily
        TaskPeriod.WEEKLY -> Tasks.weekly
        TaskPeriod.SPECIAL -> Tasks.special
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(SwemoryIcons.ArrowBack, tr("Назад", "Back", "戻る"), size = 44, onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                color = palette.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 28.sp,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CircleShape)
                .background(palette.surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            listOf(
                TaskPeriod.DAILY to tr("День", "Day", "日"),
                TaskPeriod.WEEKLY to tr("Неделя", "Week", "週"),
                TaskPeriod.SPECIAL to tr("Особые", "Special", "特別"),
            ).forEach { (value, label) ->
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (period == value) palette.accent else Color.Transparent)
                        .clickable { period = value; message = null }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (period == value) palette.onAccent else palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            gridItems(list, key = { it.id }) { task ->
                TaskCoupon(task, tasks, onClaim = {
                    val result = viewModel.claimTask(task.id)
                    if (result.ok) {
                        message = trFor(lang, "Награда получена!", "Reward claimed!", "報酬を受け取りました！")
                    }
                })
            }
            if (message != null) {
                item {
                    Text(message!!, color = palette.accent, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun TaskCoupon(task: TaskDef, state: TaskState, onClaim: () -> Unit) {
    val palette = LocalSwemory.current
    val progress = state.progress(task)
    val done = state.done(task)
    val claimed = state.claimed(task)
    val claimable = done && !claimed
    val stubBg = if (claimable) palette.accent else palette.surfaceHigh
    val stubFg = if (claimable) palette.onAccent else palette.text
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(palette.surface)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Column(
                Modifier
                    .width(92.dp)
                    .fillMaxHeight()
                    .background(stubBg)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    when (task.period) {
                        TaskPeriod.DAILY -> SwemoryIcons.Sun
                        TaskPeriod.WEEKLY -> SwemoryIcons.Calendar
                        TaskPeriod.SPECIAL -> SwemoryIcons.Star
                    },
                    contentDescription = null,
                    tint = stubFg,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.height(6.dp))
                if (task.xp > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(SwemoryIcons.Experience, contentDescription = null, tint = stubFg, modifier = Modifier.size(13.dp))
                        Text("+ ${task.xp}", color = stubFg, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    }
                }
                if (task.coinsCents > 0) {
                    Text(
                        "+ ${coinText(task.coinsCents)}",
                        color = stubFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp)) {
                Text(taskTitle(task), color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 18.sp)
                Text(
                    taskDescription(task),
                    color = palette.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceHigh),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth((progress.toFloat() / task.target.toFloat()).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(palette.accent),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "$progress / ${task.target}",
                            color = palette.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    if (done) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (claimed) tr("Получено", "Claimed", "受取済み") else tr("Забрать", "Claim", "受け取る"),
                            color = if (claimed) palette.muted else palette.onAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (claimed) palette.surfaceHigh else palette.accent)
                                .clickable(enabled = !claimed, onClick = onClaim)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .offset(x = 80.dp, y = (-9).dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(palette.bg),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = 80.dp, y = 9.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(palette.bg),
        )
        Canvas(Modifier.matchParentSize()) {
            val x = 91.dp.toPx()
            drawLine(
                color = palette.bg,
                start = androidx.compose.ui.geometry.Offset(x, 12.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(x, size.height - 12.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
            )
        }
    }
}

@Composable
private fun PhoneBook(
    owned: Set<Int>,
    obtainedAt: Map<Int, Long>,
    customNames: Map<Int, String>,
    onBack: () -> Unit,
) {
    val palette = LocalSwemory.current
    var selected by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(SwemoryIcons.ArrowBack, tr("Назад", "Back", "戻る"), size = 44, onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    tr("Книжка", "Book", "図鑑"),
                    color = palette.text,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 28.sp,
                )
                Text(
                    tr("Собрано ${owned.size} из ${Trinkets.realIds.size}", "Collected ${owned.size} of ${Trinkets.realIds.size}", "${Trinkets.realIds.size}個中${owned.size}個"),
                    color = palette.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            gridItems(Trinkets.all, key = { it.id }) { trinket ->
                val unlocked = trinket.id in owned
                Box(
                    Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surface)
                        .border(
                            1.dp,
                            if (unlocked) rarityColor(trinket.rarity).copy(alpha = 0.5f) else palette.border,
                            RoundedCornerShape(20.dp),
                        )
                        .clickable { selected = trinket.id }
                        .padding(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TrinketImage(trinket.id, size = 76.dp, locked = !unlocked)
                }
            }
        }
    }
    selected?.let { id ->
        TrinketInfoDialog(
            id = id,
            owned = owned,
            obtainedAt = obtainedAt,
            customName = customNames[id].orEmpty(),
            canEdit = false,
            onDismiss = { selected = null },
        )
    }
}

@Composable
private fun monthName(month: Int): String {
    val ru = listOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")
    val en = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val ja = listOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")
    return when (LocalLang.current) {
        AppLang.RU -> ru[month - 1]
        AppLang.EN -> en[month - 1]
        AppLang.JA -> ja[month - 1]
    }
}

@Composable
private fun bannerTitle(banner: Banner): String = when (LocalLang.current) {
    AppLang.RU -> banner.titleRu
    AppLang.EN -> banner.titleEn
    AppLang.JA -> banner.titleJa
}

@Composable
private fun taskTitle(task: TaskDef): String = trFor(LocalLang.current, task.titleRu, task.titleEn, task.titleJa)

@Composable
private fun taskDescription(task: TaskDef): String =
    trFor(LocalLang.current, task.descriptionRu, task.descriptionEn, task.descriptionJa)
