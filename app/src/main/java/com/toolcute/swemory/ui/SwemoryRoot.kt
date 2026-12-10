package com.toolcute.swemory.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.UpdatePrompt
import com.toolcute.swemory.ui.components.BetaOverlay
import com.toolcute.swemory.ui.components.BottomPill
import com.toolcute.swemory.ui.components.PublishDialog
import com.toolcute.swemory.ui.components.SwemoryTab
import com.toolcute.swemory.ui.screens.CameraScreen
import com.toolcute.swemory.ui.screens.ListScreen
import com.toolcute.swemory.ui.screens.MapScreen
import com.toolcute.swemory.ui.screens.ModerationScreen
import com.toolcute.swemory.ui.screens.PantryScreen
import com.toolcute.swemory.ui.screens.ProfileScreen
import com.toolcute.swemory.ui.screens.RulesScreen
import com.toolcute.swemory.ui.screens.SettingsScreen
import com.toolcute.swemory.ui.screens.StatsScreen
import com.toolcute.swemory.ui.screens.ViewerScreen
import com.toolcute.swemory.ui.screens.WelcomeScreen
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.trFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.UpdateChecker
import com.toolcute.swemory.util.UpdateInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SwemoryRoot(viewModel: MainViewModel) {
    val palette = LocalSwemory.current
    val account by viewModel.account.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val publishRequest by viewModel.publishRequest.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val selectedTab = when (route) {
        "list" -> SwemoryTab.List
        "camera" -> SwemoryTab.Camera
        "map" -> SwemoryTab.Map
        "me" -> SwemoryTab.Me
        else -> SwemoryTab.Pantry
    }
    val showBar = route in setOf("list", "pantry", "camera", "map", "me")
    var tourStep by remember { mutableStateOf<Int?>(null) }
    val lang = LocalLang.current
    val tourStops = remember(lang) { buildTourStops(lang) }
    val context = LocalContext.current
    val updateScope = rememberCoroutineScope()
    var autoUpdate by remember { mutableStateOf<UpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        if (System.currentTimeMillis() < viewModel.updateSnoozeUntil) return@LaunchedEffect
        delay(1600)
        UpdateChecker.check().onSuccess { info ->
            if (UpdateChecker.isNewer(info.version)) autoUpdate = info
        }
    }

    fun openTab(tab: SwemoryTab) {
        if (route == tab.route) return
        nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(tourStep) {
        tourStep?.let { stop -> tourStops.getOrNull(stop)?.let { openTab(it.tab) } }
    }

    if (!account.onboardingDone) {
        WelcomeScreen(
            viewModel = viewModel,
            onDone = { viewModel.refreshFeed() },
        )
        return
    }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        NavHost(
            navController = nav,
            startDestination = "list",
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
        ) {
            composable("list") {
                ListScreen(
                    viewModel = viewModel,
                    onNeedRegister = { nav.navigate("register") },
                )
            }
            composable("pantry") {
                PantryScreen(
                    viewModel = viewModel,
                    onOpenPhoto = { id -> nav.navigate("viewer/$id") },
                    onOpenCamera = { openTab(SwemoryTab.Camera) },
                )
            }
            composable("camera") {
                CameraScreen(
                    viewModel = viewModel,
                    onOpenGallery = { openTab(SwemoryTab.Pantry) },
                    onOpenPhoto = { id -> nav.navigate("viewer/$id") },
                    onHeaderCaptured = { openTab(SwemoryTab.Me) },
                )
            }
            composable("map") {
                MapScreen(viewModel = viewModel, onOpenPhoto = { id -> nav.navigate("viewer/$id") })
            }
            composable("me") {
                ProfileScreen(
                    viewModel = viewModel,
                    onOpenSettings = { nav.navigate("settings") },
                    onOpenCamera = { openTab(SwemoryTab.Camera) },
                    onOpenStats = { nav.navigate("stats") },
                    onOpenModeration = { nav.navigate("moderation") },
                    onRegister = { nav.navigate("register") },
                )
            }
            composable(
                route = "viewer/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                val id = backStack.arguments?.getLong("id") ?: 0L
                ViewerScreen(
                    viewModel = viewModel,
                    memoryId = id,
                    onBack = { nav.popBackStack() },
                )
            }
            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { nav.popBackStack() },
                    onRegister = { nav.navigate("register") },
                    onOpenRules = { nav.navigate("rules") },
                    onStartTour = { tourStep = 0 },
                )
            }
            composable("stats") {
                StatsScreen(viewModel = viewModel, onBack = { nav.popBackStack() })
            }
            composable("rules") {
                RulesScreen(onBack = { nav.popBackStack() })
            }
            composable("moderation") {
                ModerationScreen(viewModel = viewModel, onBack = { nav.popBackStack() })
            }
            composable("register") {
                WelcomeScreen(
                    viewModel = viewModel,
                    onBack = { nav.popBackStack() },
                    initialRegister = true,
                    onDone = {
                        nav.navigate("list") {
                            popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                            launchSingleTop = true
                        }
                        viewModel.refreshFeed()
                    },
                )
            }
        }

        if (showBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to palette.bg.copy(alpha = 0.55f),
                            1f to palette.bg.copy(alpha = 0.92f),
                        ),
                    ),
            )
            BottomPill(
                selected = selectedTab,
                onSelect = { openTab(it) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
            )
        }

        tourStep?.let { index ->
            val stop = tourStops.getOrNull(index)
            if (stop != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 104.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                            .padding(18.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(stop.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stop.title, color = palette.text, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    tr("Экскурсия", "Tour", "ツアー") + " ${index + 1}/${tourStops.size}",
                                    color = palette.muted,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(stop.text, color = palette.text, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr("Пропустить", "Skip", "スキップ"),
                                color = palette.muted,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clickable { tourStep = null }.padding(8.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            AccentButton(
                                text = if (index == tourStops.lastIndex) tr("Готово", "Done", "完了")
                                else tr("Дальше", "Next", "次へ"),
                                modifier = Modifier.width(132.dp),
                                onClick = {
                                    if (index == tourStops.lastIndex) {
                                        tourStep = null
                                        openTab(SwemoryTab.Me)
                                    } else {
                                        tourStep = index + 1
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        autoUpdate?.let { info ->
            UpdatePrompt(
                update = info,
                modifier = Modifier.align(Alignment.BottomCenter),
                downloading = false,
                progress = 0,
                error = null,
                onUpdate = {
                    com.toolcute.swemory.util.ShareHelper.openUrl(context, info.releaseUrl)
                },
                onLater = {
                    viewModel.snoozeUpdate()
                    autoUpdate = null
                },
            )
        }

        // The film look is part of Swemory 1.4 and cannot be switched off.
        BetaOverlay()
    }

    publishRequest?.let { request ->
        PublishDialog(
            memory = request.memoryId?.let { id -> memories.firstOrNull { it.id == id } },
            memories = memories,
            viewModel = viewModel,
            onDismiss = { viewModel.clearPublishRequest() },
            onNeedRegister = {
                viewModel.clearPublishRequest()
                nav.navigate("register")
            },
            onPublished = {
                viewModel.refreshFeed()
                viewModel.refreshMyPublicPosts()
                viewModel.clearPublishRequest()
            },
        )
    }
}


private data class TourStop(
    val tab: SwemoryTab,
    val title: String,
    val text: String,
    val icon: ImageVector,
)

private fun buildTourStops(lang: com.toolcute.swemory.ui.i18n.AppLang): List<TourStop> {
    fun t(ru: String, en: String, ja: String) = when (lang) {
        com.toolcute.swemory.ui.i18n.AppLang.RU -> ru
        com.toolcute.swemory.ui.i18n.AppLang.EN -> en
        com.toolcute.swemory.ui.i18n.AppLang.JA -> ja
    }
    return listOf(
        TourStop(
            SwemoryTab.List,
            "Memory List",
            t(
                "Здесь живёт лента публичных воспоминаний. Листай карточки, ставь сердечко или разбитое сердце и заходи в комментарии.",
                "This is the public memory feed. Browse cards, leave a heart or a broken heart and open the comments.",
                "ここは公開された思い出のフィード。カードを眺めて、ハートやブロークンハートを押したり、コメントを開けます。",
            ),
            SwemoryIcons.Feed,
        ),
        TourStop(
            SwemoryTab.Pantry,
            t("Pantry", "Pantry", "パントリー"),
            t(
                "Pantry - твой личный фотоархив. Все снимки хранятся только на этом устройстве и принадлежат активному аккаунту.",
                "Pantry is your private photo archive. Every shot stays on this device and belongs to the active account.",
                "パントリーはあなた専用の写真アーカイブ。写真はこの端末だけに保存され、現在のアカウントに属します。",
            ),
            SwemoryIcons.Pantry,
        ),
        TourStop(
            SwemoryTab.Camera,
            t("Camera", "Camera", "カメラ"),
            t(
                "Камера снимает момент в квадрате и сразу подбирает вайб: тёплый, нежный, спокойный и другие.",
                "The camera captures a square moment and instantly picks a vibe: warm, tender, calm and more.",
                "カメラは正方形の瞬間を撮り、温かい・やさしい・静かなどの雰囲気をすぐに選びます。",
            ),
            SwemoryIcons.Camera,
        ),
        TourStop(
            SwemoryTab.Map,
            t("Map", "Map", "地図"),
            t(
                "Карта показывает твои места и публичные точки. Сверху можно переключить Mine и Global, а точки светятся мягким ореолом.",
                "The map shows your places and public points. Switch Mine and Global at the top; points glow with a soft halo.",
                "地図には自分の場所と公開スポットが表示されます。上でMineとGlobalを切り替えられ、地点は柔らかく光ります。",
            ),
            SwemoryIcons.Map,
        ),
        TourStop(
            SwemoryTab.Me,
            t("Memory of Me", "Memory of Me", "Memory of Me"),
            t(
                "Профиль - это твои карточки, статистика, настройки, темы и аккаунты. Каждый аккаунт хранит свои фото отдельно.",
                "The profile holds your cards, statistics, settings, themes and accounts. Every account keeps its photos separately.",
                "プロフィールにはカード、統計、設定、テーマ、アカウントがあります。各アカウントの写真は別々に保存されます。",
            ),
            SwemoryIcons.Person,
        ),
    )
}
