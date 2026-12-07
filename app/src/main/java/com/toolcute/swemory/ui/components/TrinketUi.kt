package com.toolcute.swemory.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toolcute.swemory.data.BoardItem
import com.toolcute.swemory.data.Rarity
import com.toolcute.swemory.data.Tasks
import com.toolcute.swemory.data.TrinketSource
import com.toolcute.swemory.data.Trinkets
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlin.math.roundToInt

@Composable
fun rarityLabel(rarity: Rarity): String = when (rarity) {
    Rarity.COMMON -> tr("Обычная", "Common", "普通")
    Rarity.RARE -> tr("Редкая", "Rare", "レア")
    Rarity.SPECIAL -> tr("Особая", "Special", "特別")
    Rarity.LEGENDARY -> tr("Легендарная", "Legendary", "伝説")
    Rarity.UNIQUE -> tr("Уникальная", "Unique", "ユニーク")
}

fun rarityColor(rarity: Rarity): Color = when (rarity) {
    Rarity.COMMON -> Color(0xFF9AA0A6)
    Rarity.RARE -> Color(0xFF65C77A)
    Rarity.SPECIAL -> Color(0xFF5A9DFF)
    Rarity.LEGENDARY -> Color(0xFFF2C14E)
    Rarity.UNIQUE -> Color(0xFFE8E8E8)
}

@Composable
fun trinketTitle(id: Int): String =
    tr("Безделушка #$id", "Trinket #$id", "トリンケット #$id")

@Composable
fun sourceLabel(source: TrinketSource): String = when (source) {
    is TrinketSource.Banner -> {
        val banner = Trinkets.banner(source.bannerId)
        val title = banner?.let {
            when (LocalLang.current) {
                com.toolcute.swemory.ui.i18n.AppLang.RU -> it.titleRu
                com.toolcute.swemory.ui.i18n.AppLang.EN -> it.titleEn
                com.toolcute.swemory.ui.i18n.AppLang.JA -> it.titleJa
            }
        } ?: source.bannerId
        tr("Баннер «$title»", "Banner «$title»", "バナー「$title」")
    }
    is TrinketSource.Task -> {
        val task = Tasks.get(source.taskId)
        val title = task?.let {
            when (LocalLang.current) {
                com.toolcute.swemory.ui.i18n.AppLang.RU -> it.titleRu
                com.toolcute.swemory.ui.i18n.AppLang.EN -> it.titleEn
                com.toolcute.swemory.ui.i18n.AppLang.JA -> it.titleJa
            }
        } ?: source.taskId
        tr("Задание «$title»", "Task «$title»", "タスク「$title」")
    }
    TrinketSource.Developer -> tr("Нельзя получить", "Cannot be obtained", "入手できません")
    TrinketSource.Moderator -> tr("Нельзя получить", "Cannot be obtained", "入手できません")
}

@Composable
fun TrinketImage(
    id: Int,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    size: Dp = 84.dp,
) {
    AsyncImage(
        model = "file:///android_asset/trinkets/qq$id.png",
        contentDescription = trinketTitle(id),
        contentScale = ContentScale.Fit,
        colorFilter = if (locked) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null,
        modifier = modifier
            .size(size)
            .alpha(if (locked) 0.28f else 1f),
    )
}

