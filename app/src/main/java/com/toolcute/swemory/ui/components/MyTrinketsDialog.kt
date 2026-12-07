package com.toolcute.swemory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.data.Trinkets
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun MyTrinketsDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpenShop: () -> Unit,
) {
    val palette = LocalSwemory.current
    val trinkets by viewModel.trinkets.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<Int?>(null) }
    var draggingId by remember { mutableStateOf<Int?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var boardBounds by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current
    val owned = trinkets.ownedList

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("Мои безделушки!!", "My trinkets!!", "私のトリンケット!!"),
                                color = palette.text,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                tr("Собрано ${owned.size} из ${Trinkets.realIds.size}", "Collected ${owned.size} of ${Trinkets.realIds.size}", "${Trinkets.realIds.size}個中${owned.size}個"),
                                color = palette.muted,
                                fontSize = 10.sp,
                            )
                        }
                        IconCircleButton(SwemoryIcons.Close, tr("Закрыть", "Close", "閉じる")) { onDismiss() }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TrinketBoard(
                        items = trinkets.board,
                        editable = true,
                        onTap = { selected = it },
                        onMove = { id, x, y -> viewModel.finishBoardDrag(id, x, y) },
                        onBounds = { boardBounds = it },
                        emptyText = tr(
                            "Удерживай безделушку и перетаскивай сюда",
                            "Hold a trinket and drag it here",
                            "トリンケットを長押ししてここへドラッグ",
                        ),
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(top = 8.dp)) {
                        Text(tr("Коллекция", "Collection", "コレクション"), color = palette.text, style = MaterialTheme.typography.titleLarge)
                        Text(
                            tr(
                                "Короткое нажатие - информация и имя. Удержание - перетаскивание.",
                                "Tap for info and a name. Hold to drag.",
                                "タップで情報と名前。長押しでドラッグ。",
                            ),
                            color = palette.muted,
                            fontSize = 10.sp,
                        )
                    }
                }
                if (owned.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            tr(
                                "Пока пусто. Выбей первую безделушку в Деньговыжималке или выполни задание.",
                                "Nothing yet. Pull your first trinket in the money squeezer or finish a task.",
                                "まだ空です。マネースクイーザーで引くか、タスクを完了しよう。",
                            ),
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    items(owned, key = { it }) { id ->
                        var itemOrigin by remember(id) { mutableStateOf(Offset.Zero) }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.surface)
                                .onGloballyPositioned { itemOrigin = it.positionInRoot() }
                                .clickable { selected = id }
                                .pointerInput(id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { local ->
                                            draggingId = id
                                            dragPosition = itemOrigin + local
                                        },
                                        onDrag = { change, delta ->
                                            change.consume()
                                            dragPosition += delta
                                        },
                                        onDragEnd = {
                                            if (boardBounds.contains(dragPosition)) {
                                                val nx = ((dragPosition.x - boardBounds.left) / boardBounds.width)
                                                    .coerceIn(0.04f, 0.96f)
                                                val ny = ((dragPosition.y - boardBounds.top) / boardBounds.height)
                                                    .coerceIn(0.04f, 0.96f)
                                                viewModel.placeOnBoard(id, nx, ny)
                                            }
                                            draggingId = null
                                        },
                                        onDragCancel = { draggingId = null },
                                    )
                                }
                                .padding(5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TrinketImage(id, size = 92.dp)
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 28.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenShop)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(SwemoryIcons.Store, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr("Отправиться в магазин", "Go to the shop", "ショップへ行く"),
                            color = palette.accent,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text("→", color = palette.accent, fontSize = 18.sp)
                    }
                }
            }
            draggingId?.let { id ->
                val half = with(density) { 55.dp.toPx() }
                TrinketImage(
                    id,
                    size = 110.dp,
                    modifier = Modifier.offset {
                        IntOffset(
                            (dragPosition.x - half).roundToInt(),
                            (dragPosition.y - half).roundToInt(),
                        )
                    },
                )
            }
            BetaOverlay()
        }
    }

    selected?.let { id ->
        val onBoard = trinkets.board.any { it.trinketId == id }
        TrinketInfoDialog(
            id = id,
            owned = trinkets.owned,
            obtainedAt = trinkets.obtainedAt,
            customName = trinkets.customNames[id].orEmpty(),
            canEdit = true,
            onDismiss = { selected = null },
            onPlace = if (!onBoard) {
                {
                    viewModel.placeOnBoard(id, 0.2f + Random.nextFloat() * 0.6f, 0.2f + Random.nextFloat() * 0.6f)
                }
            } else null,
            onRemove = if (onBoard) {
                { viewModel.removeBoardItem(id) }
            } else null,
            onRename = { name -> viewModel.renameTrinket(id, name) },
        )
    }
}
