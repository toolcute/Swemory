package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.BuildConfig
import com.toolcute.swemory.R
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.SectionTitle
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryLogo
import com.toolcute.swemory.ui.components.SwemorySwitch
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.ui.theme.SwemoryFont
import com.toolcute.swemory.ui.theme.SwemoryThemes
import com.toolcute.swemory.ui.theme.normalizeThemeId
import com.toolcute.swemory.util.ShareHelper
import com.toolcute.swemory.util.UpdateChecker
import com.toolcute.swemory.util.UpdateInfo
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onRegister: () -> Unit,
    onOpenRules: () -> Unit,
    onStartTour: () -> Unit,
) {
    val palette = LocalSwemory.current
    val lang = LocalLang.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val feedNode by viewModel.feedNode.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 30.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton(
                icon = SwemoryIcons.ArrowBack,
                contentDescription = "Назад",
                onClick = onBack,
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Настройки", "Settings", "設定"), color = palette.text, style = MaterialTheme.typography.displayMedium)
                Text(tr("Сделайте Swemory своим", "Make Swemory yours", "Swemoryを自分好みに"), color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            }
            GlassPill {
                Text("v${BuildConfig.VERSION_NAME}", color = palette.muted, style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Тема", "Theme", "テーマ"))
        Spacer(Modifier.height(4.dp))
        Text(
            tr("Три настроения интерфейса. Тема даёт +2 % к своему вайбу.", "Three interface moods. A theme gives +2% to its vibe.", "3つのテーマ。テーマは雰囲気に+2%。"),
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column {
                SwemoryThemes.forEachIndexed { index, theme ->
                    val selected = normalizeThemeId(settings.themeId) == theme.id
                    val swatch = if (theme.id == 1 && normalizeThemeId(settings.themeId) == 1) palette else theme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setTheme(theme.id) }
                            .background(if (selected) palette.accent.copy(alpha = 0.09f) else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(swatch.bg).border(1.dp, swatch.border, CircleShape))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(swatch.surface).border(1.dp, swatch.border, CircleShape))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(swatch.accent))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(theme.title, color = palette.text, style = MaterialTheme.typography.titleMedium)
                            Text(
                                when (theme.id) {
                                    1 -> "системные цвета и тема"
                                    2 -> "зелёная тёмная палитра"
                                    else -> "тёплая тёмная палитра"
                                },
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (selected) {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape).background(palette.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    if (index != SwemoryThemes.lastIndex) {
                        HorizontalDivider(color = palette.border.copy(alpha = 0.4f))
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Шрифт", "Font", "フォント"))
        Spacer(Modifier.height(4.dp))
        Text(
            tr("Плотность букв. Новый шрифт включён по умолчанию и меняется сразу.", "Letter density. The new font is on by default and applies instantly.", "文字の密度。新しいフォントは既定で有効です。"),
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FontChoiceCard(
                    label = "Старый",
                    family = SwemoryFont,
                    weight = FontWeight.Normal,
                    selected = settings.fontChoice == 0,
                    onClick = { viewModel.setFontChoice(0) },
                    modifier = Modifier.weight(1f),
                )
                FontChoiceCard(
                    label = "Обычный",
                    family = SwemoryFont,
                    weight = FontWeight.ExtraBold,
                    selected = settings.fontChoice == 1,
                    onClick = { viewModel.setFontChoice(1) },
                    modifier = Modifier.weight(1f),
                )
                FontChoiceCard(
                    label = "Системный",
                    family = FontFamily.Default,
                    weight = FontWeight.Bold,
                    selected = settings.fontChoice == 2,
                    onClick = { viewModel.setFontChoice(2) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Любимый цвет", "Favourite colour", "好きな色"))
        Spacer(Modifier.height(4.dp))
        Text(
            tr("Даёт +5 % к шансу вайба этого цвета. Вместе с темой бонусы складываются.", "Gives +5% to this colour vibe. Bonuses stack with the theme.", "この色の雰囲気に+5%。テーマと重複します。"),
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(12.dp)) {
                Vibes.all.chunked(5).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        row.forEach { vibe ->
                            val selected = settings.favouriteVibeId == vibe.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) palette.accent.copy(alpha = 0.13f) else Color.Transparent)
                                    .border(
                                        if (selected) 1.dp else 0.dp,
                                        if (selected) palette.accent.copy(alpha = 0.6f) else Color.Transparent,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .clickable { viewModel.setFavouriteVibe(vibe.id) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                VibeDot(vibe.id, 26)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    vibeName(vibe.id),
                                    color = if (selected) palette.text else palette.muted,
                                    fontSize = 9.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Язык", "Language", "言語"))
        Spacer(Modifier.height(4.dp))
        Text(
            tr("Интерфейс и переводы постов.", "Interface language and post translation.", "表示言語と投稿の翻訳。"),
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Row(Modifier.fillMaxWidth().padding(9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                LanguageChip("ru", tr("Русский", "Russian", "ロシア語"), settings.language, Modifier.weight(1f)) { viewModel.setLanguage("ru") }
                LanguageChip("en", "English", settings.language, Modifier.weight(1f)) { viewModel.setLanguage("en") }
                LanguageChip("ja", "日本語", settings.language, Modifier.weight(1f)) { viewModel.setLanguage("ja") }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Аккаунты", "Accounts", "アカウント"))
        Spacer(Modifier.height(4.dp))
        Text(
            tr(
                "До ${account.maxAccounts} аккаунтов на этом устройстве. Переключение не удаляет локальные фото.",
                "Up to ${account.maxAccounts} accounts on this device. Switching keeps local photos.",
                "この端末では最大${account.maxAccounts}アカウント。切り替えてもローカル写真は残ります。",
            ),
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column {
                if (account.accounts.isEmpty()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(tr("Гостевой режим", "Guest mode", "ゲストモード"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                        Text(
                            tr("Публикации и комментарии станут доступны после регистрации.", "Publishing and comments need an account.", "投稿とコメントには登録が必要です。"),
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        AccentButton(tr("Зарегистрироваться", "Sign up", "登録する"), modifier = Modifier.fillMaxWidth(), onClick = onRegister)
                    }
                } else {
                    account.accounts.forEachIndexed { index, record ->
                        val active = index == account.activeIndex
                        val socialUser = com.toolcute.swemory.data.social.SocialUser(
                            id = record.userId,
                            name = record.name,
                            role = record.role,
                            verified = record.verified,
                            frozen = record.frozen,
                            avatarUrl = record.avatarUrl,
                            headerUrl = record.headerUrl,
                            createdAt = 0L,
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(if (active) palette.accent.copy(alpha = 0.1f) else Color.Transparent)
                                .clickable { if (!active) viewModel.switchAccount(index) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            com.toolcute.swemory.ui.components.SocialAvatar(socialUser, 36.dp)
                            Spacer(Modifier.size(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(record.name.ifBlank { "@${record.userId}" }, color = palette.text, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.size(4.dp))
                                    com.toolcute.swemory.ui.components.RoleBadge(socialUser, 13.dp)
                                }
                                Text("@${record.userId}", color = palette.accent, fontSize = 10.sp)
                            }
                            if (active) {
                                Box(
                                    Modifier.size(24.dp).clip(CircleShape).background(palette.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                                }
                            } else {
                                Text(
                                    tr("Войти", "Switch", "切替"),
                                    color = palette.muted,
                                    fontSize = 9.sp,
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                            Icon(
                                SwemoryIcons.Close,
                                contentDescription = tr("Убрать", "Remove", "削除"),
                                tint = palette.muted,
                                modifier = Modifier.size(15.dp).clickable { viewModel.removeAccount(index) },
                            )
                        }
                        if (index != account.accounts.lastIndex) {
                            HorizontalDivider(color = palette.border.copy(alpha = 0.4f))
                        }
                    }
                    if (account.canAddAccount) {
                        Row(
                            Modifier.fillMaxWidth().clickable(onClick = onRegister).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(SwemoryIcons.Person, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.size(9.dp))
                            Text(
                                tr("Добавить аккаунт", "Add account", "アカウントを追加"),
                                color = palette.accent,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Документы", "Documents", "ドキュメント"))
        Spacer(Modifier.height(8.dp))
        SwemoryCard(modifier = Modifier.clickable(onClick = onOpenRules)) {
            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Shield, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        tr("Правила и Пользовательское соглашение", "Rules and User Agreement", "ルールと利用規約"),
                        color = palette.text,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        tr("Контент, модерация, жалобы и данные", "Content, moderation, reports and data", "コンテンツ・モデレーション・通報・データ"),
                        color = palette.muted,
                        fontSize = 10.sp,
                    )
                }
                Text("→", color = palette.accent, fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("Экскурсия", "Tour", "ツアー"))
        Spacer(Modifier.height(8.dp))
        SwemoryCard(modifier = Modifier.clickable(onClick = onStartTour)) {
            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Person, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Расскажи о функциях Swemory", "Tell me about Swemory", "Swemoryの機能を教えて"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                    Text(tr("Короткая экскурсия по всем вкладкам", "A short tour of every tab", "すべてのタブを短く案内"), color = palette.muted, fontSize = 10.sp)
                }
                Text("→", color = palette.accent, fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle(tr("О приложении", "About", "アプリについて"))
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SwemoryLogo(size = 46)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Swemory", color = palette.text, style = MaterialTheme.typography.titleLarge)
                        Text("Sweet Memory · версия ${BuildConfig.VERSION_NAME}", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    tr("Квадратные воспоминания в сверхнизком разрешении. Меньше места, больше чувств. Всё хранится только на этом устройстве.", "Square memories in ultra-low resolution. Less space, more feeling. Everything is stored on this device.", "超低解像度の正方形の思い出。容量より気持ち。すべてこの端末に保存されます。"),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("Удалить можно 5 воспоминаний в неделю.", "You can delete 5 memories per week.", "週に5つの思い出を削除できます。"),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                AccentButton(
                    text = if (checking) tr("Проверяем обновления...", "Checking for updates...", "アップデートを確認中...") else tr("Проверить обновления", "Check for updates", "アップデートを確認"),
                    modifier = Modifier.fillMaxWidth(),
                    icon = SwemoryIcons.Refresh,
                    enabled = !checking,
                    onClick = {
                        scope.launch {
                            checking = true
                            checkError = null
                            update = null
                            val result = UpdateChecker.check()
                            checking = false
                            checked = true
                            result.onSuccess { info ->
                                if (UpdateChecker.isNewer(info.version)) {
                                    update = info
                                    viewModel.clearUpdateSnooze()
                                } else {
                                    update = info.copy(version = "")
                                }
                            }.onFailure {
                                checkError = it.message ?: trFor(lang, "Не удалось проверить обновления", "Could not check for updates", "アップデートを確認できませんでした")
                            }
                        }
                    },
                )
                if (checked && checkError == null) {
                    Spacer(Modifier.height(10.dp))
                    if (update?.version.isNullOrBlank()) {
                        Text(
                            "У вас последняя версия. Можно спокойно идти снимать.",
                            color = palette.accent,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else if (update != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.accent.copy(alpha = 0.11f))
                                .padding(12.dp),
                        ) {
                            Text(
                                "Доступна версия ${update!!.version}",
                                color = palette.text,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (update!!.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    update!!.notes.take(260),
                                    color = palette.muted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 5,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            AccentButton(
                                text = trFor(lang, "Скачать обновление", "Download update", "アップデートをダウンロード"),
                                icon = SwemoryIcons.Refresh,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    ShareHelper.openUrl(context, update!!.releaseUrl)
                                },
                            )

                        }
                    }
                }
                if (checkError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(checkError!!, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(palette.surfaceHigh.copy(alpha = 0.7f))
                        .clickable { ShareHelper.openUrl(context, "https://github.com/toolcute/Swemory") }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("GitHub", color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(SwemoryIcons.External, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Сделано с любовью к маленьким кадрам.",
            color = palette.muted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun LanguageChip(
    code: String,
    label: String,
    selected: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    val active = selected == code
    Text(
        label,
        color = if (active) palette.onAccent else palette.text,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(if (active) palette.accent else palette.surfaceHigh.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

@Composable
private fun FontChoiceCard(
    label: String,
    family: FontFamily,
    weight: FontWeight,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.13f) else palette.surfaceHigh.copy(alpha = 0.45f))
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) palette.accent.copy(alpha = 0.7f) else palette.border.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Аа",
            color = if (selected) palette.accent else palette.text,
            fontFamily = family,
            fontWeight = weight,
            fontSize = 25.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (selected) palette.text else palette.muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
