package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.data.Hashtags
import com.toolcute.swemory.data.social.SocialPost
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.AuthorProfileDialog
import com.toolcute.swemory.ui.components.EmptyState
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.PostDetailDialog
import com.toolcute.swemory.ui.components.SocialPostCard
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.TagCarousel
import com.toolcute.swemory.ui.components.TagSearchPanel
import com.toolcute.swemory.ui.components.TagSpot
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.memoriesText
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.i18n.vibeNameFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ListScreen(
    viewModel: MainViewModel,
    onNeedRegister: () -> Unit,
) {
    val uiLang = LocalLang.current
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val loading by viewModel.feedLoading.collectAsStateWithLifecycle()
    val refreshing by viewModel.feedRefreshing.collectAsStateWithLifecycle()
    val error by viewModel.feedError.collectAsStateWithLifecycle()
    val remaining by viewModel.remainingToday.collectAsStateWithLifecycle()
    val tagOverrides by viewModel.tags.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var openPost by remember { mutableStateOf<String?>(null) }
    var openAuthor by remember { mutableStateOf<String?>(null) }
    var showGuestPrompt by remember { mutableStateOf(false) }
    var reactionMessage by remember { mutableStateOf<String?>(null) }
    var tagInput by remember { mutableStateOf("") }
    var activeTag by remember { mutableStateOf<String?>(null) }
    var rotatingIndex by remember { mutableIntStateOf(0) }

    fun applyTag(raw: String) {
        val tag = Hashtags.clean(raw)
        if (tag == null) {
            activeTag = null
            tagInput = ""
        } else {
            activeTag = tag
            tagInput = Hashtags.display(tag)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshFeed()
        viewModel.refreshMe()
    }

    val tagSpots = remember(feed, tagOverrides) {
        val grouped = mutableMapOf<String, MutableList<SocialPost>>()
        feed.forEach { post ->
            val tags = Hashtags.merge(post.description, tagOverrides["p:${post.id}"].orEmpty())
            tags.forEach { tag -> grouped.getOrPut(tag) { mutableListOf() } += post }
        }
        grouped.map { (tag, posts) ->
            val latest = posts.maxByOrNull { it.createdAt } ?: posts.first()
            TagSpot(tag = tag, count = posts.size, image = latest.imageUrl, latestAt = latest.createdAt)
        }.sortedWith(compareByDescending<TagSpot> { it.count }.thenByDescending { it.latestAt })
    }

    LaunchedEffect(tagSpots.map { it.tag }) {
        rotatingIndex = 0
        if (tagSpots.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(5_000)
            rotatingIndex = (rotatingIndex + 1) % tagSpots.size
        }
    }

    val normalizedQuery = tagInput.trim().removePrefix("#").lowercase(Locale.ROOT)
    val filtered = remember(feed, tagOverrides, normalizedQuery, activeTag, uiLang) {
        feed.filter { post ->
            val tags = Hashtags.merge(post.description, tagOverrides["p:${post.id}"].orEmpty())
            val vibe = vibeNameFor(uiLang, post.vibeId).lowercase(Locale.ROOT)
            val author = (post.author.name + " " + post.author.id).lowercase(Locale.ROOT)
            val text = post.description.lowercase(Locale.ROOT)
            val tagDone = activeTag == null || tags.contains(activeTag)
            val textDone = normalizedQuery.isEmpty() ||
                tags.any { it.contains(normalizedQuery) } ||
                text.contains(normalizedQuery) ||
                vibe.contains(normalizedQuery) ||
                author.contains(normalizedQuery)
            tagDone && textDone
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "SWEET MEMORY",
                        color = palette.accent,
                        fontSize = 9.sp,
                        letterSpacing = 1.7.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        trFor(uiLang, "Memory List", "Memory List", "メモリーリスト"),
                        color = palette.text,
                        style = MaterialTheme.typography.displayLarge,
                    )
                }
                IconCircleButton(
                    icon = SwemoryIcons.Refresh,
                    contentDescription = trFor(uiLang, "Обновить", "Refresh", "更新"),
                    size = 46,
                    onClick = { viewModel.refreshFeed(showSpinner = false) },
                )
                Spacer(Modifier.width(9.dp))
                Row(
                    Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.accent)
                        .clickable { viewModel.requestPublish(null) }
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(SwemoryIcons.Feed, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        trFor(uiLang, "В List", "Post", "投稿"),
                        color = palette.onAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (feed.isEmpty()) trFor(uiLang, "Пока пусто", "Nothing yet", "まだ何もありません")
                    else memoriesText(feed.size),
                    color = palette.muted,
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f),
                )
                if (account.isRegistered && !account.isAdmin && remaining != 0) {
                    Text(
                        if (remaining < 0) trFor(uiLang, "Без лимита", "Unlimited", "無制限")
                        else trFor(uiLang, "Осталось $remaining", "$remaining left", "残り $remaining"),
                        color = palette.muted,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceHigh.copy(alpha = 0.5f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            if (!account.isRegistered) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.accent.copy(alpha = 0.1f))
                        .clickable { showGuestPrompt = true }
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(SwemoryIcons.Sparkle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trFor(uiLang, "Ты смотришь как гость", "You are browsing as a guest", "ゲストとして閲覧中"), color = palette.text, style = MaterialTheme.typography.labelLarge)
                        Text(
                            trFor(uiLang, "Зарегистрируйся, чтобы публиковать и комментировать", "Sign up to publish and comment", "登録すると投稿・コメントできます"),
                            color = palette.muted,
                            fontSize = 9.sp,
                        )
                    }
                    Text("→", color = palette.accent, fontSize = 18.sp)
                }
                Spacer(Modifier.height(8.dp))
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    loading && feed.isEmpty() -> {
                        Column(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                trFor(uiLang, "Собираем тёплое…", "Gathering something warm…", "あたたかいものを集めています…"),
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    feed.isEmpty() -> {
                        EmptyState(
                            title = trFor(uiLang, "Лента пока пустая", "The feed is empty", "フィードはまだ空です"),
                            body = if (error != null) error!! else trFor(uiLang,
                                "Опубликуй первое воспоминание - и здесь станет уютнее.",
                                "Publish the first memory and this place will feel warmer.",
                                "最初の思い出を投稿すると、ここがもっとあたたかくなります。",
                            ),
                            icon = SwemoryIcons.Feed,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        if (error != null) {
                            AccentButton(
                                trFor(uiLang, "Обновить", "Refresh", "更新"),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 198.dp),
                                onClick = { viewModel.refreshFeed() },
                            )
                        }
                    }
                    else -> {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 204.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            verticalItemSpacing = 9.dp,
                        ) {
                            if (tagSpots.isNotEmpty()) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    TagCarousel(spots = tagSpots, onTag = { applyTag(it) })
                                }
                            }
                            if (filtered.isEmpty()) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    EmptyState(
                                        title = trFor(uiLang, "Ничего не нашлось", "Nothing found", "見つかりません"),
                                        body = trFor(uiLang,
                                            "Попробуй другой тег.",
                                            "Try another tag.",
                                            "別のタグを試してください。",
                                        ),
                                        icon = SwemoryIcons.Search,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp),
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { post ->
                                    SocialPostCard(
                                        post = post,
                                        onOpen = { openPost = post.id },
                                        onAuthor = { openAuthor = post.author.id },
                                        onReact = { kind ->
                                            if (!account.isRegistered) {
                                                showGuestPrompt = true
                                            } else {
                                                scope.launch {
                                                    runCatching { viewModel.socialReact(post.id, kind) }
                                                        .onFailure {
                                                            reactionMessage = when ((it as? com.toolcute.swemory.data.social.SocialException)?.code) {
                                                                "frozen" -> trFor(uiLang, "Аккаунт заморожен", "Account frozen", "アカウントは凍結されています")
                                                                else -> trFor(uiLang, "Реакция не отправилась", "Reaction was not sent", "リアクションを送れませんでした")
                                                            }
                                                        }
                                                }
                                            }
                                        },
                                        registered = account.isRegistered,
                                    )
                                }
                                if (refreshing) {
                                    item(span = StaggeredGridItemSpan.FullLine) {
                                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                } else if (feed.size >= 20 && tagInput.isBlank()) {
                                    item(span = StaggeredGridItemSpan.FullLine) {
                                        SwemoryCard(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                            Text(
                                                trFor(uiLang, "Показать ещё", "Show more", "もっと見る"),
                                                color = palette.accent,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { viewModel.loadMoreFeed() }
                                                    .padding(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        TagSearchPanel(
            value = tagInput,
            onValueChange = {
                tagInput = it
                if (activeTag != null && it != Hashtags.display(activeTag!!)) activeTag = null
            },
            onSubmit = {
                if (tagInput.isBlank()) applyTag("") else applyTag(tagInput)
            },
            rotatingTag = tagSpots.getOrNull(rotatingIndex)?.tag,
            onRotatingTag = { applyTag(it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp)
                .padding(bottom = 106.dp),
        )
    }

    openPost?.let { id ->
        PostDetailDialog(
            postId = id,
            viewModel = viewModel,
            onDismiss = { openPost = null },
            onOpenAuthor = { author ->
                openPost = null
                openAuthor = author
            },
            onTagSearch = { tag ->
                openPost = null
                applyTag(tag)
            },
        )
    }
    openAuthor?.let { id ->
        AuthorProfileDialog(
            userId = id,
            viewModel = viewModel,
            onDismiss = { openAuthor = null },
            onOpenPost = { postId ->
                openAuthor = null
                openPost = postId
            },
        )
    }
    if (showGuestPrompt) {
        SwemoryDialog(
            onDismiss = { showGuestPrompt = false },
            title = tr("Гостевой режим", "Guest mode", "ゲストモード"),
            subtitle = tr("Публикации и комментарии - для зарегистрированных", "Publishing and commenting need an account", "投稿とコメントにはアカウントが必要です"),
        ) {
            Text(
                tr(
                    "Зарегистрируйся, чтобы публиковать воспоминания, ставить реакции и оставлять комментарии. Локальные Pantry, Cam, Map и Me работают и так.",
                    "Sign up to publish memories, react and comment. Pantry, Cam, Map and Me work locally as a guest.",
                    "登録すると投稿・リアクション・コメントができます。Pantry・Cam・Map・Meはゲストでも使えます。",
                ),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            AccentButton(
                tr("Зарегистрироваться", "Sign up", "登録する"),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    showGuestPrompt = false
                    onNeedRegister()
                },
            )
        }
    }
    if (reactionMessage != null) {
        SwemoryDialog(onDismiss = { reactionMessage = null }, title = "Swemory", subtitle = null) {
            Text(reactionMessage!!, color = palette.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            AccentButton(tr("Хорошо", "OK", "OK"), modifier = Modifier.fillMaxWidth(), onClick = { reactionMessage = null })
        }
    }
}
