package com.toolcute.swemory.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.EmptyState
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.HopeDialog
import com.toolcute.swemory.ui.components.MemoryTile
import com.toolcute.swemory.ui.components.VibeChip
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.i18n.memoriesText
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.formatShortDay
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.memoryPlace
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

@Composable
fun PantryScreen(
    viewModel: MainViewModel,
    onOpenPhoto: (Long) -> Unit,
    onOpenCamera: () -> Unit,
) {
    val palette = LocalSwemory.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val hope by viewModel.hope.collectAsStateWithLifecycle()
    var showHope by remember { mutableStateOf(false) }

    val totalBytes = memories.sumOf { it.sizeBytes }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 140.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "SWEET MEMORY",
                            color = palette.accent,
                            fontSize = 9.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Memory Pantry",
                            color = palette.text,
                            style = MaterialTheme.typography.displayLarge,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "${memoriesText(memories.size)} · ${formatSize(totalBytes)}",
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    GlassPill(
                        modifier = Modifier.padding(top = 4.dp),
                        onClick = { showHope = true },
                    ) {
                        Icon(
                            SwemoryIcons.Hope,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.size(5.dp))
                        Text(
                            "${hope.balance}",
                            color = palette.text,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            tr("Случайные кадры", "Random shots", "ランダム写真"),
                            color = palette.text,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${memories.size.coerceAtMost(8)} из пантри",
                            color = palette.muted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Carousel(
                        memories = memories,
                        onOpenPhoto = onOpenPhoto,
                        onOpenCamera = onOpenCamera,
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tr("Все воспоминания", "All memories", "すべての思い出"),
                        color = palette.text,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${memories.size}",
                        color = palette.muted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            if (memories.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = tr("В пантри пока тихо", "Pantry is quiet", "パントリーは静かです"),
                        body = "Нажмите на камеру внизу и сохраните первый маленький кадр. Он займёт меньше места, чем одно сообщение в мессенджере.",
                        icon = SwemoryIcons.Camera,
                    )
                }
            } else {
                items(memories, key = { it.id }) { memory ->
                    MemoryTile(
                        memory = memory,
                        onClick = { onOpenPhoto(memory.id) },
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        corner = 10,
                    )
                }
            }
        }
    }

    if (showHope) {
        HopeDialog(
            memories = memories,
            hope = hope,
            onDismiss = { showHope = false },
            onAssign = { id -> viewModel.assignHope(id) },
            onExchange = { first, second -> viewModel.exchangeTwo(first, second) },
        )
    }
}

@Composable
private fun Carousel(
    memories: List<MemoryEntity>,
    onOpenPhoto: (Long) -> Unit,
    onOpenCamera: () -> Unit,
) {
    if (memories.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(214.dp)) {
            PlaceholderCard(onClick = onOpenCamera)
        }
    } else {
        MorphCarousel(
            memories = memories,
            onOpenPhoto = onOpenPhoto,
            onOpenCamera = onOpenCamera,
        )
    }
}

/**
 * A little photo dissolve instead of a plain swipe. The current frame and the
 * next frame are stacked, then one melts into the other while the card keeps
 * its place. Drag, tap the side peek or simply wait for the slow auto-morph.
 */
