package com.toolcute.swemory.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.ui.draw.blur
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.BuildConfig
import com.toolcute.swemory.data.social.SocialException
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryDialog
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    viewModel: MainViewModel,
    onDone: () -> Unit,
    onBack: (() -> Unit)? = null,
    initialRegister: Boolean = false,
) {
    val palette = LocalSwemory.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiLang = LocalLang.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(if (initialRegister) WelcomeMode.Register else WelcomeMode.Intro) }
    var candidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var displayId by remember { mutableStateOf<String?>(null) }
    var rolling by remember { mutableStateOf(false) }
    var keepOldId by remember { mutableStateOf(!account.isRegistered) }
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var password by remember { mutableStateOf("") }
    var passwordAgain by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showGuestConfirm by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var loginMode by remember { mutableStateOf(false) }
    var loginId by remember { mutableStateOf(profile.idWord) }
    var showRules by remember { mutableStateOf(false) }
    var acceptedRules by remember { mutableStateOf(false) }

    suspend fun loadCandidates() {
        error = null
        try {
            val (ids, _) = viewModel.socialCandidates()
            candidates = ids
            selectedId = ids.firstOrNull()
            displayId = ids.firstOrNull()
        } catch (e: SocialException) {
            error = if (e.code == "network") "Основной сервер не отвечает. Можно войти позже или пока побыть гостем."
            else "Не удалось получить @ID. Попробуй ещё."
        }
    }

    LaunchedEffect(Unit) { viewModel.probeServer {} }

    LaunchedEffect(mode) {
        if (mode == WelcomeMode.Register && candidates.isEmpty()) loadCandidates()
    }

    LaunchedEffect(rolling, candidates) {
        if (!rolling || candidates.isEmpty()) return@LaunchedEffect
        repeat(16) { step ->
            displayId = candidates[step % candidates.size]
            delay(72)
        }
        displayId = selectedId ?: candidates.first()
        rolling = false
    }

    fun submitRegister() {
        if (busy) return
        if (!acceptedRules) {
            error = "Примите Правила и Пользовательское соглашение"
            return
        }
        val chosenName = name.trim()
        if (chosenName.isBlank()) {
            error = "Как тебя зовут?"
            return
        }
        if (password.length < 6) {
            error = "Пароль от 6 символов"
            return
        }
        if (password != passwordAgain) {
            error = "Пароли не совпали"
            return
        }
        val requested = if (keepOldId && profile.idWord.isNotBlank()) profile.idWord else selectedId
        busy = true
        error = null
        scope.launch {
            try {
                val result = viewModel.socialRegister(chosenName, password, requested)
                viewModel.refreshFeed()
                viewModel.retrySyncProfileImages()
                busy = false
                successMessage = trFor(
                    uiLang,
                    "Готово! Твой неизменяемый @${result.user.id}",
                    "Done! Your permanent @${result.user.id}",
                    "完了！あなたの@${result.user.id}は永久です。",
                )
            } catch (e: SocialException) {
                busy = false
                error = when (e.code) {
                    "id_taken" -> "Старый @${profile.idWord} уже занят. Выбери новый ID."
                    "id_reserved" -> trFor(uiLang, "Этот @ID зарезервирован.", "That @ID is reserved.", "その@IDは予約されています。")
                    "weak_password" -> "Пароль слишком короткий."
                    "network" -> "Сервер не отвечает. Попробуй ещё раз."
                    "primary_required" -> "Регистрация временно недоступна."
                    else -> "Не получилось: ${e.code}"
                }
            } catch (e: Exception) {
                busy = false
                error = "Не получилось зарегистрироваться"
            }
        }
    }

    fun submitLogin() {
        if (busy) return
        if (loginId.isBlank() || password.isBlank()) {
            error = "Введи @ID и пароль"
            return
        }
        busy = true
        error = null
        scope.launch {
            try {
                viewModel.socialLogin(loginId.trim().removePrefix("@"), password)
                viewModel.refreshFeed()
                busy = false
                onDone()
            } catch (e: SocialException) {
                busy = false
                error = when (e.code) {
                    "bad_credentials" -> "Неверный @ID или пароль"
                    "network" -> "Сервер не отвечает"
                    else -> "Вход не удался"
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bg, palette.bgAlt))),
    ) {
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.TopEnd)
                .padding(top = 10.dp)
                .blur(48.dp)
                .background(
                    Brush.radialGradient(
                        listOf(palette.accent.copy(alpha = 0.22f), Color.Transparent),
                    ),
                ),
        )
        Box(
            Modifier
                .size(220.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-70).dp, y = 60.dp)
                .blur(56.dp)
                .background(
                    Brush.radialGradient(
                        listOf(palette.accentSoft.copy(alpha = 0.18f), Color.Transparent),
                    ),
                ),
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 30.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SwemoryIcons.ArrowBack, contentDescription = "Назад", tint = palette.text, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.size(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "SWEET MEMORY",
                        color = palette.accent,
                        fontSize = 9.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("Swemory", color = palette.text, style = MaterialTheme.typography.displayMedium)
                }
            }

            Spacer(Modifier.height(12.dp))
            WelcomeLanguageRow(
                current = settings.language,
                onPick = { viewModel.setLanguage(it) },
            )
            Spacer(Modifier.height(14.dp))

            when (mode) {
                WelcomeMode.Intro -> {
                    Text(
                        tr("Привет.\nЭто Swemory ${BuildConfig.VERSION_NAME}", "Hello.\nThis is Swemory ${BuildConfig.VERSION_NAME}", "こんにちは。\nSwemory ${BuildConfig.VERSION_NAME}です"),
                        color = palette.text,
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Тёплые воспоминания, честные вайбы и общая лента. Выбери, как войти - это займёт минуту.", "Warm memories, honest vibes and a shared feed. Choose how to join - it takes a minute.", "あたたかな思い出、正直な雰囲気、みんなのフィード。参加方法を選んでください。"),
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(22.dp))

                    SwemoryCard(corner = 28) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(42.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(SwemoryIcons.Sparkle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                                }
                                Spacer(Modifier.size(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(tr("Что нового", "What's new", "新着"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                                    Text(tr("Лента, @ID из 11 000 слов, комментарии и резервный сервер.", "A feed, 11,000 @ID words, comments and a backup server.", "フィード、11,000の@ID、コメント、予備サーバー。"), color = palette.muted, fontSize = 10.sp)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                tr(
                                    "Твой @ID выбирается из 11 000 тёплых слов и остаётся с тобой навсегда.",
                                    "Your @ID comes from 11,000 warm words and stays with you forever.",
                                    "あなたの@IDは11,000のやさしい言葉から選ばれ、ずっと残ります。",
                                ),
                                color = palette.accent,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    if (profile.idWord.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            tr("Мы нашли твой локальный профиль @${profile.idWord}. При регистрации можно оставить его или выбить новый.", "We found your local profile @${profile.idWord}. You can keep it or draw a new ID.", "ローカルプロフィール@${profile.idWord}が見つかりました。そのまま使うか、新しいIDを引けます。"),
                            color = palette.muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    AccentButton(
                        tr("Зарегистрироваться", "Sign up", "登録する"),
                        modifier = Modifier.fillMaxWidth(),
                        icon = SwemoryIcons.Person,
                        onClick = { mode = WelcomeMode.Register },
                    )
                    Spacer(Modifier.height(9.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(26.dp))
                            .clickable { showGuestConfirm = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(tr("Нехачу регистрироваться", "I don't want to sign up", "登録したくない"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Гость сохраняет локальные Pantry, Cam, Map и Me, но не виден другим и не может постить в List.", "A guest keeps Pantry, Cam, Map and Me locally, but is invisible to others and cannot post.", "ゲストはPantry・Cam・Map・Meをローカルで使えますが、他人には見えず投稿できません。"),
                        color = palette.muted,
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                WelcomeMode.Register -> {
                    Text(
                        if (loginMode) tr("С возвращением", "Welcome back", "おかえりなさい") else tr("Создаём аккаунт", "Create an account", "アカウント作成"),
                        color = palette.text,
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (loginMode) tr("Войди по @ID и паролю.", "Sign in with your @ID and password.", "@IDとパスワードでログイン。") else tr("Имя можно менять сколько угодно. @ID - навсегда.", "Change your name anytime. Your @ID is forever.", "名前はいつでも変更できます。@IDは永久です。"),
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(18.dp))

                    if (!loginMode) {
                        SwemoryCard(corner = 26) {
                            Column(Modifier.padding(15.dp)) {
                                Text(tr("Твой @ID", "Your @ID", "あなたの@ID"), color = palette.text, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                if (profile.idWord.isNotBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ChoiceChip(
                                            text = tr("Оставить", "Keep", "残す") + " @${profile.idWord}",
                                            selected = keepOldId,
                                            onClick = {
                                                keepOldId = true
                                                selectedId = profile.idWord
                                                displayId = profile.idWord
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        ChoiceChip(
                                            text = tr("Выбить новый", "Draw new", "新しく引く"),
                                            selected = !keepOldId,
                                            onClick = {
                                                keepOldId = false
                                                scope.launch { loadCandidates(); rolling = true }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(palette.surfaceHigh.copy(alpha = 0.5f))
                                        .clickable(enabled = !keepOldId && !rolling && !busy) {
                                            if (candidates.isNotEmpty()) {
                                                val next = candidates.random()
                                                selectedId = next
                                                displayId = next
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val shownId = if (keepOldId && profile.idWord.isNotBlank()) profile.idWord else displayId
                                    Text(
                                        "@${shownId ?: "…"}",
                                        color = if (rolling) palette.accent else palette.text,
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                if (!keepOldId) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            tr(
                                                "Нажми на карточку, чтобы выбить другое слово",
                                                "Tap the card to draw another word",
                                                "カードをタップして別の言葉を引く",
                                            ),
                                            color = palette.muted,
                                            fontSize = 9.sp,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            tr("Ещё", "More", "もっと"),
                                            color = palette.accent,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.clickable(enabled = !rolling) {
                                                scope.launch { loadCandidates(); rolling = true }
                                            },
                                        )
                                    }
                                } else {
                                    Text(
                                        tr("Если слово уже занято, сервер предложит выбрать новое.", "If the word is taken, the server will offer another.", "その言葉が使われている場合、別の言葉を提案します。"),
                                        color = palette.muted,
                                        fontSize = 9.sp,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    if (!loginMode) {
                        WelcomeField(
                            label = tr("Отображаемое имя", "Display name", "表示名"),
                            value = name,
                            onValueChange = { if (it.length <= 32) name = it },
                            placeholder = tr("Например, Аня", "For example, Anya", "例：アーニャ"),
                        )
                        Spacer(Modifier.height(9.dp))
                    }
                    if (loginMode) {
                        WelcomeField(
                            label = tr("Твой @ID", "Your @ID", "あなたの@ID"),
                            value = loginId,
                            onValueChange = { loginId = it.take(30) },
                            placeholder = "cute",
                        )
                        Spacer(Modifier.height(9.dp))
                    }
                    WelcomeField(
                        label = tr("Пароль", "Password", "パスワード"),
                        value = password,
                        onValueChange = { password = it.take(128) },
                        placeholder = tr("От 6 символов", "At least 6 characters", "6文字以上"),
                        password = true,
                    )
                    if (!loginMode) {
                        Spacer(Modifier.height(9.dp))
                        WelcomeField(
                            label = tr("Пароль ещё раз", "Password again", "パスワード再入力"),
                            value = passwordAgain,
                            onValueChange = { passwordAgain = it.take(128) },
                            placeholder = tr("Повтори", "Repeat", "もう一度"),
                            password = true,
                        )
                    }

                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(error!!, color = Color(0xFFE08B7A), style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(12.dp))
                    if (!loginMode) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { acceptedRules = !acceptedRules }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (acceptedRules) palette.accent else palette.surfaceHigh.copy(alpha = 0.6f))
                                    .border(1.dp, if (acceptedRules) palette.accent else palette.border, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (acceptedRules) {
                                    Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(13.dp))
                                }
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                tr("Я принимаю ", "I accept ", "同意します "),
                                color = palette.muted,
                                fontSize = 10.sp,
                            )
                            Text(
                                tr("Правила и Пользовательское соглашение", "Rules and User Agreement", "ルールと利用規約"),
                                color = palette.accent,
                                fontSize = 10.sp,
                                modifier = Modifier.clickable { showRules = true },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    } else {
                        Text(
                            tr("Входя, вы принимаете Правила и Пользовательское соглашение.", "By signing in you accept the Rules and User Agreement.", "ログインするとルールと利用規約に同意したことになります。"),
                            color = palette.muted,
                            fontSize = 9.sp,
                            modifier = Modifier.clickable { showRules = true },
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Spacer(Modifier.height(16.dp))
                    AccentButton(
                        text = when {
                            busy -> tr("Секунду…", "One moment…", "少々お待ちください…")
                            loginMode -> tr("Войти", "Sign in", "ログイン")
                            else -> tr("Создать аккаунт", "Create account", "アカウント作成")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy && !rolling && (loginMode || acceptedRules),
                        onClick = { if (loginMode) submitLogin() else submitRegister() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (loginMode) tr("Нет аккаунта?", "No account?", "アカウントがありませんか？") else tr("Уже есть аккаунт?", "Already have an account?", "アカウントをお持ちですか？"),
                            color = palette.muted,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (loginMode) tr("Зарегистрироваться", "Sign up", "登録する") else tr("Войти", "Sign in", "ログイン"),
                            color = palette.accent,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clickable(enabled = !busy) {
                                loginMode = !loginMode
                                error = null
                            },
                        )
                    }
                    if (!loginMode) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            tr("Пароль хранится на сервере только в виде bcrypt-хеша.", "Your password is stored only as a bcrypt hash.", "パスワードはbcryptハッシュのみで保存されます。"),
                            color = palette.muted,
                            fontSize = 8.sp,
                        )
                    }
                }
            }
        }
    }

    if (showGuestConfirm) {
        SwemoryDialog(
            onDismiss = { showGuestConfirm = false },
            title = tr("Точно без регистрации?", "Really without an account?", "本当に登録しませんか？"),
            subtitle = tr("Можно передумать в любой момент", "You can change your mind anytime", "いつでも変更できます"),
        ) {
            Text(
                tr(
                    "Ты сохранишь локальные воспоминания, аватар, шапку и @${profile.idWord}. Но для других тебя не будет: нельзя публиковать в Memory List и комментировать, пока не зарегистрируешься.",
                    "Your local memories, avatar, header and @${profile.idWord} stay. But others will not see you: posting and commenting need an account.",
                    "ローカルの思い出・アバター・ヘッダー・@${profile.idWord}は残ります。ただし投稿とコメントには登録が必要です。",
                ),
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            AccentButton(
                tr("Продолжить как гость", "Continue as guest", "ゲストとして続ける"),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    showGuestConfirm = false
                    viewModel.completeGuestOnboarding()
                    onDone()
                },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                tr("Нет, лучше зарегистрироваться", "No, sign me up", "いいえ、登録します"),
                color = palette.accent,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showGuestConfirm = false
                        mode = WelcomeMode.Register
                    }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (successMessage != null) {
        SwemoryDialog(
            onDismiss = { successMessage = null; onDone() },
            title = tr("Добро пожаловать", "Welcome", "ようこそ"),
            subtitle = "Swemory ${BuildConfig.VERSION_NAME}",
        ) {
            Text(successMessage!!, color = palette.text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(14.dp))
            AccentButton(
                tr("В Memory List", "To Memory List", "メモリーリストへ"),
                modifier = Modifier.fillMaxWidth(),
                onClick = { successMessage = null; onDone() },
            )
        }
    }

    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }
}

private enum class WelcomeMode { Intro, Register }

@Composable
private fun WelcomeLanguageRow(current: String, onPick: (String) -> Unit) {
    val palette = LocalSwemory.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("ru" to "Русский", "en" to "English", "ja" to "日本語").forEach { (code, label) ->
            val active = current == code
            Text(
                label,
                color = if (active) palette.onAccent else palette.muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (active) palette.accent else palette.surfaceHigh.copy(alpha = 0.45f))
                    .clickable { onPick(code) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Text(
        text,
        color = if (selected) palette.onAccent else palette.text,
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) palette.accent else palette.surfaceHigh.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
    )
}

@Composable
private fun WelcomeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    password: Boolean = false,
) {
    val palette = LocalSwemory.current
    Column {
        Text(label, color = palette.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.text),
            cursorBrush = SolidColor(palette.accent),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceHigh.copy(alpha = 0.55f))
                .border(1.dp, palette.border.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(horizontal = 13.dp, vertical = 13.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(placeholder, color = palette.muted.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyLarge)
                    }
                    inner()
                }
            },
        )
    }
}