@Composable
fun RarityBadge(rarity: Rarity, modifier: Modifier = Modifier) {
    val color = rarityColor(rarity)
    Text(
        rarityLabel(rarity),
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
fun TrinketBoard(
    items: List<BoardItem>,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    showShop: Boolean = false,
    onShop: (() -> Unit)? = null,
    onTap: (Int) -> Unit = {},
    onMove: (Int, Float, Float) -> Unit = { _, _, _ -> },
    onBounds: ((androidx.compose.ui.geometry.Rect) -> Unit)? = null,
    emptyText: String = tr("Пока пусто", "Nothing here yet", "まだ空です"),
) {
    val palette = LocalSwemory.current
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(palette.surfaceHigh.copy(alpha = 0.82f), palette.surface.copy(alpha = 0.74f)),
                ),
            )
            .border(1.2.dp, palette.border.copy(alpha = 0.82f), RoundedCornerShape(32.dp))
            .onGloballyPositioned { onBounds?.invoke(it.boundsInRoot()) },
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val itemSize = if (editable) 116.dp else 104.dp
        val itemSizePx = with(density) { itemSize.toPx() }
        if (items.isEmpty()) {
            Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showShop) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Trinkets.banners.first().items.take(3).forEach { id ->
                            TrinketImage(id, size = 74.dp, modifier = Modifier.alpha(0.12f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    emptyText,
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        items.forEach { item ->
            val baseX = (maxWidth * item.x) - itemSize / 2
            val baseY = (maxHeight * item.y) - itemSize / 2
            var dragX by remember(item.trinketId, item.x, item.y) { mutableStateOf(0f) }
            var dragY by remember(item.trinketId, item.x, item.y) { mutableStateOf(0f) }
            val gesture = if (editable) {
                Modifier.pointerInput(item.trinketId, editable, widthPx, heightPx) {
                    detectDragGesturesAfterLongPress(
                        onDragEnd = {
                            val nx = ((baseX.toPx() + dragX + itemSizePx / 2f) / widthPx)
                                .coerceIn(0.04f, 0.96f)
                            val ny = ((baseY.toPx() + dragY + itemSizePx / 2f) / heightPx)
                                .coerceIn(0.04f, 0.96f)
                            onMove(item.trinketId, nx, ny)
                            dragX = 0f
                            dragY = 0f
                        },
                        onDrag = { change, delta ->
                            change.consume()
                            dragX += delta.x
                            dragY += delta.y
                        },
                    )
                }
            } else {
                Modifier.pointerInput(item.trinketId, editable, widthPx, heightPx) {
                    detectTapGestures { onTap(item.trinketId) }
                }
            }
            Box(
                Modifier
                    .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                    .offset(x = baseX, y = baseY)
                    .size(itemSize)
                    .then(gesture),
                contentAlignment = Alignment.Center,
            ) {
                TrinketImage(item.trinketId, size = itemSize)
                if (editable) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(palette.surface.copy(alpha = 0.9f))
                            .border(1.dp, palette.border, CircleShape)
                            .clickable { onTap(item.trinketId) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SwemoryIcons.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
        if (showShop && onShop != null) {
            IconCircleButton(
                SwemoryIcons.Store,
                tr("Магазин", "Shop", "ショップ"),
                size = 38,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                onClick = onShop,
            )
        }
    }
}

@Composable
fun TrinketInfoDialog(
    id: Int,
    owned: Set<Int>,
    obtainedAt: Map<Int, Long>,
    customName: String = "",
    canEdit: Boolean = false,
    onDismiss: () -> Unit,
    onPlace: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    onRename: ((String) -> Unit)? = null,
) {
    val palette = LocalSwemory.current
    val trinket = Trinkets.get(id)
    var name by remember(id, customName) { mutableStateOf(customName) }
    SwemoryDialog(
        onDismiss = onDismiss,
        title = customName.ifBlank { trinketTitle(id) },
        subtitle = rarityLabel(trinket.rarity),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(rarityColor(trinket.rarity).copy(alpha = 0.12f))
                    .border(1.dp, rarityColor(trinket.rarity).copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) {
                TrinketImage(id, size = 112.dp, locked = id !in owned)
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                RarityBadge(trinket.rarity)
                Spacer(Modifier.height(6.dp))
                Text(sourceLabel(trinket.source), color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                if (id in owned) {
                    val time = obtainedAt[id]
                    if (time != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr("Получена ${formatTrinketDate(time)}", "Obtained ${formatTrinketDate(time)}", "入手 ${formatTrinketDate(time)}"),
                            color = palette.muted,
                            fontSize = 10.sp,
                        )
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("Ещё не получена", "Not obtained yet", "まだ入手していません"),
                        color = palette.muted,
                        fontSize = 10.sp,
                    )
                }
            }
        }
        if (canEdit && id in owned && onRename != null) {
            Spacer(Modifier.height(14.dp))
            Text(tr("Имя безделушки", "Trinket name", "トリンケットの名前"), color = palette.text, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceHigh.copy(alpha = 0.6f))
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                decorationBox = { inner ->
                    Box {
                        if (name.isEmpty()) {
                            Text(tr("Например, Тёплый друг", "For example, Warm friend", "例：あたたかい友達"), color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        inner()
                    }
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        if (canEdit && id in owned && onRename != null) {
            AccentButton(
                text = tr("Сохранить имя", "Save name", "名前を保存"),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onRename(name)
                    onDismiss()
                },
            )
            Spacer(Modifier.height(8.dp))
        }
        if (canEdit && id in owned) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onPlace != null) {
                    AccentButton(
                        text = tr("Разместить на досочке", "Place on board", "ボードに置く"),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onPlace()
                            onDismiss()
                        },
                    )
                }
                if (onRemove != null) {
                    Text(
                        tr("Снять с досочки", "Remove from board", "ボードから外す"),
                        color = palette.accent,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onRemove()
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

private fun formatTrinketDate(time: Long): String =
    java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault()).format(java.util.Date(time))
