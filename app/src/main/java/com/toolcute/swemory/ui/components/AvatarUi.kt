package com.toolcute.swemory.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.UserProfile
import com.toolcute.swemory.image.AvatarStore
import com.toolcute.swemory.ui.theme.LocalSwemory
import java.io.File

@Composable
fun AvatarImage(
    profile: UserProfile,
    memories: List<MemoryEntity>,
    size: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    val photoPath = remember(profile.avatarPhotoId, memories) {
        profile.avatarPhotoId?.let { id -> memories.firstOrNull { it.id == id }?.filePath }
    }
    val bitmap = remember(profile.avatarPath, photoPath) {
        when {
            photoPath != null -> BitmapFactory.decodeFile(photoPath)
            profile.avatarPath != null -> AvatarStore.load(profile.avatarPath)
            else -> null
        }
    }
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(palette.accent)
            .border(3.dp, palette.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Аватар",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                profile.idWord.take(1),
                color = palette.onAccent,
                fontSize = (size * 0.38f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun PhotoChooserDialog(
    memories: List<MemoryEntity>,
    onDismiss: () -> Unit,
    onSelect: (MemoryEntity) -> Unit,
) {
    val palette = LocalSwemory.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Выберите фото", color = palette.text, style = MaterialTheme.typography.headlineSmall)
                    Text("Оно станет вашим аватаром", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                IconCircleButton(Icons.Rounded.Close, "Закрыть", onClick = onDismiss)
            }
            if (memories.isEmpty()) {
                EmptyState(
                    title = "Пока нет фото",
                    body = "Сначала снимите маленькое воспоминание, а потом вернитесь сюда.",
                    icon = Icons.Rounded.Edit,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(memories, key = { it.id }) { memory ->
                        MemoryTile(
                            memory = memory,
                            onClick = { onSelect(memory) },
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            corner = 12,
                        )
                    }
                }
            }
        }
    }
}

private val pixelPalette = listOf(
    Color(0xFFF6E6D8),
    Color(0xFFF2B392),
    Color(0xFFC9835E),
    Color(0xFF7A4B34),
    Color(0xFF3A2519),
    Color(0xFF2A1A12),
    Color(0xFF9BC48A),
    Color(0xFFE0B36A),
    Color(0xFF6C7BC2),
    Color(0xFFB8A1D8),
    Color(0xFFE0A0A0),
    Color(0xFF8FD0C0),
)

@Composable
fun PixelEditorDialog(
    initial: IntArray,
    onDismiss: () -> Unit,
    onSave: (IntArray) -> Unit,
) {
    val palette = LocalSwemory.current
    var pixels by remember { mutableStateOf(initial.copyOf()) }
    var selectedColor by remember { mutableIntStateOf(0xFFC9835E.toInt()) }
    var eraser by remember { mutableStateOf(false) }
    val grid = AvatarStore.GRID

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(palette.surface)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Пиксельный аватар", color = palette.text, style = MaterialTheme.typography.titleLarge)
                        Text("16 × 16 · рисуйте пальцем", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconCircleButton(Icons.Rounded.Close, "Закрыть", size = 34, onClick = onDismiss)
                }
                Spacer(Modifier.height(14.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A120E))
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .pointerInput(selectedColor, eraser) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                fun paint(position: Offset) {
                                    val cell = size.width / grid.toFloat()
                                    val x = (position.x / cell).toInt().coerceIn(0, grid - 1)
                                    val y = (position.y / cell).toInt().coerceIn(0, grid - 1)
                                    val updated = pixels.copyOf()
                                    updated[y * grid + x] = if (eraser) 0 else selectedColor
                                    pixels = updated
                                }
                                paint(down.position)
                                down.consume()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    paint(change.position)
                                    change.consume()
                                }
                            }
                        },
                ) {
                    val cell = size.width / grid
                    for (y in 0 until grid) {
                        for (x in 0 until grid) {
                            val color = pixels[y * grid + x]
                            if (color == 0) {
                                val checker = if ((x + y) % 2 == 0) Color(0xFF241A15) else Color(0xFF1A120E)
                                drawRect(
                                    color = checker,
                                    topLeft = Offset(x * cell, y * cell),
                                    size = Size(cell, cell),
                                )
                            } else {
                                drawRect(
                                    color = Color(color),
                                    topLeft = Offset(x * cell, y * cell),
                                    size = Size(cell + 0.5f, cell + 0.5f),
                                )
                            }
                        }
                    }
                    for (i in 0..grid) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(i * cell, 0f),
                            end = Offset(i * cell, size.height),
                            strokeWidth = 1f,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(0f, i * cell),
                            end = Offset(size.width, i * cell),
                            strokeWidth = 1f,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    pixelPalette.take(6).forEach { color ->
                        ColorSwatch(
                            color = color,
                            selected = !eraser && selectedColor == color.toArgb(),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedColor = color.toArgb()
                                eraser = false
                            },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    pixelPalette.drop(6).forEach { color ->
                        ColorSwatch(
                            color = color,
                            selected = !eraser && selectedColor == color.toArgb(),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedColor = color.toArgb()
                                eraser = false
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (eraser) palette.accent else palette.surfaceHigh)
                            .clickable { eraser = !eraser }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Ластик",
                            color = if (eraser) palette.onAccent else palette.text,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceHigh)
                            .clickable {
                                pixels = AvatarStore.blank()
                                eraser = false
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.muted, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Очистить", color = palette.text, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentButton(
                        text = "Сохранить",
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Edit,
                        onClick = { onSave(pixels) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(color)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) palette.text else palette.border.copy(alpha = 0.4f),
                CircleShape,
            )
            .clickable(onClick = onClick),
    )
}
