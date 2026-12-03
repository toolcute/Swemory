package com.toolcute.swemory.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.toolcute.swemory.ui.components.BetaOverlay
import com.toolcute.swemory.ui.components.BottomPill
import com.toolcute.swemory.ui.components.SwemoryTab
import com.toolcute.swemory.ui.screens.CameraScreen
import com.toolcute.swemory.ui.screens.MapScreen
import com.toolcute.swemory.ui.screens.PantryScreen
import com.toolcute.swemory.ui.screens.ProfileScreen
import com.toolcute.swemory.ui.screens.SettingsScreen
import com.toolcute.swemory.ui.screens.ViewerScreen
import com.toolcute.swemory.ui.theme.LocalSwemory

@Composable
fun SwemoryRoot(viewModel: MainViewModel) {
    val palette = LocalSwemory.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val selectedTab = when (route) {
        "camera" -> SwemoryTab.Camera
        "map" -> SwemoryTab.Map
        "me" -> SwemoryTab.Me
        else -> SwemoryTab.Pantry
    }
    val showBar = route in setOf("pantry", "camera", "map", "me")

    fun openTab(tab: SwemoryTab) {
        if (route == tab.route) return
        nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(Modifier.fillMaxSize().background(palette.bg)) {
        NavHost(
            navController = nav,
            startDestination = "pantry",
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
        ) {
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
                SettingsScreen(viewModel = viewModel, onBack = { nav.popBackStack() })
            }
        }

        if (showBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.bg.copy(alpha = 0f), palette.bg.copy(alpha = 0.85f), palette.bg),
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

        if (settings.betaOverlay) {
            BetaOverlay()
        }
    }
}
