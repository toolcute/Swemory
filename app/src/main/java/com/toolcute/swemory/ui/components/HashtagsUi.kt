package com.toolcute.swemory.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.toolcute.swemory.data.Hashtags
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TagChipsRow(
    tags: List<String>,
    canAdd: Boolean,
    onTag: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: ((String) -> Unit)? = null,
    removable: (String) -> Boolean = { true },
) {
    val palette = LocalSwemory.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.forEach { tag ->
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(palette.surfaceHigh.copy(alpha = 0.5f))
                    .combinedClickable(
                        onClick = { onTag(tag) },
                        onLongClick = if (canAdd && onRemove != null && removable(tag)) {
                            { onRemove(tag) }
                        } else {
                            null
                        },
                    )
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    Hashtags.display(tag),
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (canAdd) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh.copy(alpha = 0.5f))
                    .combinedClickable(onClick = onAdd, onLongClick = null),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TagAddDialog(onDismiss: () -> Unit, onAdd: (String) -> Boolean) {
    val palette = LocalSwemory.current
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    SwemoryDialog(
        onDismiss = onDismiss,
        title = tr("Новый хештег", "New hashtag", "新しいハッシュタグ"),
        subtitle = tr("Одно слово, цифры или _", "One word, numbers or _", "単語・数字・_"),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceHigh.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("#", color = palette.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            BasicTextField(
                value = value,
                onValueChange = {
                    if (it.length <= 24) {
                        value = it
                        error = false
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (!onAdd(value)) error = true else onDismiss()
                }),
                modifier = Modifier.weight(1f),
            )
        }
        if (error) {
            Spacer(Modifier.height(6.dp))
            Text(
                tr("Такой тег нельзя добавить", "This tag cannot be added", "このタグは追加できません"),
                color = palette.accent,
                fontSize = 10.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        AccentButton(
            tr("Добавить", "Add", "追加"),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (!onAdd(value)) error = true else onDismiss()
            },
        )
    }
}

data class TagSpot(
    val tag: String,
    val count: Int,
    val image: String,
    val latestAt: Long,
)

@Composable
fun TagCarousel(
    spots: List<TagSpot>,
    onTag: (String) -> Unit,
) {
    val palette = LocalSwemory.current
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(spots, key = { it.tag }) { spot ->
            Column(
                Modifier.width(74.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceHigh)
                        .border(2.dp, palette.accent.copy(alpha = 0.65f), CircleShape)
                        .clickable { onTag(spot.tag) },
                ) {
                    AsyncImage(
                        model = spot.image,
                        contentDescription = Hashtags.display(spot.tag),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.2f)),
                                ),
                            ),
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    Hashtags.display(spot.tag),
                    color = palette.text,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TagSearchPanel(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    rotatingTag: String?,
    onRotatingTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surface.copy(alpha = 0.96f))
            .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("#", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(7.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                tr("Искать #тег", "Search a #tag", "#タグを検索"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        inner()
                    }
                },
            )
            if (value.isNotEmpty()) {
                Icon(
                    SwemoryIcons.Close,
                    contentDescription = tr("Очистить", "Clear", "クリア"),
                    tint = palette.muted,
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onValueChange(""); onSubmit() },
                )
            }
        }
        if (rotatingTag != null) {
            AnimatedContent(
                targetState = rotatingTag,
                transitionSpec = {
                    (
                        fadeIn(tween(480)) +
                            slideInVertically(tween(480)) { height -> height / 5 } +
                            scaleIn(tween(480), initialScale = 0.92f)
                        ).togetherWith(
                        fadeOut(tween(400)) +
                            slideOutVertically(tween(480)) { height -> -height / 5 } +
                            scaleOut(tween(480), targetScale = 0.92f)
                        ).using(SizeTransform(clip = false) { _, _ -> tween(360) })
                },
                contentAlignment = Alignment.Center,
                label = "rotatingTag",
            ) { tag ->
                Text(
                    Hashtags.display(tag),
                    color = palette.onAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable { onRotatingTag(tag) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
fun TagTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceHigh.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("#", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(7.dp))
        Text(
            text,
            color = palette.text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            SwemoryIcons.Search,
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier.size(16.dp),
        )
    }
}
