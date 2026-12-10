package com.toolcute.swemory.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.Hashtags
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.data.social.PostDetail
import com.toolcute.swemory.data.social.PublicProfile
import com.toolcute.swemory.data.social.SocialComment
import com.toolcute.swemory.data.social.SocialPost
import com.toolcute.swemory.data.social.SocialUser
import com.toolcute.swemory.data.social.TranslationService
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.formatShortDay
import com.toolcute.swemory.ui.i18n.AppLang
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.localeFor
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.i18n.vibeNameFor
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Composable
fun RoleBadge(user: SocialUser, size: Dp = 15.dp) {
    val hasOldBadge = user.verified || user.isStaff || user.isStar
    if (!hasOldBadge && !user.likes500) return
    val palette = LocalSwemory.current
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(if (user.isStar) 5000 else 3000)
            expanded = false
        }
    }
    val likesOnly = !hasOldBadge && user.likes500
    val roleText = if (likesOnly) {
        tr("500 лайков", "500 likes", "500いいね")
    } else when (user.role) {
        "admin" -> tr("Разработчик", "Developer", "開発者")
        "moderator" -> tr("Модератор", "Moderator", "モデレーター")
        "star" -> tr("Со звёздочкой!", "With a star!", "スター付き！")
        else -> tr("Проверен", "Verified", "認証済み")
    }
    val background = when {
        user.isAdmin -> palette.accent
        likesOnly -> palette.accent.copy(alpha = 0.16f)
        user.isStar -> palette.surfaceHigh
        else -> palette.accentSoft
    }
    val foreground = when {
        user.isAdmin -> palette.onAccent
        likesOnly -> palette.accent
        else -> palette.text
    }
    val iconSize by animateDpAsState(
        targetValue = if (expanded) size * 1.22f else size,
        label = "roleIcon",
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .border(
                1.dp,
                if (likesOnly) palette.accent.copy(alpha = 0.45f)
                else if (user.isStar) palette.accent.copy(alpha = 0.28f)
                else Color.Transparent,
                CircleShape,
            )
            .clickable { expanded = !expanded }
            .animateContentSize()
            .padding(
                horizontal = if (expanded) 7.dp else 2.dp,
                vertical = if (expanded) 3.dp else 1.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
            if (likesOnly) {
                Icon(
                    SwemoryIcons.Heart,
                    contentDescription = roleText,
                    tint = palette.accent,
                    modifier = Modifier.size(iconSize * 0.72f),
                )
            } else if (user.isStar) {
                SoftStar(color = palette.accent, modifier = Modifier.size(iconSize * 0.68f))
            } else {
                Icon(
                    SwemoryIcons.Check,
                    contentDescription = roleText,
                    tint = foreground,
                    modifier = Modifier.size(iconSize * 0.62f),
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(5.dp))
                Text(
                    roleText,
                    color = foreground,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun SoftStar(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.52f
        val outer = w * 0.46f
        val inner = w * 0.2f
        val path = Path()
        for (i in 0 until 10) {
            val angle = (-90.0 + i * 36.0) * Math.PI / 180.0
            val radius = if (i % 2 == 0) outer else inner
            val x = (cx + radius * kotlin.math.cos(angle)).toFloat()
            val y = (cy + radius * kotlin.math.sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color)
        drawPath(
            path,
            color,
            style = Stroke(
                width = w * 0.14f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun SocialName(user: SocialUser, modifier: Modifier = Modifier, showAt: Boolean = true) {
    val palette = LocalSwemory.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (showAt) "@${user.id}" else user.id,
            color = palette.text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(4.dp))
        RoleBadge(user)
    }
}

@Composable
fun SocialAvatar(user: SocialUser, size: Dp, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.accentSoft)
            .border(1.dp, palette.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!user.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = user.avatarUrl,
                contentDescription = user.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                user.name.take(1).ifBlank { "S" },
                color = palette.text,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp,
            )
        }
    }
}

@Composable
fun ReactionButton(
    kind: String,
    selected: Boolean,
    count: Int,
    enabled: Boolean,
    showCount: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    val tint = if (selected) palette.accent else palette.muted
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReactionGlyph(kind = kind, color = tint, modifier = Modifier.size(19.dp))
        if (showCount && count > 0) {
            Spacer(Modifier.width(3.dp))
            Text(count.toString(), color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ReactionGlyph(kind: String, color: Color, modifier: Modifier = Modifier) {
    val background = LocalSwemory.current.surface
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val heart = Path().apply {
            moveTo(w * 0.5f, h * 0.91f)
            cubicTo(w * 0.43f, h * 0.84f, w * 0.07f, h * 0.60f, w * 0.06f, h * 0.31f)
            cubicTo(w * 0.05f, h * 0.13f, w * 0.19f, h * 0.05f, w * 0.32f, h * 0.06f)
            cubicTo(w * 0.41f, h * 0.07f, w * 0.47f, h * 0.13f, w * 0.5f, h * 0.20f)
            cubicTo(w * 0.53f, h * 0.13f, w * 0.59f, h * 0.07f, w * 0.68f, h * 0.06f)
            cubicTo(w * 0.81f, h * 0.05f, w * 0.95f, h * 0.13f, w * 0.94f, h * 0.31f)
            cubicTo(w * 0.93f, h * 0.60f, w * 0.57f, h * 0.84f, w * 0.5f, h * 0.91f)
            close()
        }
        if (kind == "broken" || kind == "dislike") {
            drawPath(heart, color)
            val crack = Path().apply {
                moveTo(w * 0.5f, h * 0.17f)
                lineTo(w * 0.41f, h * 0.4f)
                lineTo(w * 0.58f, h * 0.52f)
                lineTo(w * 0.45f, h * 0.73f)
                lineTo(w * 0.5f, h * 0.94f)
            }
            drawPath(crack, background, style = Stroke(width = w * 0.15f))
        } else {
            drawPath(heart, color)
        }
    }
}

@Composable
fun SocialPostCard(
    post: SocialPost,
    onOpen: () -> Unit,
    onAuthor: () -> Unit,
    onReact: (String) -> Unit,
    registered: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    val vibe = Vibes.byId(post.vibeId)
    SwemoryCard(modifier = modifier.fillMaxWidth(), corner = 26) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(palette.surfaceHigh)
                .clickable(onClick = onOpen),
        ) {
            AsyncImage(
                model = post.imageUrl,
                contentDescription = post.description,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SocialAvatar(post.author, 23.dp, Modifier.clickable(onClick = onAuthor))
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f).clickable(onClick = onAuthor)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            post.author.name.ifBlank { "@${post.author.id}" },
                            color = palette.text,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        RoleBadge(post.author, 12.dp)
                    }
                    Text(
                        "@${post.author.id} · ${relativeTime(post.createdAt)}",
                        color = palette.muted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(SwemoryIcons.Feed, contentDescription = null, tint = palette.muted, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(post.comments.toString(), color = palette.muted, fontSize = 9.sp)
                }
            }
            if (post.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    post.description,
                    color = palette.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(palette.surfaceHigh.copy(alpha = 0.45f))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VibeIcon(post.vibeId, 15.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(vibeName(vibe.id), color = palette.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(5.dp))
                ReactionButton("heart", post.myReaction == "heart", post.reactions.heart, registered) { onReact("heart") }
                ReactionButton("broken", post.myReaction == "broken", post.reactions.broken, registered, showCount = false) { onReact("broken") }
            }
        }
    }
}

@Composable
fun PostDetailDialog(
    postId: String,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpenAuthor: (String) -> Unit,
    onTagSearch: ((String) -> Unit)? = null,
) {
    val uiLang = LocalLang.current
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val translator = remember { TranslationService() }
    val langCode = LocalLang.current.code
    var detail by remember(postId) { mutableStateOf<PostDetail?>(null) }
    var loading by remember(postId) { mutableStateOf(true) }
    var error by remember(postId) { mutableStateOf<String?>(null) }
    var commentText by remember(postId) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var reportStage by remember { mutableStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var translationOn by remember { mutableStateOf(false) }
    var translating by remember { mutableStateOf(false) }
    var translatedDescription by remember { mutableStateOf<String?>(null) }
    var translatedComments by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var locationDialog by remember { mutableStateOf(false) }
    var showTagAdd by remember { mutableStateOf(false) }

    suspend fun reload() {
        runCatching { viewModel.socialPostDetail(postId) }
            .onSuccess {
                detail = it
                error = null
                if (it.post.author.id == account.userId &&
                    it.comments.any { c -> c.author.id.equals("Friend", true) }
                ) {
                    viewModel.onFriendCommentSeen()
                }
            }
            .onFailure { error = trFor(uiLang, "Не удалось открыть воспоминание", "Could not open the memory", "思い出を開けませんでした") }
        loading = false
    }

    LaunchedEffect(postId) { reload() }

    fun optimisticReaction(post: SocialPost, kind: String): SocialPost {
        val current = post.myReaction
        val next = if (current == kind) null else kind
        var heart = post.reactions.heart
        var broken = post.reactions.broken
        if (current == "heart") heart = (heart - 1).coerceAtLeast(0)
        if (current == "broken") broken = (broken - 1).coerceAtLeast(0)
        if (next == "heart") heart += 1
        if (next == "broken") broken += 1
        return post.copy(
            reactions = post.reactions.copy(heart = heart, broken = broken),
            myReaction = next,
        )
    }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(palette.bg)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconCircleButton(SwemoryIcons.ArrowBack, trFor(uiLang, "Назад", "Back", "戻る"), size = 38, onClick = onDismiss)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trFor(uiLang, "Воспоминание", "Memory", "思い出"), color = palette.text, style = MaterialTheme.typography.titleLarge)
                        Text(trFor(uiLang, "Memory List", "Memory List", "メモリーリスト"), color = palette.muted, fontSize = 10.sp)
                    }
                    if (detail != null) {
                        IconCircleButton(SwemoryIcons.Report, trFor(uiLang, "Пожаловаться", "Report", "通報"), size = 38, onClick = { reportStage = 1 })
                        Spacer(Modifier.width(6.dp))
                        if (account.isAdmin || account.isStaff || detail?.post?.author?.id == account.userId) {
                            IconCircleButton(SwemoryIcons.Delete, trFor(uiLang, "Удалить", "Delete", "削除"), size = 36, onClick = { confirmDelete = true })
                        }
                    }
                }

                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                    }
                } else if (error != null || detail == null) {
                    EmptyState(trFor(uiLang, "Пусто", "Nothing here", "ここには何もありません"), error ?: "", icon = SwemoryIcons.Feed)
                } else {
                    val item = detail!!.post
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 14.dp),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(palette.surfaceHigh),
                        ) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = item.description,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SocialAvatar(item.author, 40.dp, Modifier.clickable { onOpenAuthor(item.author.id) })
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f).clickable { onOpenAuthor(item.author.id) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        item.author.name.ifBlank { "@${item.author.id}" },
                                        color = palette.text,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    RoleBadge(item.author, 15.dp)
                                }
                                Text("@${item.author.id} · ${relativeTime(item.createdAt)}", color = palette.muted, fontSize = 10.sp)
                            }
                            VibeIcon(item.vibeId, 27.dp)
                        }
                        if (item.description.isNotBlank()) {
                            Text(
                                if (translationOn) translatedDescription ?: item.description else item.description,
                                color = palette.text,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            TranslationToggle(
                                translationOn = translationOn,
                                translating = translating,
                                onClick = {
                                    if (translationOn) {
                                        translationOn = false
                                    } else {
                                        translating = true
                                        scope.launch {
                                            val desc = translator.translate(item.description, langCode)
                                            val comments = detail!!.comments.associate { c ->
                                                c.id to (translator.translate(c.text, langCode) ?: c.text)
                                            }
                                            translatedDescription = desc
                                            translatedComments = comments
                                            translationOn = true
                                            translating = false
                                        }
                                    }
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        val postTags = Hashtags.merge(
                            item.description,
                            item.tags,
                        )
                        val isOwner = account.userId != null && account.userId == item.author.id
                        if (postTags.isNotEmpty() || isOwner) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                                TagChipsRow(
                                    tags = postTags,
                                    canAdd = isOwner,
                                    onTag = { tag -> onTagSearch?.invoke(tag) },
                                    onAdd = { showTagAdd = true },
                                    onRemove = { tag ->
                                        val before = detail
                                        detail = detail?.let { current ->
                                            current.copy(post = current.post.copy(tags = current.post.tags - tag))
                                        }
                                        scope.launch {
                                            runCatching {
                                                viewModel.updatePostTags(item.id, item.tags - tag)
                                            }.onSuccess { updated ->
                                                detail = detail?.copy(post = updated)
                                            }.onFailure {
                                                detail = before
                                                toast(
                                                    trFor(
                                                        uiLang,
                                                        "Не удалось сохранить хештег",
                                                        "Could not save the hashtag",
                                                        "ハッシュタグを保存できませんでした",
                                                    ),
                                                )
                                            }
                                        }
                                    },
                                    removable = { tag -> tag in item.tags },
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        if (item.location.canManage && !item.location.visible && item.location.realLat != null) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(SwemoryIcons.LocationOff, contentDescription = null, tint = palette.muted, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    trFor(uiLang, "Местоположение скрыто", "Location hidden", "位置情報は非公開"),
                                    color = palette.muted,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    trFor(uiLang, "Показать", "Show", "表示"),
                                    color = palette.accent,
                                    fontSize = 10.sp,
                                    modifier = Modifier.clickable { locationDialog = true }.padding(4.dp),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        if (item.location.visible) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(SwemoryIcons.LocationPin, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    buildString {
                                        append(item.location.place ?: trFor(uiLang, "Место на карте", "Place on the map", "地図の場所"))
                                    },
                                    color = palette.muted,
                                    fontSize = 10.sp,
                                )
                                Spacer(Modifier.weight(1f))
                                if (item.location.canManage && (item.location.realLat != null || item.location.mode != "hidden")) {
                                    Text(
                                        trFor(uiLang, "Изменить", "Change", "変更"),
                                        color = palette.accent,
                                        fontSize = 10.sp,
                                        modifier = Modifier.clickable { locationDialog = true }.padding(4.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ReactionButton("heart", item.myReaction == "heart", item.reactions.heart, account.isRegistered) {
                                val before = detail
                                detail = detail?.copy(post = optimisticReaction(item, "heart"))
                                scope.launch {
                                    runCatching { viewModel.socialReact(item.id, "heart") }
                                        .onSuccess { result ->
                                            detail = detail?.copy(
                                                post = detail!!.post.copy(
                                                    reactions = result.first,
                                                    myReaction = result.second,
                                                ),
                                            )
                                        }
                                        .onFailure {
                                            detail = before
                                            toast(trFor(uiLang, "Реакция не отправилась", "Reaction was not sent", "リアクションを送れませんでした"))
                                        }
                                }
                            }
                            ReactionButton("broken", item.myReaction == "broken", item.reactions.broken, account.isRegistered, showCount = false) {
                                val before = detail
                                detail = detail?.copy(post = optimisticReaction(item, "broken"))
                                scope.launch {
                                    runCatching { viewModel.socialReact(item.id, "broken") }
                                        .onSuccess { result ->
                                            detail = detail?.copy(
                                                post = detail!!.post.copy(
                                                    reactions = result.first,
                                                    myReaction = result.second,
                                                ),
                                            )
                                        }
                                        .onFailure {
                                            detail = before
                                            toast(trFor(uiLang, "Реакция не отправилась", "Reaction was not sent", "リアクションを送れませんでした"))
                                        }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Text(
                            trFor(uiLang, "Комментарии", "Comments", "コメント") + " · ${detail!!.comments.size}",
                            color = palette.text,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                        if (detail!!.comments.isEmpty()) {
                            Text(
                                trFor(uiLang, "Пока тихо. Скажи что-нибудь тёплое.", "Quiet for now. Say something kind.", "まだ静かです。やさしい言葉をどうぞ。"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        detail!!.comments.forEach { comment ->
                            CommentRow(
                                comment = comment,
                                translatedText = if (translationOn) translatedComments[comment.id] else null,
                                canDelete = account.isAdmin || account.isStaff || comment.author.id == account.userId,
                                onDelete = {
                                    scope.launch {
                                        runCatching { viewModel.socialDeleteComment(comment.id) }
                                            .onSuccess { reload() }
                                            .onFailure { actionMessage = trFor(uiLang, "Не удалось удалить", "Could not delete", "削除できませんでした") }
                                    }
                                },
                            )
                        }
                    }
                    if (account.isRegistered) {
                        CommentComposer(
                            text = commentText,
                            onText = { if (it.length <= 42) commentText = it },
                            sending = sending,
                            onSend = {
                                val text = commentText.trim()
                                if (text.isNotEmpty()) {
                                    val before = detail
                                    val temp = SocialComment(
                                        id = "pending-${System.currentTimeMillis()}",
                                        text = text,
                                        createdAt = System.currentTimeMillis(),
                                        author = SocialUser(
                                            id = account.userId ?: "me",
                                            name = "",
                                            role = account.role,
                                            verified = account.verified,
                                            frozen = false,
                                            avatarUrl = account.avatarUrl,
                                            headerUrl = null,
                                            createdAt = 0L,
                                        ),
                                    )
                                    detail = detail?.let { it.copy(comments = it.comments + temp) }
                                    commentText = ""
                                    sending = true
                                    scope.launch {
                                        runCatching { viewModel.socialComment(item.id, text) }
                                            .onSuccess { saved ->
                                                detail = detail?.let { current ->
                                                    current.copy(comments = current.comments.map { if (it.id == temp.id) saved else it })
                                                }
                                            }
                                            .onFailure {
                                                detail = before
                                                commentText = text
                                                toast(trFor(uiLang, "Комментарий не отправился", "Comment was not sent", "コメントを送れませんでした"))
                                            }
                                        sending = false
                                    }
                                }
                            },
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(palette.surface)
                                .navigationBarsPadding()
                                .padding(bottom = 34.dp)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                trFor(uiLang, "Комментарии доступны после регистрации", "Comments are available after registration", "コメントは登録後に利用できます"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            BetaOverlay()
        }
    }

    if (reportStage == 1) {
        SwemoryDialog(
            onDismiss = { reportStage = 0 },
            title = trFor(uiLang, "Пожаловаться?", "Report this post?", "通報しますか？"),
            subtitle = trFor(uiLang, "Уверены? Жалоба уйдёт модератору.", "Are you sure? Moderators will see it.", "本当に通報しますか？"),
        ) {
            Text(
                trFor(uiLang, "Пожалуйста, жалуйтесь только на реальные нарушения.", "Please report only real violations.", "実際の違反のみ通報してください。"),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedAction(trFor(uiLang, "Отмена", "Cancel", "キャンセル"), Modifier.weight(1f)) { reportStage = 0 }
                AccentButton(
                    trFor(uiLang, "Да", "Yes", "はい"),
                    modifier = Modifier.weight(1.3f),
                    onClick = { reportStage = 2 },
                )
            }
        }
    }
    if (reportStage == 2 && detail != null) {
        ReportReasonDialog(
            onDismiss = { reportStage = 0 },
            onSend = { reason ->
                reportStage = 0
                scope.launch {
                    runCatching { viewModel.socialReport("post", detail!!.post.id, reason) }
                        .onSuccess { actionMessage = trFor(uiLang, "Жалоба отправлена", "Report sent", "通報しました") }
                        .onFailure { actionMessage = trFor(uiLang, "Не удалось отправить жалобу", "Could not send report", "通報できませんでした") }
                }
            },
        )
    }
    if (confirmDelete && detail != null) {
        SwemoryDialog(
            onDismiss = { confirmDelete = false },
            title = trFor(uiLang, "Удалить пост?", "Delete this post?", "この投稿を削除しますか？"),
            subtitle = trFor(uiLang, "Он исчезнет из ленты у всех.", "It will disappear for everyone.", "全員のフィードから消えます。"),
        ) {
            ConfirmationRow(
                text = trFor(uiLang, "Это действие нельзя отменить.", "This cannot be undone.", "この操作は元に戻せません。"),
                confirmText = trFor(uiLang, "Удалить", "Delete", "削除"),
                destructive = true,
                onConfirm = {
                    confirmDelete = false
                    scope.launch {
                        runCatching { viewModel.socialDeletePost(postId) }
                            .onSuccess { onDismiss() }
                            .onFailure { actionMessage = trFor(uiLang, "Не удалось удалить", "Could not delete", "削除できませんでした") }
                    }
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
    if (locationDialog && detail != null) {
        PostLocationDialog(
            post = detail!!.post,
            viewModel = viewModel,
            onDismiss = { locationDialog = false },
            onUpdated = { scope.launch { reload() } },
        )
    }
    if (showTagAdd && detail != null) {
        TagAddDialog(
            onDismiss = { showTagAdd = false },
            onAdd = { raw ->
                val tag = Hashtags.clean(raw)
                if (tag == null) {
                    false
                } else {
                    val current = detail?.post?.tags.orEmpty()
                    if (tag !in current) {
                        val before = detail
                        detail = detail?.let { d ->
                            d.copy(post = d.post.copy(tags = (current + tag).take(6)))
                        }
                        scope.launch {
                            runCatching { viewModel.updatePostTags(postId, current + tag) }
                                .onSuccess { updated -> detail = detail?.copy(post = updated) }
                                .onFailure {
                                    detail = before
                                    toast(
                                        trFor(
                                            uiLang,
                                            "Не удалось сохранить хештег",
                                            "Could not save the hashtag",
                                            "ハッシュタグを保存できませんでした",
                                        ),
                                    )
                                }
                        }
                    }
                    true
                }
            },
        )
    }
    if (actionMessage != null) {
        SwemoryDialog(onDismiss = { actionMessage = null }, title = "Swemory", subtitle = null) {
            Text(actionMessage!!, color = palette.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            AccentButton(trFor(uiLang, "Хорошо", "OK", "OK"), modifier = Modifier.fillMaxWidth(), onClick = { actionMessage = null })
        }
    }
}

@Composable
private fun TranslationToggle(translationOn: Boolean, translating: Boolean, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.5f))
            .clickable(enabled = !translating, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SwemoryIcons.Globe, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            when {
                translating -> tr("Переводим…", "Translating…", "翻訳中…")
                translationOn -> tr("Оригинал", "Original", "原文")
                else -> tr("Перевести", "Translate", "翻訳")
            },
            color = palette.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun CommentComposer(
    text: String,
    onText: (String) -> Unit,
    sending: Boolean,
    onSend: () -> Unit,
) {
    val palette = LocalSwemory.current
    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    val imeBottom = WindowInsets.ime.getBottom(density)
    val bottomPadding = with(density) {
        maxOf(navBottom, imeBottom, 56.dp.roundToPx()).toDp() + 14.dp
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(palette.bg)
            .padding(bottom = bottomPadding)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(palette.surfaceHigh.copy(alpha = 0.92f))
                .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = text,
                onValueChange = onText,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                tr("Комментарий…", "Comment…", "コメント…"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        inner()
                    }
                },
            )
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (text.isBlank() || sending) palette.surface else palette.accent)
                        .clickable(enabled = text.isNotBlank() && !sending, onClick = onSend),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        SwemoryIcons.Check,
                        contentDescription = tr("Отправить", "Send", "送信"),
                        tint = if (text.isBlank() || sending) palette.muted else palette.onAccent,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text("${text.length}/42", color = palette.muted, fontSize = 7.sp)
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: SocialComment,
    translatedText: String?,
    canDelete: Boolean,
    onDelete: () -> Unit,
) {
    val palette = LocalSwemory.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SocialAvatar(comment.author, 27.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("@${comment.author.id}", color = palette.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(4.dp))
                RoleBadge(comment.author, 11.dp)
                Spacer(Modifier.width(5.dp))
                Text(relativeTime(comment.createdAt), color = palette.muted, fontSize = 8.sp)
            }
            Text(translatedText ?: comment.text, color = palette.text, style = MaterialTheme.typography.bodyMedium)
        }
        if (canDelete) {
            Icon(
                SwemoryIcons.Delete,
                contentDescription = tr("Удалить комментарий", "Delete comment", "コメントを削除"),
                tint = palette.muted,
                modifier = Modifier.size(15.dp).clickable(onClick = onDelete),
            )
        }
    }
}

@Composable
fun AuthorProfileDialog(
    userId: String,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpenPost: (String) -> Unit,
) {
    val uiLang = LocalLang.current
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var profile by remember(userId) { mutableStateOf<PublicProfile?>(null) }
    var loading by remember(userId) { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var boardInfo by remember { mutableStateOf<Int?>(null) }

    fun reload() {
        scope.launch {
            runCatching { viewModel.socialPublicProfile(userId) }
                .onSuccess { profile = it }
            loading = false
        }
    }

    LaunchedEffect(userId) { reload() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(palette.bg)) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconCircleButton(SwemoryIcons.ArrowBack, trFor(uiLang, "Назад", "Back", "戻る"), size = 38, onClick = onDismiss)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trFor(uiLang, "Профиль", "Profile", "プロフィール"), color = palette.text, style = MaterialTheme.typography.titleLarge)
                        Text(
                            profile?.let { "@${it.user.id}" } ?: "Memory List",
                            color = palette.muted,
                            fontSize = 10.sp,
                        )
                    }
                }

                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                    }
                } else if (profile == null) {
                    EmptyState(trFor(uiLang, "Не нашлось", "Not found", "見つかりません"), "", icon = SwemoryIcons.Person)
                } else {
                    val user = profile!!.user
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 20.dp),
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            ProfileHeroHeader(
                                user = user,
                                isOwn = false,
                                header = {
                                    if (!user.headerUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = user.headerUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(
                                            Modifier
                                                .fillMaxSize()
                                                .background(Brush.linearGradient(listOf(palette.accentSoft, palette.surfaceHigh))),
                                        )
                                    }
                                },
                                avatar = { SocialAvatar(user, 108.dp) },
                            )

                            Spacer(Modifier.height(12.dp))
                            ProfileMusicCard(
                                music = user.music,
                                canEdit = false,
                                onEdit = {},
                            )

                            Spacer(Modifier.height(14.dp))
                            ProfileStatsTiles(
                                tiles = listOf(
                                    ProfileStatTile(
                                        profile!!.posts.size.toString(),
                                        trFor(uiLang, "публикаций", "posts", "投稿"),
                                        highlighted = true,
                                    ),
                                    ProfileStatTile(
                                        profile!!.posts.sumOf { it.reactions.heart }.toString(),
                                        trFor(uiLang, "лайков", "likes", "いいね"),
                                    ),
                                    ProfileStatTile(
                                        formatShortDay(user.createdAt),
                                        trFor(uiLang, "первый день", "first day", "最初の日"),
                                    ),
                                ),
                            )

                            Spacer(Modifier.height(22.dp))
                            ProfileSectionLabel(trFor(uiLang, "БЕЗДЕЛУШКИ", "TRINKETS", "トリンケット"))
                            TrinketBoard(
                                items = user.board,
                                onTap = { boardInfo = it },
                                emptyText = trFor(uiLang, "Пока пусто", "Nothing here yet", "まだ空です"),
                            )

                            if (account.isAdmin && user.id != account.userId) {
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    SmallOutlineAction(
                                        if (user.role == "moderator") trFor(uiLang, "Снять модератора", "Remove moderator", "モデレーター解除")
                                        else trFor(uiLang, "Модератор", "Moderator", "モデレーター"),
                                        !working,
                                    ) {
                                        working = true
                                        scope.launch {
                                            runCatching { viewModel.adminSetRole(user.id, if (user.role == "moderator") "user" else "moderator") }
                                                .onSuccess { message = trFor(uiLang, "Роль обновлена", "Role updated", "役割を更新しました"); reload() }
                                                .onFailure { message = trFor(uiLang, "Не удалось изменить роль", "Could not change role", "役割を変更できませんでした") }
                                            working = false
                                        }
                                    }
                                    if (user.role == "user" || user.role == "star") {
                                        SmallOutlineAction(
                                            if (user.role == "star") trFor(uiLang, "Снять звезду", "Remove star", "スター解除") else trFor(uiLang, "Звезда", "Star", "スター"),
                                            !working,
                                        ) {
                                            working = true
                                            scope.launch {
                                                runCatching { viewModel.adminSetRole(user.id, if (user.role == "star") "user" else "star") }
                                                    .onSuccess { message = trFor(uiLang, "Роль обновлена", "Role updated", "役割を更新しました"); reload() }
                                                    .onFailure { message = trFor(uiLang, "Не удалось", "Failed", "失敗しました") }
                                                working = false
                                            }
                                        }
                                    }
                                    SmallOutlineAction(
                                        if (user.frozen) trFor(uiLang, "Разморозить", "Unfreeze", "解除") else trFor(uiLang, "Заморозить", "Freeze", "凍結"),
                                        !working && user.role != "admin",
                                    ) {
                                        working = true
                                        scope.launch {
                                            runCatching { viewModel.adminFreeze(user.id, !user.frozen) }
                                                .onSuccess { message = trFor(uiLang, "Готово", "Done", "完了"); reload() }
                                                .onFailure { message = trFor(uiLang, "Не удалось", "Failed", "失敗しました") }
                                            working = false
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(20.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(14.dp))
                            if (profile!!.posts.isEmpty()) {
                                EmptyState(
                                    trFor(uiLang, "Пока пусто", "Nothing yet", "まだ何もありません"),
                                    trFor(uiLang, "Здесь появятся публичные воспоминания", "Public memories will appear here", "ここに公開された思い出が表示されます"),
                                    icon = SwemoryIcons.Feed,
                                )
                            } else {
                                profile!!.posts.chunked(3).forEach { row ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        row.forEach { post ->
                                            Box(
                                                Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(palette.surfaceHigh)
                                                    .clickable { onOpenPost(post.id) },
                                            ) {
                                                AsyncImage(
                                                    model = post.imageUrl,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            BetaOverlay()
        }
    }

    boardInfo?.let { id ->
        TrinketInfoDialog(
            id = id,
            owned = profile?.user?.board?.map { it.trinketId }?.toSet() ?: emptySet(),
            obtainedAt = emptyMap(),
            customName = profile?.user?.board?.firstOrNull { it.trinketId == id }?.customName.orEmpty(),
            canEdit = false,
            onDismiss = { boardInfo = null },
        )
    }

    if (message != null) {
        SwemoryDialog(onDismiss = { message = null }, title = "Swemory", subtitle = null) {
            Text(message!!, color = palette.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            AccentButton(trFor(uiLang, "Хорошо", "OK", "OK"), modifier = Modifier.fillMaxWidth(), onClick = { message = null })
        }
    }
}

@Composable
private fun SmallOutlineAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Text(
        text,
        color = if (enabled) palette.text else palette.muted,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, palette.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}

@Composable
private fun OutlinedAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = palette.text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ReportReasonDialog(onDismiss: () -> Unit, onSend: (String) -> Unit) {
    val palette = LocalSwemory.current
    var reason by remember { mutableStateOf<String?>(null) }
    var other by remember { mutableStateOf("") }
    val options = listOf(
        tr("Спам", "Spam", "スパム"),
        tr("Грубость", "Rudeness", "失礼"),
        tr("Не по теме", "Off-topic", "関係ない内容"),
        tr("Другое", "Other", "その他"),
    )
    SwemoryDialog(
        onDismiss = onDismiss,
        title = tr("Причина жалобы", "Report reason", "通報理由"),
        subtitle = tr("Модератор прочитает это", "A moderator will read this", "モデレーターが確認します"),
    ) {
        options.forEach { option ->
            val selected = reason == option
            Text(
                option,
                color = if (selected) palette.onAccent else palette.text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.accent else palette.surfaceHigh.copy(alpha = 0.45f))
                    .clickable {
                        reason = option
                        if (option != options.last()) other = ""
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
            Spacer(Modifier.height(5.dp))
        }
        if (reason == options.last()) {
            Spacer(Modifier.height(4.dp))
            BasicTextField(
                value = other,
                onValueChange = { other = sanitizeReportText(it) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceHigh.copy(alpha = 0.5f))
                    .padding(12.dp),
                decorationBox = { inner ->
                    Box {
                        if (other.isEmpty()) {
                            Text(
                                tr("Что случилось?", "What happened?", "何がありましたか？"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        inner()
                    }
                },
            )
            Text(
                tr("Только буквы и ! ?, .", "Letters and ! ?, . only", "文字と ! ?, . のみ"),
                color = palette.muted,
                fontSize = 8.sp,
                modifier = Modifier.padding(top = 3.dp, start = 3.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        AccentButton(
            tr("Отправить", "Send", "送信"),
            modifier = Modifier.fillMaxWidth(),
            enabled = reason != null && (reason != options.last() || other.isNotBlank()),
            onClick = {
                val finalReason = if (reason == options.last()) {
                    "Другое: ${other.trim()}".take(140)
                } else {
                    reason ?: ""
                }
                onSend(finalReason)
            },
        )
    }
}

private fun sanitizeReportText(value: String): String {
    val out = StringBuilder()
    for (ch in value) {
        val ok = ch in 'А'..'я' || ch == 'Ё' || ch == 'ё' ||
            ch in 'A'..'Z' || ch in 'a'..'z' ||
            ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF' ||
            ch == ' ' || ch == '!' || ch == '?' || ch == ',' || ch == '.'
        if (ok) out.append(ch)
        if (out.length >= 100) break
    }
    return out.toString()
}

@Composable
fun PublishDialog(
    memory: MemoryEntity?,
    memories: List<MemoryEntity>,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onNeedRegister: () -> Unit,
    onPublished: (SocialPost) -> Unit,
) {
    val uiLang = LocalLang.current
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val remaining by viewModel.remainingToday.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var selected by remember(memory?.id) { mutableStateOf(memory) }
    var description by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var locationMode by remember { mutableStateOf("hidden") }
    var pickedLat by remember { mutableStateOf<Double?>(null) }
    var pickedLon by remember { mutableStateOf<Double?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    if (!account.isRegistered) {
        SwemoryDialog(
            onDismiss = onDismiss,
            title = trFor(uiLang, "Memory List", "Memory List", "メモリーリスト"),
            subtitle = trFor(uiLang, "Нужен аккаунт", "Account required", "アカウントが必要です"),
        ) {
            Text(
                trFor(uiLang, 
                    "В гостевом режиме лента доступна, но публиковать и комментировать может только зарегистрированный пользователь.",
                    "Guests can view the feed, but only registered users can publish and comment.",
                    "ゲストはフィードを閲覧できますが、投稿とコメントは登録ユーザーのみ可能です。",
                ),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            AccentButton(trFor(uiLang, "Зарегистрироваться", "Sign up", "登録する"), modifier = Modifier.fillMaxWidth(), onClick = onNeedRegister)
        }
        return
    }

    SwemoryCenterCard(
        onDismiss = onDismiss,
        title = trFor(uiLang, "В Memory List", "To Memory List", "メモリーリストへ"),
        subtitle = if (remaining < 0) trFor(uiLang, "Публикации без лимита", "Unlimited posts", "投稿は無制限")
        else trFor(uiLang, "Осталось $remaining на сегодня", "$remaining left today", "本日は残り $remaining"),
    ) {
        if (selected == null) {
            Text(trFor(uiLang, "Выбери воспоминание", "Choose a memory", "思い出を選ぶ"), color = palette.text, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (memories.isEmpty()) {
                EmptyState(trFor(uiLang, "Нет фото", "No photos", "写真がありません"), trFor(uiLang, "Сначала сними что-нибудь в камере", "Take something with the camera first", "まずカメラで撮影してください"), icon = SwemoryIcons.Camera)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                ) {
                    items(memories, key = { it.id }) { item ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceHigh)
                                .clickable { selected = item },
                        ) {
                            AsyncImage(
                                model = java.io.File(item.filePath),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(92.dp).clip(RoundedCornerShape(18.dp)).background(palette.surfaceHigh),
                ) {
                    AsyncImage(
                        model = java.io.File(selected!!.filePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(trFor(uiLang, "Опубликовать это фото", "Publish this photo", "この写真を投稿"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text(
                        trFor(uiLang, "Вайб", "Vibe", "雰囲気") + ": " + vibeName(selected!!.vibeId),
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        trFor(uiLang, "Сменить", "Change", "変更"),
                        color = palette.accent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 6.dp).clickable { selected = null },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(trFor(uiLang, "Описание", "Description", "説明"), color = palette.text, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = description,
                onValueChange = { if (it.length <= 92) description = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceHigh.copy(alpha = 0.55f))
                    .padding(12.dp),
                decorationBox = { inner ->
                    Box {
                        if (description.isEmpty()) {
                            Text(
                                trFor(uiLang, "До 92 символов. Добавь #теги через решётку…", "Up to 92 characters. Add #tags with a dash…", "92文字まで。#タグもどうぞ…"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        inner()
                    }
                },
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("${description.length}/92", color = palette.muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                Text(
                    if (remaining < 0) trFor(uiLang, "без лимита", "unlimited", "無制限")
                    else "$remaining/${if (account.role == "moderator") 30 else if (account.isStar) 13 else 8}",
                    color = palette.muted,
                    fontSize = 9.sp,
                )
            }


            if (selected!!.lat != null && selected!!.lon != null) {
                Spacer(Modifier.height(12.dp))
                Text(trFor(uiLang, "Местоположение", "Location", "位置情報"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LocationChip(
                        text = trFor(uiLang, "Без места", "Hidden", "非公開"),
                        selected = locationMode == "hidden",
                        modifier = Modifier.weight(1f),
                    ) { locationMode = "hidden" }
                    LocationChip(
                        text = trFor(uiLang, "Точное", "Exact", "正確"),
                        selected = locationMode == "exact",
                        modifier = Modifier.weight(1f),
                    ) { locationMode = "exact" }
                    LocationChip(
                        text = trFor(uiLang, "Указать другое", "Choose another", "別の場所を選ぶ"),
                        selected = locationMode == "approx",
                        modifier = Modifier.weight(1f),
                    ) { locationMode = "approx"; if (pickedLat == null) showPicker = true }
                }
                if (locationMode == "approx") {
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (pickedLat != null) trFor(uiLang, "Точка выбрана", "Point selected", "地点を選択済み")
                            else trFor(uiLang, "Выбери точку рядом с местом съёмки", "Pick a nearby point", "撮影場所の近くの地点を選ぶ"),
                            color = palette.muted,
                            fontSize = 9.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            trFor(uiLang, "На карте", "On map", "地図で"),
                            color = palette.accent,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.clickable { showPicker = true }.padding(4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    trFor(uiLang, "Место можно скрыть позже в посте", "You can hide the place later", "後で位置を非公開にできます"),
                    color = palette.muted,
                    fontSize = 8.sp,
                )
            }

            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(error!!, color = Color(0xFFE08B7A), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            AccentButton(
                text = if (busy) trFor(uiLang, "Публикуем…", "Publishing…", "投稿中…") else trFor(uiLang, "Опубликовать", "Publish", "投稿する"),
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && remaining != 0,
                onClick = {
                    val item = selected ?: return@AccentButton
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            viewModel.publishMemory(
                                memory = item,
                                description = description.trim(),
                                locationMode = locationMode,
                                publicLat = pickedLat,
                                publicLon = pickedLon,
                                place = listOfNotNull(item.city, item.country).joinToString(", ").ifBlank { null },
                            )
                        }.onSuccess {
                            busy = false
                            onPublished(it)
                            onDismiss()
                        }.onFailure {
                            busy = false
                            error = when ((it as? com.toolcute.swemory.data.social.SocialException)?.code) {
                                "daily_limit" -> trFor(uiLang, "Лимит на сегодня исчерпан", "Daily limit reached", "本日の上限に達しました")
                                "frozen" -> trFor(uiLang, "Аккаунт заморожен", "Account frozen", "アカウントは凍結されています")
                                "description_too_long" -> trFor(uiLang, "Слишком длинное описание", "Description is too long", "説明が長すぎます")
                                "location_too_far" -> trFor(uiLang, "Точка дальше 250 м", "Point is farther than 250 m", "250m以上離れています")
                                else -> trFor(uiLang, "Не получилось опубликовать", "Could not publish", "投稿できませんでした")
                            }
                        }
                    }
                },
            )
        }
    }

    if (showPicker && selected?.lat != null && selected?.lon != null) {
        LocationPickerDialog(
            realLat = selected!!.lat!!,
            realLon = selected!!.lon!!,
            initialLat = pickedLat,
            initialLon = pickedLon,
            onDismiss = { showPicker = false },
            onPick = { lat, lon ->
                pickedLat = lat
                pickedLon = lon
                showPicker = false
            },
        )
    }
}

@Composable
private fun LocationChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Text(
        text,
        color = if (selected) palette.onAccent else palette.text,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) palette.accent else palette.surfaceHigh.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun PostLocationDialog(
    post: SocialPost,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onUpdated: () -> Unit,
) {
    val palette = LocalSwemory.current
    val scope = rememberCoroutineScope()
    var showPicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    SwemoryDialog(
        onDismiss = onDismiss,
        title = tr("Местоположение", "Location", "位置情報"),
        subtitle = tr("Кто увидит место этого поста", "Who can see this place", "この投稿の場所"),
    ) {
        Text(
            tr(
                "Точное место видно на карте. «Указать другое» скрывает точную точку и оставляет только выбранный район.",
                "Exact shows the real point. Choose another hides it and keeps only the selected area.",
                "正確な地点を表示します。「別の場所」は正確な地点を隠し、選んだ周辺だけを表示します。",
            ),
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        if (post.location.realLat == null && post.location.mode == "hidden") {
            Text(
                tr("Для этого поста координаты не сохранялись.", "This post has no saved coordinates.", "この投稿には座標が保存されていません。"),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(10.dp))
            AccentButton(tr("Закрыть", "Close", "閉じる"), modifier = Modifier.fillMaxWidth(), onClick = onDismiss)
        } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LocationChip(tr("Скрыть место", "Hide place", "場所を隠す"), post.location.mode == "hidden", Modifier.fillMaxWidth()) {
                scope.launch {
                    busy = true
                    runCatching { viewModel.updatePostLocation(post.id, "hidden") }
                        .onSuccess { onUpdated(); onDismiss() }
                    busy = false
                }
            }
            LocationChip(tr("Точное место", "Exact place", "正確な場所"), post.location.mode == "exact", Modifier.fillMaxWidth()) {
                scope.launch {
                    busy = true
                    runCatching { viewModel.updatePostLocation(post.id, "exact", place = post.location.place) }
                        .onSuccess { onUpdated(); onDismiss() }
                    busy = false
                }
            }
            LocationChip(tr("Указать другое", "Choose another", "別の場所を選ぶ"), post.location.mode == "approx", Modifier.fillMaxWidth()) {
                showPicker = true
            }
        }
        }
        if (showPicker && post.location.realLat != null && post.location.realLon != null) {
            LocationPickerDialog(
                realLat = post.location.realLat!!,
                realLon = post.location.realLon!!,
                initialLat = post.location.lat,
                initialLon = post.location.lon,
                onDismiss = { showPicker = false },
                onPick = { lat, lon ->
                    scope.launch {
                        busy = true
                        runCatching {
                            viewModel.updatePostLocation(post.id, "approx", lat, lon, post.location.place)
                        }.onSuccess { onUpdated(); onDismiss() }
                        busy = false
                    }
                    showPicker = false
                },
            )
        }
        if (busy) {
            Spacer(Modifier.height(8.dp))
            Text(tr("Сохраняем…", "Saving…", "保存中…"), color = palette.muted, fontSize = 9.sp)
        }
    }
}

@Composable
fun relativeTime(ms: Long): String {
    val lang = LocalLang.current
    val delta = System.currentTimeMillis() - ms
    if (delta < 60_000) return tr("сейчас", "now", "たった今")
    if (delta < 3_600_000) {
        val v = TimeUnit.MILLISECONDS.toMinutes(delta)
        return when (lang) {
            AppLang.RU -> "$v мин"
            AppLang.EN -> "${v}m"
            AppLang.JA -> "${v}分"
        }
    }
    if (delta < 86_400_000) {
        val v = TimeUnit.MILLISECONDS.toHours(delta)
        return when (lang) {
            AppLang.RU -> "$v ч"
            AppLang.EN -> "${v}h"
            AppLang.JA -> "${v}時間"
        }
    }
    if (delta < 7 * 86_400_000) {
        val v = TimeUnit.MILLISECONDS.toDays(delta)
        return when (lang) {
            AppLang.RU -> "$v д"
            AppLang.EN -> "${v}d"
            AppLang.JA -> "${v}日"
        }
    }
    val pattern = when (lang) {
        AppLang.RU -> "d MMM"
        AppLang.EN -> "MMM d"
        AppLang.JA -> "M月d日"
    }
    return java.text.SimpleDateFormat(pattern, localeFor(lang)).format(java.util.Date(ms))
}

@Composable
private fun HorizontalDivider() {
    val palette = LocalSwemory.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border.copy(alpha = 0.5f)))
}