@Composable
private fun MorphCarousel(
    memories: List<MemoryEntity>,
    onOpenPhoto: (Long) -> Unit,
    onOpenCamera: () -> Unit,
) {
    val palette = LocalSwemory.current
    val items = remember(memories) { memories.shuffled().take(12) }
    var page by remember(items) { mutableIntStateOf(0) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    var idleKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val current = items[page % items.size]
    val direction = if (dragOffset <= 0f) 1 else -1
    val other = items[((page + direction) % items.size + items.size) % items.size]
    val progress = (abs(dragOffset) / width).coerceIn(0f, 1f)

    fun settle(target: Float) {
        scope.launch {
            val animation = Animatable(dragOffset)
            animation.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) {
                dragOffset = value
            }
            if (target != 0f) {
                val step = if (target < 0f) 1 else -1
                page = ((page + step) % items.size + items.size) % items.size
                dragOffset = 0f
            }
        }
    }

    LaunchedEffect(page, idleKey, dragging, items.size, width) {
        if (items.size <= 1 || dragging) return@LaunchedEffect
        delay(6_500)
        val animation = Animatable(0f)
        animation.animateTo(
            targetValue = 1f,
            animationSpec = tween(1_600, easing = FastOutSlowInEasing),
        ) {
            dragOffset = -value * width
        }
        page = (page + 1) % items.size
        dragOffset = 0f
        idleKey++
    }

    Box(Modifier.fillMaxWidth().height(218.dp)) {
        if (items.size > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(50.dp)
                    .fillMaxHeight(0.86f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.surfaceHigh)
                    .clickable {
                        idleKey++
                        settle(-width)
                    },
            ) {
                AsyncImage(
                    model = File(items[(page + 1) % items.size].filePath),
                    contentDescription = tr("Следующее воспоминание", "Next memory", "次の思い出"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
            }
        }

        val dragState = rememberDraggableState { delta ->
            if (items.size > 1) {
                dragOffset = (dragOffset + delta).coerceIn(-width * 1.05f, width * 1.05f)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .padding(end = 38.dp)
                .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                .clip(RoundedCornerShape(27.dp))
                .background(palette.surfaceHigh)
                .border(1.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(27.dp))
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        dragging = true
                        idleKey++
                    },
                    onDragStopped = { velocity ->
                        dragging = false
                        idleKey++
                        val threshold = width * 0.2f
                        val target = when {
                            dragOffset < -threshold || velocity < -650f -> -width
                            dragOffset > threshold || velocity > 650f -> width
                            else -> 0f
                        }
                        settle(target)
                    },
                )
                .clickable { onOpenPhoto(current.id) },
        ) {
            PhotoLayer(
                memory = current,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = 1f - progress
                        translationX = dragOffset * 0.1f
                        scaleX = 1f - progress * 0.035f
                        scaleY = 1f - progress * 0.035f
                    },
            )
            if (items.size > 1) {
                PhotoLayer(
                    memory = other,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = progress
                            translationX = if (direction > 0) {
                                (1f - progress) * width * 0.08f
                            } else {
                                -(1f - progress) * width * 0.08f
                            }
                            scaleX = 1.04f - progress * 0.04f
                            scaleY = 1.04f - progress * 0.04f
                        },
                )
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.52f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.74f),
                        ),
                    ),
            )
            CarouselMeta(
                memory = current,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = (1f - progress * 2f).coerceIn(0f, 1f)
                        translationY = -progress * 14f
                    },
            )
            if (items.size > 1) {
                CarouselMeta(
                    memory = other,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = ((progress - 0.45f) * 2f).coerceIn(0f, 1f)
                            translationY = (1f - progress) * 14f
                        },
                )
            }
        }
    }
}

@Composable
private fun PhotoLayer(memory: MemoryEntity, modifier: Modifier = Modifier) {
    AsyncImage(
        model = File(memory.filePath),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
private fun CarouselMeta(memory: MemoryEntity, modifier: Modifier = Modifier) {
    val vibe = Vibes.byId(memory.vibeId)
    Box(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPill {
                VibeDot(memory.vibeId, 16)
                Spacer(Modifier.size(5.dp))
                Text(
                    vibe.title,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.weight(1f))
            if (memory.isSpecial) {
                GlassPill {
                    Icon(
                        SwemoryIcons.Sparkle,
                        contentDescription = null,
                        tint = Color(0xFFF6D7B8),
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        tr("особое", "special", "特別"),
                        color = Color(0xFFF6D7B8),
                        fontSize = 9.sp,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(15.dp),
        ) {
            Text(
                formatShortDay(memory.createdAt),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            val place = memoryPlace(memory.city, memory.country)
            Text(
                place ?: tr("маленькое воспоминание", "a small memory", "小さな思い出"),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun PlaceholderCard(onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(27.dp))
            .background(palette.surfaceHigh)
            .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(27.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
        ) {
            Text(
                tr("Первый кадр", "First shot", "最初の一枚"),
                color = palette.text,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                tr("нажмите, чтобы снять", "tap to capture", "タップして撮影"),
                color = palette.muted,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(58.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SwemoryIcons.Camera,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
