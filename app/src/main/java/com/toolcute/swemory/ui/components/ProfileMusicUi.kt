package com.toolcute.swemory.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.toolcute.swemory.data.social.MusicCatalog
import com.toolcute.swemory.data.social.ProfileMusic
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.launch

@Composable
fun VinylDisc(
    size: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Canvas(modifier.size(size.dp)) {
        val radius = this.size.minDimension / 2f
        drawCircle(Color(0xFF171312), radius)
        drawCircle(Color(0xFF2B2422), radius, style = Stroke(width = radius * 0.035f))
        for (i in 1..4) {
            drawCircle(
                Color.White.copy(alpha = 0.045f),
                radius * (0.92f - i * 0.11f),
                style = Stroke(width = radius * 0.018f),
            )
        }
        drawCircle(palette.accent, radius * 0.34f)
        drawCircle(Color(0xFF171312), radius * 0.075f)
        drawLine(
            Color.White.copy(alpha = 0.16f),
            start = Offset(radius * 0.72f, radius * 0.3f),
            end = Offset(radius * 1.28f, radius * 0.9f),
            strokeWidth = radius * 0.045f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ProfileMusicCard(
    music: ProfileMusic?,
    canEdit: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (music == null && !canEdit) return
    val palette = LocalSwemory.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playing by remember(music?.url) { mutableStateOf(false) }
    var prepared by remember(music?.url) { mutableStateOf(false) }
    var loading by remember(music?.url) { mutableStateOf(false) }
    val player = remember(music?.url) { MediaPlayer() }

    DisposableEffect(music?.url) {
        onDispose {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    fun startPlayback(url: String) {
        try {
            player.reset()
            player.setAudioStreamType(android.media.AudioManager.STREAM_MUSIC)
            val headers = when {
                url.contains("ccmixter.org", ignoreCase = true) -> mapOf(
                    "User-Agent" to "Swemory/1.9 (Android)",
                    "Referer" to "https://ccmixter.org/",
                )
                url.contains("dzcdn.net", ignoreCase = true) -> mapOf(
                    "User-Agent" to "Swemory/1.9 (Android)",
                    "Referer" to "https://www.deezer.com/",
                )
                else -> mapOf("User-Agent" to "Swemory/1.9 (Android)")
            }
            player.setDataSource(context, Uri.parse(url), headers)
            player.setOnPreparedListener {
                loading = false
                prepared = true
                it.start()
                playing = true
            }
            player.setOnCompletionListener {
                playing = false
                runCatching { it.seekTo(0) }
            }
            player.setOnErrorListener { _, _, _ ->
                loading = false
                playing = false
                prepared = false
                Toast.makeText(context, "Не удалось включить трек", Toast.LENGTH_SHORT).show()
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            loading = false
            playing = false
            Toast.makeText(context, "Не удалось включить трек", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggle() {
        val track = music ?: return
        if (playing) {
            player.pause()
            playing = false
            return
        }
        if (prepared) {
            player.seekTo(0)
            player.start()
            playing = true
            return
        }
        loading = true
        scope.launch {
            val url = runCatching { MusicCatalog.resolvePlaybackUrl(track) }.getOrDefault(track.url)
            if (url.isBlank()) {
                loading = false
                Toast.makeText(context, "У этого трека нет ссылки", Toast.LENGTH_SHORT).show()
            } else {
                startPlayback(url)
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surfaceHigh.copy(alpha = 0.45f))
            .border(1.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier,
            ) {
                if (!music?.artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = music?.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.dp, palette.border, CircleShape),
                    )
                } else {
                    VinylDisc(44)
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(
                Modifier.weight(1f),
            ) {
                Text(
                    music?.title ?: tr("Добавить музыку", "Add music", "音楽を追加"),
                    color = palette.text,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    music?.let { track ->
                        val suffix = when (track.source) {
                            "deezer", "itunes" -> " · 30 сек"
                            else -> ""
                        }
                        track.artist + suffix
                    } ?: tr("Трек из открытой библиотеки", "A track from the open library", "オープンライブラリの曲"),
                    color = palette.muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canEdit) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        SwemoryIcons.Edit,
                        contentDescription = tr("Сменить трек", "Change track", "曲を変更"),
                        tint = palette.muted,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            if (music != null) {
                Equalizer(playing)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable { toggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = palette.onAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            if (playing) SwemoryIcons.Pause else SwemoryIcons.Play,
                            contentDescription = if (playing) tr("Пауза", "Pause", "一時停止") else tr("Слушать", "Play", "再生"),
                            tint = palette.onAccent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            } else {
                Icon(
                    SwemoryIcons.Plus,
                    contentDescription = tr("Выбрать трек", "Choose a track", "曲を選ぶ"),
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun Equalizer(playing: Boolean) {
    val palette = LocalSwemory.current
    val transition = rememberInfiniteTransition(label = "eq")
    val values = (0 until 4).map { index ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(340 + index * 90),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "eq$index",
        )
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        values.forEachIndexed { index, value ->
            val height = if (playing) (5 + value.value * 13).dp else 6.dp
            Box(
                Modifier
                    .width(3.dp)
                    .height(height)
                    .clip(CircleShape)
                    .background(if (playing) palette.accent else palette.muted.copy(alpha = 0.35f)),
            )
        }
    }
}

@Composable
fun ProfileMusicPickerDialog(
    current: ProfileMusic?,
    onDismiss: () -> Unit,
    onSearch: suspend (String) -> List<ProfileMusic>,
    onSelect: suspend (ProfileMusic) -> Unit,
    onClear: suspend () -> Unit,
) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ProfileMusic>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun runSearch(text: String) {
        loading = true
        error = null
        scope.launch {
            runCatching { onSearch(text) }
                .onSuccess { results = it }
                .onFailure { error = "Библиотека не ответила. Попробуй ещё раз." }
            loading = false
        }
    }

    LaunchedEffect(Unit) { runSearch(query) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconCircleButton(SwemoryIcons.ArrowBack, "Назад", onClick = onDismiss)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Музыка профиля", color = palette.text, style = MaterialTheme.typography.displayMedium)
                    Text(
                        "Поиск по открытым муз-библиотекам",
                        color = palette.muted,
                        fontSize = 10.sp,
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceHigh.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SwemoryIcons.Search, contentDescription = null, tint = palette.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it.take(60) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runSearch(query) }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text("Найти трек или исполнителя", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                            }
                            inner()
                        }
                    },
                )
                Text(
                    "Найти",
                    color = palette.accent,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { runSearch(query) }.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                )
            }

            if (current != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Убрать музыку из профиля",
                    color = Color(0xFFE08B7A),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !saving) {
                            saving = true
                            scope.launch {
                                runCatching { onClear() }
                                    .onSuccess { onDismiss() }
                                    .onFailure { Toast.makeText(context, "Не удалось убрать трек", Toast.LENGTH_SHORT).show() }
                                saving = false
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                if (query.isBlank()) "Популярное в СНГ" else "Результаты поиска",
                color = palette.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
            if (loading) {
                Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                }
            } else if (error != null) {
                EmptyState("Нет связи", error!!, icon = SwemoryIcons.Globe)
            } else if (results.isEmpty()) {
                EmptyState("Ничего не нашлось", "Попробуй другое слово", icon = SwemoryIcons.Search)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(results, key = { it.id }) { track ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (track.id == current?.id) palette.accent.copy(alpha = 0.14f)
                                    else palette.surfaceHigh.copy(alpha = 0.38f),
                                )
                                .clickable(enabled = !saving) {
                                    saving = true
                                    scope.launch {
                                        runCatching { onSelect(track) }
                                            .onSuccess { onDismiss() }
                                            .onFailure {
                                                Toast.makeText(context, "Не удалось сохранить трек", Toast.LENGTH_SHORT).show()
                                            }
                                        saving = false
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!track.artworkUrl.isBlank()) {
                                AsyncImage(
                                    model = track.artworkUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, palette.border, CircleShape),
                                )
                            } else {
                                VinylDisc(38)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    color = palette.text,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    track.artist + if (track.duration.isNotBlank()) " · ${track.duration}" else "",
                                    color = palette.muted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val source = when (track.source) {
                                    "deezer" -> "Deezer · 30-сек превью"
                                    "itunes" -> "Apple Music · 30-сек превью"
                                    else -> track.license.ifBlank { "ccMixter · Creative Commons" }
                                }
                                Text(source, color = palette.muted, fontSize = 8.sp, maxLines = 1)
                            }
                            if (track.id == current?.id) {
                                Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        BetaOverlay()
        }
    }
}
