package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.social.AdminActivity
import com.toolcute.swemory.data.social.AdminLogEntry
import com.toolcute.swemory.data.social.AdminOverview
import com.toolcute.swemory.data.social.AdminReport
import com.toolcute.swemory.data.social.AdminUser
import com.toolcute.swemory.data.social.SocialPost
import com.toolcute.swemory.data.social.SocialUser
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.EmptyState
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.RoleBadge
import com.toolcute.swemory.ui.components.SocialAvatar
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.relativeTime
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class ModTab { Overview, Reports, Posts, Users, Server }

private data class PermDef(val key: String, val title: String, val hint: String)

private val moderatorPerms = listOf(
    PermDef("freeze", "Блокировка пользователей", "Заморозка и разморозка аккаунтов"),
    PermDef("delete_posts", "Удаление постов", "Скрывать чужие публикации"),
    PermDef("delete_comments", "Удаление комментариев", "Убирать чужие комментарии"),
    PermDef("resolve_reports", "Закрытие жалоб", "Отмечать жалобы решёнными"),
)

private fun permTitle(key: String): String =
    moderatorPerms.firstOrNull { it.key == key }?.title ?: key

@Composable
fun ModerationScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(ModTab.Overview) }
    var overview by remember { mutableStateOf<AdminOverview?>(null) }
    var me by remember { mutableStateOf<SocialUser?>(null) }
    var reports by remember { mutableStateOf<List<AdminReport>>(emptyList()) }
    var posts by remember { mutableStateOf<List<SocialPost>>(emptyList()) }
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var permissionsTarget by remember { mutableStateOf<AdminUser?>(null) }
    var roleTarget by remember { mutableStateOf<AdminUser?>(null) }

    val effectiveAdmin = me?.isAdmin ?: account.isAdmin
    val myPerms = me?.perms.orEmpty()
    val canFreeze = effectiveAdmin || "freeze" in myPerms
    val canDeletePosts = effectiveAdmin || "delete_posts" in myPerms
    val canDeleteComments = effectiveAdmin || "delete_comments" in myPerms
    val canResolveReports = effectiveAdmin || "resolve_reports" in myPerms

    suspend fun refreshOverview() {
        runCatching { viewModel.adminOverview() }.onSuccess { overview = it }
    }

    suspend fun refreshTab() {
        loading = true
        error = null
        try {
            refreshOverview()
            me = runCatching { viewModel.adminMe() }.getOrNull()
            when (tab) {
                ModTab.Overview -> Unit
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
                    if (effectiveAdmin) tr("Роль: Разработчик", "Role: Developer", "役割: 開発者")
                    else tr("Роль: Модератор", "Role: Moderator", "役割: モデレーター"),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if ((overview?.counts?.reports ?: 0) > 0) {
                Text(
                    overview!!.counts.reports.toString(),
                    color = palette.accent,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ModTab.entries) { item ->
                Text(
                    when (item) {
                        ModTab.Overview -> tr("Сводка", "Overview", "概要")
                        ModTab.Reports -> tr("Жалобы", "Reports", "通報")
                        ModTab.Posts -> tr("Посты", "Posts", "投稿")
                        ModTab.Users -> tr("Люди", "People", "ユーザー")
                        ModTab.Server -> tr("Сервер", "Server", "サーバー")
                    },
                    color = if (tab == item) palette.onAccent else palette.text,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (tab == item) palette.accent else palette.surfaceHigh.copy(alpha = 0.5f))
                        .clickable { tab = item }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    textAlign = TextAlign.Center,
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
                ModTab.Overview -> OverviewTab(
                    overview = overview,
                    effectiveAdmin = effectiveAdmin,
                    onOpenUsers = { tab = ModTab.Users },
                )
                ModTab.Reports -> ReportsTab(
                    reports = reports,
                    canResolve = canResolveReports,
                    canDeletePosts = canDeletePosts,
                    canDeleteComments = canDeleteComments,
                    onResolve = { id ->
                        scope.launch {
                            runCatching { viewModel.adminResolveReport(id) }
                                .onSuccess { message = "Жалоба закрыта"; refreshTab() }
                                .onFailure { message = "Недостаточно прав или сеть недоступна" }
                        }
                    },
                    onDeleteTarget = { kind, id ->
                        scope.launch {
                            runCatching {
                                if (kind == "comment") {
                                    if (!canDeleteComments) throw IllegalStateException("forbidden")
                                    viewModel.socialDeleteComment(id)
                                } else {
                                    if (!canDeletePosts) throw IllegalStateException("forbidden")
                                    viewModel.socialDeletePost(id)
                                }
                            }.onSuccess {
                                message = "Контент удалён"
                                refreshTab()
                            }.onFailure { message = "Не удалось удалить" }
                        }
                    },
                )
                ModTab.Posts -> PostsTab(
                    posts = posts,
                    canDelete = canDeletePosts,
                    onDelete = { id ->
                        scope.launch {
                            runCatching { viewModel.socialDeletePost(id) }
                                .onSuccess { message = "Пост удалён"; refreshTab() }
                                .onFailure { message = "Не удалось удалить" }
                        }
                    },
                )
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
                                .onFailure { message = "Недостаточно прав или сеть недоступна" }
                        }
                    },
                    isAdmin = effectiveAdmin,
                    canFreeze = canFreeze,
                    currentId = account.userId ?: "",
                    onPermissions = { permissionsTarget = it },
                    onRoleDialog = { roleTarget = it },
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

    permissionsTarget?.let { target ->
        PermissionsDialog(
            user = target,
            onDismiss = { permissionsTarget = null },
            onSave = { perms ->
                scope.launch {
                    runCatching { viewModel.adminSetPermissions(target.user.id, perms) }
                        .onSuccess {
                            message = "Права обновлены"
                            permissionsTarget = null
                            refreshTab()
                        }
                        .onFailure { message = "Не удалось сохранить права" }
                }
            },
        )
    }

    roleTarget?.let { target ->
        RoleDialog(
            user = target,
            onDismiss = { roleTarget = null },
            onPick = { role ->
                roleTarget = null
                scope.launch {
                    runCatching { viewModel.adminSetRole(target.user.id, role) }
                        .onSuccess { message = "Роль обновлена"; refreshTab() }
                        .onFailure { message = "Не удалось изменить роль" }
                }
            },
        )
    }
}

@Composable
private fun OverviewTab(
    overview: AdminOverview?,
    effectiveAdmin: Boolean,
    onOpenUsers: () -> Unit,
) {
    val palette = LocalSwemory.current
    if (overview == null) {
        EmptyState("Нет данных", "Сервер не ответил", icon = SwemoryIcons.Globe)
        return
    }
    val c = overview.counts
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Люди", c.users.toString(), "+${c.usersToday} сегодня", Modifier.weight(1f))
                StatCard("Посты", c.posts.toString(), "+${c.postsToday} сегодня", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Комментарии", c.comments.toString(), "+${c.commentsToday} сегодня", Modifier.weight(1f))
                StatCard("Реакции", c.reactions.toString(), "всего", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Жалобы", c.reports.toString(), "закрыто ${c.reportsResolved}", Modifier.weight(1f))
                StatCard("Заморожены", c.frozen.toString(), "аккаунтов", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Команда", c.staff.toString(), "модераторы и админ", Modifier.weight(1f))
                StatCard(
                    "За неделю",
                    "+${c.usersWeek} / +${c.postsWeek}",
                    "люди / посты",
                    Modifier.weight(1f),
                )
            }
        }
        if (overview.activity.isNotEmpty()) {
            item {
                SwemoryCard(corner = 22) {
                    Column(Modifier.padding(13.dp)) {
                        Text("Активность за 7 дней", color = palette.text, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot(palette.accent, "посты")
                            LegendDot(Color(0xFF8FCB88), "комментарии")
                        }
                        Spacer(Modifier.height(8.dp))
                        ActivityBars(overview.activity)
                    }
                }
            }
        }
        if (overview.topUsers.isNotEmpty()) {
            item {
                SwemoryCard(corner = 22) {
                    Column(Modifier.padding(13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Самые активные", color = palette.text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text("люди", color = palette.muted, fontSize = 9.sp, modifier = Modifier.clickable(onClick = onOpenUsers))
                        }
                        Spacer(Modifier.height(8.dp))
                        overview.topUsers.forEach { item ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SocialAvatar(item.user, 30.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.user.name.ifBlank { "@${item.user.id}" }, color = palette.text, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(Modifier.width(4.dp))
                                        RoleBadge(item.user, 11.dp)
                                    }
                                    Text("@${item.user.id}", color = palette.muted, fontSize = 8.sp)
                                }
                                Text(
                                    "${item.posts} фото · ${item.comments} комм.",
                                    color = palette.muted,
                                    fontSize = 8.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            SwemoryCard(corner = 22) {
                Column(Modifier.padding(13.dp)) {
                    Text("Последние действия", color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (overview.recent.isEmpty()) {
                        Text("Пока ничего не происходило", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        overview.recent.forEach { entry -> LogRow(entry) }
                    }
                }
            }
        }
        if (!effectiveAdmin) {
            item {
                Text(
                    "Часть действий скрыта: разработчик может ограничить права модератора.",
                    color = palette.muted,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, hint: String, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    SwemoryCard(corner = 20, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, color = palette.accent, style = MaterialTheme.typography.titleMedium)
            Text(label, color = palette.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(hint, color = palette.muted, fontSize = 8.sp)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val palette = LocalSwemory.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, color = palette.muted, fontSize = 8.sp)
    }
}

@Composable
private fun ActivityBars(activity: List<AdminActivity>) {
    val palette = LocalSwemory.current
    val maxValue = activity.maxOfOrNull { maxOf(it.posts, it.comments, 1) } ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        activity.forEach { day ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(dayLabel(day.day), color = palette.muted, fontSize = 8.sp, modifier = Modifier.width(38.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Bar(day.posts, maxValue, palette.accent)
                    Bar(day.comments, maxValue, Color(0xFF8FCB88))
                }
                Spacer(Modifier.width(6.dp))
                Text("${day.posts}/${day.comments}", color = palette.muted, fontSize = 8.sp, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun Bar(value: Int, max: Int, color: Color) {
    val palette = LocalSwemory.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.55f)),
    ) {
        if (value > 0) {
            Box(
                Modifier
                    .fillMaxWidth((value.toFloat() / max).coerceIn(0.04f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun LogRow(entry: AdminLogEntry) {
    val palette = LocalSwemory.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "${entry.actorName.ifBlank { "@${entry.actorId}" }} · ${actionLabel(entry.action)}",
                color = palette.text,
                fontSize = 10.sp,
            )
            val target = logTarget(entry)
            if (target != null) Text(target, color = palette.muted, fontSize = 8.sp)
        }
        Text(relativeTime(entry.createdAt), color = palette.muted, fontSize = 8.sp)
    }
}

@Composable
private fun ReportsTab(
    reports: List<AdminReport>,
    canResolve: Boolean,
    canDeletePosts: Boolean,
    canDeleteComments: Boolean,
    onResolve: (String) -> Unit,
    onDeleteTarget: (String, String) -> Unit,
) {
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
                        if (!report.resolved && canResolve) {
                            SmallAction("Закрыть жалобу") { onResolve(report.id) }
                        }
                        val kind = report.targetKind ?: report.targetType
                        val canDelete = if (kind == "comment") canDeleteComments else canDeletePosts
                        if (report.targetId != null && canDelete) {
                            SmallAction("Удалить") {
                                onDeleteTarget(kind, report.targetId)
                            }
                        }
                        if (!canResolve && !canDelete) {
                            Text("Только просмотр", color = palette.muted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostsTab(
    posts: List<SocialPost>,
    canDelete: Boolean,
    onDelete: (String) -> Unit,
) {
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
                    if (canDelete) {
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
}

@Composable
private fun UsersTab(
    users: List<AdminUser>,
    query: String,
    onQuery: (String) -> Unit,
    onRole: (String, String) -> Unit,
    onFreeze: (String, Boolean) -> Unit,
    isAdmin: Boolean,
    canFreeze: Boolean,
    currentId: String,
    onPermissions: (AdminUser) -> Unit,
    onRoleDialog: (AdminUser) -> Unit,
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
                                    "@${item.user.id} · ${item.posts} фото · ${item.comments} комм.",
                                    color = palette.muted,
                                    fontSize = 9.sp,
                                )
                                if (item.user.role == "moderator") {
                                    Text(
                                        if (item.user.perms.isEmpty()) "права: нет"
                                        else "права: " + item.user.perms.joinToString(", ") { permTitle(it) },
                                        color = palette.muted,
                                        fontSize = 8.sp,
                                    )
                                }
                            }
                            if (item.user.frozen) Text("заморожен", color = Color(0xFFE08B7A), fontSize = 8.sp)
                        }
                        val isSelf = item.user.id.equals(currentId, ignoreCase = true)
                        if (!isSelf && (isAdmin || canFreeze)) {
                            Spacer(Modifier.height(7.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isAdmin) {
                                    SmallAction("Роль") { onRoleDialog(item) }
                                }
                                if (isAdmin && item.user.role == "moderator") {
                                    SmallAction("Права") { onPermissions(item) }
                                }
                                if (canFreeze && item.user.role != "admin" && (isAdmin || item.user.role != "moderator")) {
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
}

@Composable
private fun PermissionsDialog(
    user: AdminUser,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val palette = LocalSwemory.current
    var selected by remember(user.user.id) { mutableStateOf(user.user.perms.toSet()) }
    SwemoryDialog(
        onDismiss = onDismiss,
        title = "Права модератора",
        subtitle = "@${user.user.id}",
    ) {
        moderatorPerms.forEach { def ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        selected = if (def.key in selected) selected - def.key else selected + def.key
                    }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(def.title, color = palette.text, style = MaterialTheme.typography.bodyMedium)
                    Text(def.hint, color = palette.muted, fontSize = 9.sp)
                }
                Switch(
                    checked = def.key in selected,
                    onCheckedChange = { on ->
                        selected = if (on) selected + def.key else selected - def.key
                    },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction("Всё") { selected = moderatorPerms.map { it.key }.toSet() }
            SmallAction("Ничего") { selected = emptySet() }
        }
        Spacer(Modifier.height(12.dp))
        AccentButton(
            "Сохранить",
            modifier = Modifier.fillMaxWidth(),
            onClick = { onSave(selected.toList()) },
        )
    }
}

@Composable
private fun RoleDialog(
    user: AdminUser,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val palette = LocalSwemory.current
    SwemoryDialog(
        onDismiss = onDismiss,
        title = "Роль пользователя",
        subtitle = "@${user.user.id}",
    ) {
        listOf(
            "user" to "Пользователь",
            "star" to "Со звёздочкой",
            "moderator" to "Модератор",
        ).forEach { (role, label) ->
            val active = user.user.role == role
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) palette.surfaceHigh.copy(alpha = 0.7f) else Color.Transparent)
                    .clickable { onPick(role) }
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                if (active) Text("сейчас", color = palette.accent, fontSize = 9.sp)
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
    val c = overview.counts
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwemoryCard {
            Column(Modifier.padding(14.dp)) {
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
            }
        }
        SwemoryCard {
            Column(Modifier.padding(14.dp)) {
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
            }
        }
        SwemoryCard {
            Column(Modifier.padding(14.dp)) {
                Text("Счётчики", color = palette.text, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                CounterRow("Пользователи", c.users)
                CounterRow("Посты", c.posts)
                CounterRow("Комментарии", c.comments)
                CounterRow("Реакции", c.reactions)
                CounterRow("Открытые жалобы", c.reports)
                CounterRow("Закрытые жалобы", c.reportsResolved)
                CounterRow("Замороженные", c.frozen)
                CounterRow("Команда", c.staff)
                CounterRow("Новые за сегодня", c.usersToday + c.postsToday + c.commentsToday)
                CounterRow("Новые за неделю", c.usersWeek + c.postsWeek + c.commentsWeek)
            }
        }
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

private fun dayLabel(ms: Long): String =
    Instant.ofEpochMilli(ms)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd.MM"))

private fun actionLabel(action: String): String = when (action) {
    "freeze" -> "заморозка аккаунта"
    "unfreeze" -> "разморозка аккаунта"
    "role" -> "смена роли"
    "perms" -> "изменение прав"
    "post_delete" -> "удалён пост"
    "comment_delete" -> "удалён комментарий"
    "report_resolve" -> "закрыта жалоба"
    else -> action
}

private fun logTarget(entry: AdminLogEntry): String? {
    val target = entry.target ?: return null
    return when (entry.action) {
        "role", "perms" -> "@" + target.substringBefore(':')
        "freeze", "unfreeze" -> "@$target"
        else -> "#" + target.take(8)
    }
}
