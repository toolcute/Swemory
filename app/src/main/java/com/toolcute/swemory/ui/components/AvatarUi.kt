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
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import java.io.File

@Composable
fun AvatarImage(
    profile: UserProfile,
    memories: List<MemoryEntity>,
    size: Int,
    modifier: Modifier = Modifier,
    remoteUrl: String? = null,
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
        } else if (!remoteUrl.isNullOrBlank()) {
            coil.compose.AsyncImage(
                model = remoteUrl,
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
    title: String = "Выберите фото",
    subtitle: String = "Оно станет вашим аватаром",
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
                    Text(title, color = palette.text, style = MaterialTheme.typography.headlineSmall)
                    Text(subtitle, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                IconCircleButton(SwemoryIcons.Close, "Закрыть", onClick = onDismiss)
            }
            if (memories.isEmpty()) {
                EmptyState(
                    title = "Пока нет фото",
                    body = "Сначала снимите маленькое воспоминание, а потом вернитесь сюда.",
                    icon = SwemoryIcons.Pantry,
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
