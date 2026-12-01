package com.toolcute.swemory.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.toolcute.swemory.ui.formatShortDay
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.memoryPlace
import com.toolcute.swemory.ui.theme.LocalSwemory
import java.io.File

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
                            "${memories.size} воспоминаний · ${formatSize(totalBytes)}",
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    GlassPill(
                        modifier = Modifier.padding(top = 4.dp),
                        onClick = { showHope = true },
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.size(5.dp))
                        Text(
                            "Надежда ${hope.balance}",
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
                            "Случайные кадры",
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
                        "Все воспоминания",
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
                        title = "В пантри пока тихо",
                        body = "Нажмите на камеру внизу и сохраните первый маленький кадр. Он займёт меньше места, чем одно сообщение в мессенджере.",
                        icon = Icons.Rounded.PhotoCamera,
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
            onApply = { first, second, target -> viewModel.applyTwo(first, second, target) },
        )
    }
}

@Composable
private fun Carousel(
    memories: List<MemoryEntity>,
    onOpenPhoto: (Long) -> Unit,
    onOpenCamera: () -> Unit,
) {
    val palette = LocalSwemory.current
    val items: List<MemoryEntity?> = remember(memories) {
        if (memories.isEmpty()) List(3) { null }
        else memories.shuffled().take(8)
    }
    val pagerState = rememberPagerState(pageCount = { items.size })

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 2.dp),
        pageSpacing = 10.dp,
        pageSize = PageSize.Fixed(278.dp),
        modifier = Modifier.fillMaxWidth().height(206.dp),
    ) { page ->
        val memory = items[page]
        if (memory == null) {
            PlaceholderCard(index = page, onClick = onOpenCamera)
        } else {
            CarouselCard(memory = memory, onClick = { onOpenPhoto(memory.id) })
        }
    }
}

@Composable
private fun CarouselCard(memory: MemoryEntity, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    val vibe = Vibes.byId(memory.vibeId)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(palette.surfaceHigh)
            .border(1.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = File(memory.filePath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f),
                    ),
                ),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPill {
                VibeDot(memory.vibeId, 7)
                Spacer(Modifier.size(5.dp))
                Text(
                    vibe.title,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.size(2.dp))
            }
            Spacer(Modifier.weight(1f))
            if (memory.isSpecial) {
                GlassPill {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFF6D7B8),
                        modifier = Modifier.size(11.dp).padding(start = 8.dp),
                    )
                    Text(
                        if (memory.specialMarks > 1) "x2" else "особое",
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
                place ?: "маленькое воспоминание",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun PlaceholderCard(index: Int, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    val gradients = listOf(
        listOf(Color(0xFFB9775B), Color(0xFF4A2A21)),
        listOf(Color(0xFF7E8F6E), Color(0xFF2C3B2A)),
        listOf(Color(0xFF6C7BC2), Color(0xFF23283F)),
    )
    val titles = listOf("Первый кадр", "Тихий вечер", "Где-то рядом")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(gradients[index % gradients.size]))
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .size(170.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.2f), Color.Transparent),
                    ),
                ),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
        ) {
            Text(
                titles[index % titles.size],
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                "нажмите, чтобы снять",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Box(
            modifier = Modifier.align(Alignment.Center).size(52.dp).clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}
