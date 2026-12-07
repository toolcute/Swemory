package com.toolcute.swemory.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush as GraphicsBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.R
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.UserProfile
import com.toolcute.swemory.data.social.SocialUser
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.image.AvatarStore
import com.toolcute.swemory.image.CardPalette
import com.toolcute.swemory.image.ProfileCardRenderer
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.MemoryStats
import com.toolcute.swemory.ui.TopStat
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.AvatarImage
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.KeyValueRow
import com.toolcute.swemory.ui.components.PhotoChooserDialog
import com.toolcute.swemory.ui.components.MyTrinketsDialog
import com.toolcute.swemory.ui.components.PostDetailDialog
import com.toolcute.swemory.ui.components.ShopDialog
import com.toolcute.swemory.ui.components.TrinketBoard
import com.toolcute.swemory.ui.components.TrinketInfoDialog
import com.toolcute.swemory.ui.components.RoleBadge
import com.toolcute.swemory.ui.components.SocialAvatar
import com.toolcute.swemory.ui.components.SectionTitle
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.components.VibeIcon
import com.toolcute.swemory.ui.formatShortDay
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenModeration: () -> Unit,
    onRegister: () -> Unit,
) {
    val palette = LocalSwemory.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val trinkets by viewModel.trinkets.collectAsStateWithLifecycle()
    val deletion by viewModel.deletion.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val myPublicPosts by viewModel.myPublicPosts.collectAsStateWithLifecycle()
    val stats = remember(memories) { viewModel.computeStats(memories) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.refreshMyPublicPosts(); viewModel.refreshMe() }

    var showShare by remember { mutableStateOf(false) }
    var showName by remember { mutableStateOf(false) }
    var showAvatarMenu by remember { mutableStateOf(false) }
    var showPhotoPicker by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showHeaderPicker by remember { mutableStateOf(false) }
    var showTrinkets by remember { mutableStateOf(false) }
    var showShop by remember { mutableStateOf(false) }
    var boardInfo by remember { mutableStateOf<Int?>(null) }
    var openPublicPost by remember { mutableStateOf<String?>(null) }
    val socialUser = remember(account, profile) {
        SocialUser(
            id = account.userId ?: profile.idWord,
            name = profile.name,
            role = account.role,
            verified = account.verified,
            frozen = account.frozen,
            avatarUrl = account.avatarUrl,
            headerUrl = account.headerUrl,
            createdAt = profile.firstLaunch,
        )
    }
    var sharing by remember { mutableStateOf(false) }
    var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 150.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SWEET MEMORY",
                    color = palette.accent,
                    fontSize = 9.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Memory of Me",
                    color = palette.text,
                    style = MaterialTheme.typography.displayLarge,
                )
            }
            IconCircleButton(SwemoryIcons.Settings, "Настройки", onClick = onOpenSettings)
        }
        Spacer(Modifier.height(16.dp))

        SwemoryCard(corner = 30) {
            Box(Modifier.fillMaxWidth().height(158.dp)) {
                key(account.activeSpaceKey, account.headerUrl, profile.headerPhotoId, profile.defaultHeader) {
                    HeaderBanner(
                        profile = profile,
                        memories = memories,
                        remoteHeader = account.headerUrl,
                        onClick = { showHeaderMenu = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp)
                        .clickable { showAvatarMenu = true },
                ) {
                    key(account.activeSpaceKey, account.avatarUrl, profile.avatarPhotoId, profile.avatarPath) {
                        AvatarImage(profile = profile, memories = memories, size = 96, remoteUrl = account.avatarUrl)
                    }
                }
            }
            Column(Modifier.padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.name.ifBlank { tr("Без имени", "No name", "名前なし") },
                                color = palette.text,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Spacer(Modifier.size(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceHigh)
                                    .clickable {
                                        nameDraft = profile.name
                                        showName = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(SwemoryIcons.Edit, contentDescription = tr("Изменить имя", "Edit name", "名前を変更"), tint = palette.muted, modifier = Modifier.size(12.dp))
                            }
                            Spacer(Modifier.size(5.dp))
                            RoleBadge(socialUser, 16.dp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "@${account.userId ?: profile.idWord}",
                                color = palette.accent,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Spacer(Modifier.size(5.dp))
                            if (!account.isRegistered) {
                                Text(tr(tr("гостевой режим", "guest mode", "ゲストモード"), "guest mode", "ゲストモード"), color = palette.muted, fontSize = 9.sp)
                            } else {
                                Icon(SwemoryIcons.Lock, contentDescription = null, tint = palette.muted, modifier = Modifier.size(10.dp))
                                Spacer(Modifier.size(3.dp))
                                Text(tr(tr("ID не меняется", "ID is permanent", "IDは変更できません"), "ID is permanent", "IDは変更できません"), color = palette.muted, fontSize = 10.sp)
                            }
                        }
                    }
                    IconCircleButton(
                        icon = SwemoryIcons.Share,
                        contentDescription = tr("Поделиться профилем", "Share profile", "プロフィールを共有"),
                        onClick = { showShare = true },
                    )
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    ProfileMetric(stats.total.toString(), tr("воспоминаний", "memories", "思い出"), Modifier.weight(1f))
                    ProfileMetric(progress.level.toString(), tr("уровень", "level", "レベル"), Modifier.weight(1f))
                    ProfileMetric(formatShortDay(profile.firstLaunch), tr("первый день", "first day", "最初の日"), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(SwemoryIcons.Experience, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("${progress.experience} XP", color = palette.accent, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.weight(1f))
                    Text(com.toolcute.swemory.ui.i18n.coinText(progress.coinsCents), color = palette.accent, style = MaterialTheme.typography.labelLarge)
                }
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(palette.surfaceHigh)) {
                    Box(
                        Modifier
                            .fillMaxWidth(com.toolcute.swemory.data.Levels.levelProgress(progress.experience))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                Spacer(Modifier.height(16.dp))
                AccentButton(
                    text = tr("Мои безделушки!!", "My trinkets!!", "私のトリンケット!!"),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showTrinkets = true },
                )
                Spacer(Modifier.height(14.dp))
            }
        }

        Spacer(Modifier.height(14.dp))
        TrinketBoard(
            items = trinkets.board,
            showShop = false,
            onTap = { boardInfo = it },
            emptyText = tr("Здесь появятся твои безделушки", "Your trinkets will live here", "ここにトリンケットが並びます"),
        )

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileActionCard(
                title = tr("Статистика", "Statistics", "統計"),
                subtitle = tr("Дни, часы, города и вайбы", "Days, hours, places and vibes", "日・時間・場所・雰囲気"),
                icon = SwemoryIcons.Calendar,
                onClick = onOpenStats,
                modifier = Modifier.weight(1f),
            )
            ProfileActionCard(
                title = tr("Магазин", "Shop", "ショップ"),
                subtitle = tr("Безделушки и крутки", "Trinkets and pulls", "トリンケットとガチャ"),
                icon = SwemoryIcons.Store,
                onClick = { showShop = true },
                modifier = Modifier.weight(1f),
            )
        }

        if (account.isStaff) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenModeration)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Shield, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Панель модерации", "Moderation panel", "モデレーションパネル"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text(tr("Жалобы, посты, роли и состояние сервера", "Reports, posts, roles and server status", "通報・投稿・役割・サーバー状態"), color = palette.muted, fontSize = 10.sp)
                }
                Text("→", color = palette.accent, fontSize = 18.sp)
            }
        }

        if (!account.isRegistered) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.accent.copy(alpha = 0.1f))
                    .clickable(onClick = onRegister)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SwemoryIcons.Sparkle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Зарегистрироваться", color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text("Открыть Memory List, публикации и комментарии", color = palette.muted, fontSize = 10.sp)
                }
                Text("→", color = palette.accent, fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Мои публикации", "My posts", "私の投稿"))
        Spacer(Modifier.height(10.dp))
        if (!account.isRegistered) {
            Text(
                tr("Публичная витрина появится после регистрации.", "Your public showcase appears after registration.", "登録後に公開ショーケースが表示されます。"),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (myPublicPosts.isEmpty()) {
            Text(
                tr("Пока пусто. Выбери фото в Pantry и опубликуй его в Memory List.", "Nothing yet. Pick a photo in Pantry and publish it to Memory List.", "まだ何もありません。Pantryの写真をMemory Listに投稿してください。"),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            myPublicPosts.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { post ->
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.surfaceHigh)
                                .clickable { openPublicPost = post.id },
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

        Spacer(Modifier.height(18.dp))
        Text(
            "by CuteTool!!!",
            color = palette.muted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }

    if (showTrinkets) {
        MyTrinketsDialog(
            viewModel = viewModel,
            onDismiss = { showTrinkets = false },
            onOpenShop = { showTrinkets = false; showShop = true },
        )
    }

    if (showShop) {
        ShopDialog(viewModel = viewModel, onDismiss = { showShop = false })
    }

    boardInfo?.let { id ->
        TrinketInfoDialog(
            id = id,
            owned = trinkets.owned,
            obtainedAt = trinkets.obtainedAt,
            customName = trinkets.customNames[id].orEmpty(),
            canEdit = false,
            onDismiss = { boardInfo = null },
        )
    }

    if (showShare) {
        ShareProfileDialog(
            profile = profile,
            stats = stats,
            level = progress.level,
            memories = memories,
            remoteHeader = account.headerUrl,
            sharing = sharing,
            onDismiss = { showShare = false },
            onShare = {
                scope.launch {
                    sharing = true
                    val bitmap = withContext(Dispatchers.Default) {
                        renderProfileCard(context, profile, stats, memories, palette, progress.level)
                    }
                    ShareHelper.shareProfileCard(context, bitmap, profile.idWord)
                    bitmap.recycle()
                    sharing = false
                }
            },
        )
    }

    if (showName) {
        SwemoryDialog(
            onDismiss = { showName = false },
            title = "Ваше имя",
            subtitle = "Его можно менять когда угодно",
        ) {
            OutlinedTextField(
                value = nameDraft,
                onValueChange = { if (it.length <= 24) nameDraft = it },
                singleLine = true,
                placeholder = { Text("Например, Аня", color = palette.muted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    cursorColor = palette.accent,
                    focusedContainerColor = palette.surfaceHigh.copy(alpha = 0.4f),
                    unfocusedContainerColor = palette.surfaceHigh.copy(alpha = 0.4f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            AccentButton(
                text = "Сохранить",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    viewModel.setName(nameDraft)
                    showName = false
                },
            )
        }
    }

    if (showAvatarMenu) {
        SwemoryCenterCard(
            onDismiss = { showAvatarMenu = false },
            title = "Аватар",
            subtitle = "Фото из пантри",
        ) {
            AvatarOption(
                icon = SwemoryIcons.Camera,
                title = "Из воспоминаний",
                subtitle = "Выберите любой готовый кадр",
                onClick = {
                    showAvatarMenu = false
                    showPhotoPicker = true
                },
            )
            if (profile.hasCustomAvatar) {
                Spacer(Modifier.height(10.dp))
                AvatarOption(
                    icon = SwemoryIcons.Lock,
                    title = "Убрать аватар",
                    subtitle = "Вернётся буква из вашего ID",
                    onClick = {
                        viewModel.clearAvatar()
                        showAvatarMenu = false
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showPhotoPicker) {
        PhotoChooserDialog(
            memories = memories,
            onDismiss = { showPhotoPicker = false },
            onSelect = { memory ->
                viewModel.usePhotoAsAvatar(memory.id)
                showPhotoPicker = false
            },
        )
    }

    if (showHeaderMenu) {
        SwemoryCenterCard(
            onDismiss = { showHeaderMenu = false },
            title = "Шапка профиля",
            subtitle = "Кадр, который встречает вас в профиле",
        ) {
            AvatarOption(
                icon = SwemoryIcons.Pantry,
                title = "Из воспоминаний",
                subtitle = "Выберите готовый кадр из пантри",
                onClick = {
                    showHeaderMenu = false
                    showHeaderPicker = true
                },
            )
            Spacer(Modifier.height(10.dp))
            AvatarOption(
                icon = SwemoryIcons.Camera,
                title = "Снять новое фото",
                subtitle = "Камера откроется сразу для шапки",
                onClick = {
                    showHeaderMenu = false
                    viewModel.requestHeaderCapture()
                    onOpenCamera()
                },
            )
            Spacer(Modifier.height(10.dp))
            AvatarOption(
                icon = SwemoryIcons.RandomPhoto,
                title = "Случайный фон",
                subtitle = "Один из трёх тёплых кадров Swemory",
                onClick = {
                    viewModel.randomizeDefaultHeader()
                    showHeaderMenu = false
                },
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showHeaderPicker) {
        PhotoChooserDialog(
            memories = memories,
            title = "Кадр для шапки",
            subtitle = "Он станет фоном профиля",
            onDismiss = { showHeaderPicker = false },
            onSelect = { memory ->
                viewModel.setHeaderPhoto(memory.id)
                showHeaderPicker = false
            },
        )
    }


    if (openPublicPost != null) {
        PostDetailDialog(
            postId = openPublicPost!!,
            viewModel = viewModel,
            onDismiss = { openPublicPost = null },
            onOpenAuthor = { openPublicPost = null },
        )
    }


}

@Composable
private fun ProfileActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    SwemoryCard(modifier = modifier.then(Modifier.clickable(onClick = onClick))) {
        Column(Modifier.padding(14.dp)) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, color = palette.text, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = palette.muted, fontSize = 10.sp, maxLines = 2)
        }
    }
}

@Composable
private fun HeaderBanner(
    profile: UserProfile,
    memories: List<MemoryEntity>,
    remoteHeader: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Box(modifier.background(palette.surfaceHigh)) {
        HeaderPhoto(
            profile = profile,
            memories = memories,
            remoteHeader = remoteHeader,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.35f),
                    ),
                ),
        )
        GlassPill(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            onClick = onClick,
        ) {
            Icon(
                SwemoryIcons.Camera,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.size(5.dp))
            Text(
                tr("Шапка", "Header", "ヘッダー"),
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun HeaderPhoto(
    profile: UserProfile,
    memories: List<MemoryEntity>,
    remoteHeader: String? = null,
    modifier: Modifier = Modifier,
) {
    val photoPath = remember(profile.headerPhotoId, memories) {
        profile.headerPhotoId?.let { id -> memories.firstOrNull { it.id == id }?.filePath }
    }
    if (photoPath != null) {
        AsyncImage(
            model = File(photoPath),
            contentDescription = "Шапка профиля",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else if (!remoteHeader.isNullOrBlank()) {
        AsyncImage(
            model = remoteHeader,
            contentDescription = "Шапка профиля",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(defaultHeaderRes(profile.defaultHeader)),
            contentDescription = "Шапка профиля",
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

private fun defaultHeaderRes(index: Int): Int = when (index.mod(3)) {
    0 -> R.drawable.header_prim1
    1 -> R.drawable.header_prim2
    else -> R.drawable.header_prim3
}

@Composable
private fun ProfileMetric(value: String, label: String, modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = palette.text, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(2.dp))
        Text(label, color = palette.muted, fontSize = 10.sp)
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    SwemoryCard(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(5.dp))
                Text(label, color = palette.muted, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                color = palette.text,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(detail, color = palette.muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        }
    }
}

@Composable
private fun AvatarOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surfaceHigh.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ShareProfileDialog(
    profile: UserProfile,
    stats: MemoryStats,
    level: Int,
    memories: List<MemoryEntity>,
    remoteHeader: String? = null,
    sharing: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
) {
    val palette = LocalSwemory.current
    SwemoryDialog(
        onDismiss = onDismiss,
        title = "Карточка профиля",
        subtitle = "Так вас увидят другие",
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.surfaceHigh),
        ) {
            Column {
                Box(Modifier.fillMaxWidth().height(84.dp)) {
                    HeaderPhoto(
                        profile = profile,
                        memories = memories,
                        remoteHeader = remoteHeader,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.35f),
                                ),
                            ),
                    )
                }
                Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    Box(Modifier.offset(y = (-30).dp)) {
                        AvatarImage(profile = profile, memories = memories, size = 68)
                    }
                    Text(
                        profile.name.ifBlank { tr("Без имени", "No name", "名前なし") },
                        color = palette.text,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.offset(y = (-20).dp),
                    )
                    Text(
                        "@${profile.idWord}",
                        color = palette.accent,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.offset(y = (-20).dp),
                    )
                    Row(Modifier.fillMaxWidth().offset(y = (-12).dp)) {
                        ProfileMetric(stats.total.toString(), tr("воспоминаний", "memories", "思い出"), Modifier.weight(1f))
                        ProfileMetric(level.toString(), tr("уровень", "level", "レベル"), Modifier.weight(1f))
                        ProfileMetric(formatShortDay(profile.firstLaunch), tr("первый день", "first day", "最初の日"), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VibeDot(stats.topVibe?.vibeId ?: 0, 15)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "чаще всего: ${stats.topVibe?.let { vibeName(it.vibeId) } ?: "пока нет"}",
                            color = palette.muted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Spacer(Modifier.weight(1f))
                        Text("by Swemory", color = palette.muted, fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AccentButton(
            text = if (sharing) "Готовим карточку..." else "Поделиться карточкой",
            modifier = Modifier.fillMaxWidth(),
            icon = SwemoryIcons.Share,
            enabled = !sharing,
            onClick = onShare,
        )
    }
}

private fun renderProfileCard(
    context: android.content.Context,
    profile: UserProfile,
    stats: MemoryStats,
    memories: List<MemoryEntity>,
    palette: com.toolcute.swemory.ui.theme.SwemoryPalette,
    level: Int,
): Bitmap {
    val avatar: Bitmap? = when {
        profile.avatarPhotoId != null -> {
            val path = memories.firstOrNull { it.id == profile.avatarPhotoId }?.filePath
            path?.let { BitmapFactory.decodeFile(it) }
        }
        profile.avatarPath != null -> AvatarStore.load(profile.avatarPath)
        else -> null
    }
    val cardPalette = CardPalette(
        bg = palette.bg.toArgb(),
        surface = palette.surface.toArgb(),
        text = palette.text.toArgb(),
        muted = palette.muted.toArgb(),
        accent = palette.accent.toArgb(),
        accent2 = palette.accentSoft.toArgb(),
        onAccent = palette.onAccent.toArgb(),
    )
    val header: Bitmap? = if (profile.headerPhotoId != null) {
        val path = memories.firstOrNull { it.id == profile.headerPhotoId }?.filePath
        path?.let { BitmapFactory.decodeFile(it) }
    } else {
        BitmapFactory.decodeResource(context.resources, defaultHeaderRes(profile.defaultHeader))
    }
    val result = ProfileCardRenderer.render(
        context = context,
        profile = profile,
        memories = stats.total,
        level = level,
        topVibe = stats.topVibe?.let { Vibes.byId(it.vibeId).title } ?: "пока нет",
        palette = cardPalette,
        avatar = avatar,
        header = header,
    )
    if (header != null && header !== avatar) header.recycle()
    avatar?.recycle()
    return result
}
