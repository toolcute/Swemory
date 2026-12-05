package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.social.AdminOverview
import com.toolcute.swemory.data.social.AdminReport
import com.toolcute.swemory.data.social.AdminUser
import com.toolcute.swemory.data.social.SocialPost
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.EmptyState
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.SocialAvatar
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.RoleBadge
import com.toolcute.swemory.ui.components.relativeTime
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.launch

private enum class ModTab(val title: String) { Reports("Жалобы"), Posts("Посты"), Users("Люди"), Server("Сервер") }

@Composable
fun ModerationScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(ModTab.Reports) }
    var overview by remember { mutableStateOf<AdminOverview?>(null) }
    var reports by remember { mutableStateOf<List<AdminReport>>(emptyList()) }
    var posts by remember { mutableStateOf<List<SocialPost>>(emptyList()) }
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refreshOverview() {
        runCatching { viewModel.adminOverview() }.onSuccess { overview = it }
    }

    suspend fun refreshTab() {
        loading = true
        error = null
        try {
            refreshOverview()
            when (tab) {
                ModTab.Reports -> reports = viewModel.adminReports()
                ModTab.Posts -> posts = viewModel.adminPosts()
                ModTab.Users -> users = viewModel.adminUsers(query)
                ModTab.Server -> Unit
            }
        } catch (e: Exception) {
            error = "Не удалось загрузить данные"
        }
        loading = false
    }

    LaunchedEffect(tab) { refreshTab() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(top = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton(SwemoryIcons.ArrowBack, "Назад", onClick = onBack)
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Модерация", "Moderation", "モデレーション"), color = palette.text, style = MaterialTheme.typography.displayMedium)
                Text(
                    if (account.isAdmin) tr("Роль: Разработчик", "Role: Developer", "役割: 開発者")
                    else tr("Роль: Модератор", "Role: Moderator", "役割: モデレーター"),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                overview?.counts?.reports?.toString() ?: "",
                color = palette.accent,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ModTab.entries.forEach { item ->
                Text(
                    when (item) {
                        ModTab.Reports -> tr("Жалобы", "Reports", "通報")
                        ModTab.Posts -> tr("Посты", "Posts", "投稿")
                        ModTab.Users -> tr("Люди", "People", "ユーザー")
                        ModTab.Server -> tr("Сервер", "Server", "サーバー")
                    },
                    color = if (tab == item) palette.onAccent else palette.text,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (tab == item) palette.accent else palette.surfaceHigh.copy(alpha = 0.5f))
                        .clickable { tab = item }
                        .padding(vertical = 9.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
            }
        } else if (error != null) {
            EmptyState("Ошибка", error!!, icon = SwemoryIcons.Shield)
        } else {
            when (tab) {
                ModTab.Reports -> ReportsTab(
                    reports = reports,
                    onResolve = { id ->
                        scope.launch {
                            runCatching { viewModel.adminResolveReport(id) }
                                .onSuccess { message = "Жалоба закрыта"; refreshTab() }
                        }
                    },
                    onDeleteTarget = { kind, id ->
                        scope.launch {
                            runCatching {
                                if (kind == "comment") viewModel.socialDeleteComment(id)
                                else viewModel.socialDeletePost(id)
                            }.onSuccess {
                                message = "Контент удалён"
                                refreshTab()
                            }.onFailure { message = "Не удалось удалить" }
                        }
                    },
                )
                ModTab.Posts -> PostsTab(posts, scope) { id ->
                    scope.launch {
                        runCatching { viewModel.socialDeletePost(id) }
                            .onSuccess { message = "Пост удалён"; refreshTab() }
                    }
                }
                ModTab.Users -> UsersTab(
                    users = users,
                    query = query,
                    onQuery = { query = it; scope.launch { users = runCatching { viewModel.adminUsers(it) }.getOrDefault(users) } },
                    onRole = { id, role ->
                        scope.launch {
                            runCatching { viewModel.adminSetRole(id, role) }
                                .onSuccess { message = "Роль обновлена"; refreshTab() }
                                .onFailure { message = "Не удалось изменить роль" }
                        }
                    },
                    onFreeze = { id, frozen ->
                        scope.launch {
                            runCatching { viewModel.adminFreeze(id, frozen) }
                                .onSuccess { message = if (frozen) "Пользователь заморожен" else "Пользователь разморожен"; refreshTab() }
                                .onFailure { message = "Не удалось" }
                        }
                    },
                    isAdmin = account.isAdmin,
                    currentId = account.userId ?: "",
                )
                ModTab.Server -> ServerTab(overview)
            }
        }
    }

    if (message != null) {
        SwemoryDialog(onDismiss = { message = null }, title = "Готово", subtitle = null) {
            Text(message!!, color = palette.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            AccentButton("Хорошо", modifier = Modifier.fillMaxWidth(), onClick = { message = null })
        }
    }
}

@Composable
private fun ReportsTab(reports: List<AdminReport>, onResolve: (String) -> Unit, onDeleteTarget: (String, String) -> Unit) {
    val palette = LocalSwemory.current
    if (reports.isEmpty()) {
        EmptyState("Жалоб нет", "Все ведут себя мило", icon = SwemoryIcons.Shield)
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(reports, key = { it.id }) { report ->
            SwemoryCard(corner = 22) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (report.resolved) "Закрыта" else "Жалоба",
                            color = if (report.resolved) palette.muted else palette.accent,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(relativeTime(report.createdAt), color = palette.muted, fontSize = 9.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(report.reason.ifBlank { "Без причины" }, color = palette.text, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "на ${report.targetKind ?: report.targetType} @${report.targetAuthorId ?: "?"} · от @${report.reporterId ?: "?"}",
                        color = palette.muted,
                        fontSize = 10.sp,
                    )
                    if (report.targetText?.isNotBlank() == true) {
                        Spacer(Modifier.height(6.dp))
                        Text(report.targetText, color = palette.text, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                    }
                    if (!report.targetImage.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        AsyncImage(
                            model = report.targetImage,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!report.resolved) {
                            SmallAction("Закрыть жалобу") { onResolve(report.id) }
                        }
                        if (report.targetId != null) {
                            SmallAction("Удалить") {
                                onDeleteTarget(report.targetKind ?: report.targetType, report.targetId)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostsTab(posts: List<SocialPost>, scope: kotlinx.coroutines.CoroutineScope, onDelete: (String) -> Unit) {
    val palette = LocalSwemory.current
    if (posts.isEmpty()) {
        EmptyState("Постов нет", "Пока тихо", icon = SwemoryIcons.Feed)
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(posts, key = { it.id }) { post ->
            SwemoryCard(corner = 22) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = post.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("@${post.author.id}", color = palette.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            RoleBadge(post.author, 11.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(relativeTime(post.createdAt), color = palette.muted, fontSize = 8.sp)
                        }
                        Text(post.description.ifBlank { "Без описания" }, color = palette.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                    }
                    Text(
                        "Удалить",
                        color = Color(0xFFE08B7A),
                        fontSize = 9.sp,
                        modifier = Modifier.clickable { onDelete(post.id) }.padding(6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UsersTab(
    users: List<AdminUser>,
    query: String,
    onQuery: (String) -> Unit,
    onRole: (String, String) -> Unit,
    onFreeze: (String, Boolean) -> Unit,
    isAdmin: Boolean,
    currentId: String,
) {
    val palette = LocalSwemory.current
    Column {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.text),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(palette.surfaceHigh.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) Text("Поиск по @ID или имени", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    inner()
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(users, key = { it.user.id }) { item ->
                SwemoryCard(corner = 20) {
                    Column(Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SocialAvatar(item.user, 34.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.user.name.ifBlank { "@${item.user.id}" }, color = palette.text, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.width(4.dp))
                                    RoleBadge(item.user, 12.dp)
                                }
                                Text(
                                    "@${item.user.id} · ${item.user.role} · ${item.posts} фото · ${item.comments} комм.",
                                    color = palette.muted,
                                    fontSize = 9.sp,
                                )
                            }
                            if (item.user.frozen) Text("заморожен", color = Color(0xFFE08B7A), fontSize = 8.sp)
                        }
                        if (isAdmin && item.user.id != currentId) {
                            Spacer(Modifier.height(7.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallAction(if (item.user.role == "moderator") "Снять модератора" else "Модератор") {
                                    onRole(item.user.id, if (item.user.role == "moderator") "user" else "moderator")
                                }
                                SmallAction(if (item.user.frozen) "Разморозить" else "Заморозить") {
                                    onFreeze(item.user.id, !item.user.frozen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerTab(overview: AdminOverview?) {
    val palette = LocalSwemory.current
    if (overview == null) {
        EmptyState("Нет данных", "Сервер не ответил", icon = SwemoryIcons.Globe)
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwemoryCard { Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF8FCB88)))
                Spacer(Modifier.width(6.dp))
                Text("Основной узел: VAIO", color = palette.text, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (overview.server.node == "cloudflare") {
                    "Cloudflare D1 · ${overview.server.colo ?: "edge"} · резервный узел"
                } else {
                    "PHP ${overview.server.php ?: "?"} · база ${formatSize(overview.server.dbBytes)} · свободно ${formatSize(overview.server.diskFree)}"
                },
                color = palette.muted,
                fontSize = 10.sp,
            )
        } }
        SwemoryCard { Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(8.dp).clip(CircleShape).background(
                        if (overview.server.workerOk) Color(0xFF8FCB88) else Color(0xFFE0B36A),
                    ),
                )
                Spacer(Modifier.width(6.dp))
                Text("Резерв: Cloudflare", color = palette.text, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (overview.server.workerOk) "D1 доступен · ${overview.server.workerUrl ?: ""}"
                else "Резерв пока не отвечает",
                color = palette.muted,
                fontSize = 10.sp,
            )
        } }
        SwemoryCard { Column(Modifier.padding(14.dp)) {
            Text("Счётчики", color = palette.text, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            CounterRow("Пользователи", overview.counts.users)
            CounterRow("Посты", overview.counts.posts)
            CounterRow("Комментарии", overview.counts.comments)
            CounterRow("Открытые жалобы", overview.counts.reports)
        } }
    }
}

@Composable
private fun CounterRow(label: String, value: Int) {
    val palette = LocalSwemory.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = palette.muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value.toString(), color = palette.text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SmallAction(text: String, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Text(
        text,
        color = palette.text,
        fontSize = 9.sp,
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
    )
}
