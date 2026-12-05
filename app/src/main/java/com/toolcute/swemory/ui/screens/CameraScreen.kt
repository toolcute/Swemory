package com.toolcute.swemory.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.image.VibeProcessor
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.components.VibeIcon
import com.toolcute.swemory.ui.i18n.vibeName
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.formatSize
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Random

private data class SavedNote(
    val id: Long,
    val vibeId: Int,
    val size: Long,
)

@Composable
fun CameraScreen(
    viewModel: MainViewModel,
    onOpenGallery: () -> Unit,
    onOpenPhoto: (Long) -> Unit,
    onHeaderCaptured: (() -> Unit)? = null,
) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val headerCapture by viewModel.headerCapture.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var processing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf(false) }
    var frontCamera by remember { mutableStateOf(false) }
    var hintId by remember { mutableIntStateOf(2) }
    var hintExpanded by remember { mutableStateOf(false) }
    val hintIconSize by animateDpAsState(if (hintExpanded) 34.dp else 18.dp, label = "hintIcon")
    var savedNote by remember { mutableStateOf<SavedNote?>(null) }
    var specialMoment by remember { mutableStateOf(false) }
    var permissionAsked by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = fine || coarse ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        permissionAsked = true
        if (hasLocationPermission) viewModel.locationHelper.start()
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION),
            )
        } else if (hasLocationPermission) {
            viewModel.locationHelper.start()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.locationHelper.stop()
            viewModel.cancelHeaderCapture()
        }
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            isTapToFocusEnabled = true
            isPinchToZoomEnabled = true
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
        }
    }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            this.controller = controller
        }
    }

    LaunchedEffect(hasCameraPermission, frontCamera) {
        if (!hasCameraPermission) return@LaunchedEffect
        cameraError = false
        runCatching {
            controller.cameraSelector = if (frontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            controller.bindToLifecycle(lifecycleOwner)
        }.onFailure { cameraError = true }
    }

    DisposableEffect(Unit) {
        onDispose { controller.unbind() }
    }

    val random = remember { Random() }
    LaunchedEffect(settings.themeId, settings.favouriteVibeId) {
        hintId = pickHint(viewModel, random)
        while (true) {
            delay(5_000)
            if (!hintExpanded) hintId = pickHint(viewModel, random)
        }
    }

    LaunchedEffect(hintExpanded) {
        if (hintExpanded) {
            delay(10_000)
            hintExpanded = false
        }
    }

    LaunchedEffect(savedNote) {
        if (savedNote != null) {
            delay(3_200)
            savedNote = null
        }
    }

    LaunchedEffect(specialMoment) {
        if (specialMoment) {
            delay(3_000)
            specialMoment = false
        }
    }

    val latest = memories.firstOrNull()
    val vibe = Vibes.byId(hintId)

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "SWEET MEMORY",
                        color = palette.accent,
                        fontSize = 9.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "MemoryCam",
                        color = palette.text,
                        style = MaterialTheme.typography.displayMedium,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.surface.copy(alpha = 0.85f))
                        .border(1.dp, palette.border.copy(alpha = 0.6f), CircleShape)
                        .clickable {
                            if (hasLocationPermission) {
                                viewModel.locationHelper.start()
                            } else {
                                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (hasLocationPermission) SwemoryIcons.LocationPin else SwemoryIcons.LocationOff,
                        contentDescription = tr("Геометка", "Location", "位置情報"),
                        tint = if (hasLocationPermission) palette.accent else palette.muted,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (headerCapture) {
                GlassPill {
                    Icon(
                        SwemoryIcons.Camera,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        tr("Кадр для шапки профиля", "Photo for profile header", "プロフィールヘッダー用"),
                        color = palette.text,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(vibe.color).copy(alpha = 0.24f),
                                palette.surfaceHigh.copy(alpha = 0.92f),
                            ),
                        ),
                    )
                    .border(1.dp, Color(vibe.color).copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                    .clickable { hintExpanded = !hintExpanded }
                    .animateContentSize()
                    .padding(
                        horizontal = if (hintExpanded) 16.dp else 13.dp,
                        vertical = if (hintExpanded) 10.dp else 7.dp,
                    ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VibeIcon(hintId, hintIconSize)
                    Spacer(Modifier.width(if (hintExpanded) 10.dp else 7.dp))
                    if (hintExpanded) {
                        Column {
                            Text(
                                vibeName(vibe.id),
                                color = palette.text,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                tr("Вайб этого кадра", "The vibe of this shot", "この写真の雰囲気"),
                                color = palette.muted,
                                fontSize = 9.sp,
                            )
                        }
                    } else {
                        Text(
                            vibeName(vibe.id),
                            color = palette.text,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black),
            ) {
                if (hasCameraPermission && !cameraError) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CameraPermissionState(
                        hasPermission = hasCameraPermission,
                        cameraError = cameraError,
                        asked = permissionAsked,
                        onRequest = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION),
                            )
                        },
                        onSettings = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                ),
                            )
                        },
                    )
                }
                Box(
                    Modifier
                        .matchParentSize()
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp)),
                )
            }

            Spacer(Modifier.weight(1f))

            AnimatedVisibility(
                visible = savedNote != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                savedNote?.let { note ->
                    GlassPill(onClick = { viewModel.requestPublish(note.id) }) {
                        Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            buildString {
                                append(vibeName(note.vibeId))
                                append(" · ")
                                append(formatSize(note.size))
                            },
                            color = palette.text,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(SwemoryIcons.Feed, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenGallery),
                    contentAlignment = Alignment.Center,
                ) {
                    if (latest != null) {
                        AsyncImage(
                            model = File(latest.filePath),
                            contentDescription = tr("В пантри", "In Pantry", "パントリーへ"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                        )
                    } else {
                        Icon(SwemoryIcons.Pantry, contentDescription = tr("В пантри", "In Pantry", "パントリーへ"), tint = palette.muted, modifier = Modifier.size(21.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .border(2.dp, palette.accent.copy(alpha = 0.85f), CircleShape)
                        .clickable(enabled = !processing && hasCameraPermission && !cameraError) {
                            if (processing) return@clickable
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val actual = hintId
                            processing = true
                            controller.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val bytes = runCatching {
                                            val buffer = image.planes[0].buffer
                                            ByteArray(buffer.remaining()).also { buffer.get(it) }
                                        }.getOrNull()
                                        image.close()
                                        if (bytes == null) {
                                            processing = false
                                            return
                                        }
                                        scope.launch {
                                            val source = withContext(Dispatchers.Default) {
                                                VibeProcessor.decodeJpeg(bytes)
                                            }
                                            if (source == null) {
                                                processing = false
                                                return@launch
                                            }
                                            val location = viewModel.locationHelper.current()
                                            val saved = viewModel.saveMemory(source, actual, hintId, location)
                                            source.recycle()
                                            hintId = pickHint(viewModel, random)
                                            savedNote = SavedNote(
                                                id = saved.id,
                                                vibeId = actual,
                                                size = saved.sizeBytes,
                                            )
                                            processing = false
                                            if (saved.specialMarks > 0) {
                                                specialMoment = true
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            if (viewModel.consumeHeaderCaptureRequest()) {
                                                viewModel.setHeaderPhoto(saved.id)
                                                onHeaderCaptured?.invoke()
                                            }
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        processing = false
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(if (processing) palette.surfaceHigh else palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (processing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                color = palette.accent,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(SwemoryIcons.Camera, contentDescription = tr("Снять", "Capture", "撮影"), tint = palette.onAccent, modifier = Modifier.size(27.dp))
                        }
                    }
                }

                IconCircleButton(
                    icon = SwemoryIcons.Flip,
                    contentDescription = tr("Сменить камеру", "Switch camera", "カメラ切替"),
                    size = 52,
                    onClick = {
                        frontCamera = !frontCamera
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                tr("1:1 · 320 × 320 · примерно 10 КБ", "1:1 · 320 × 320 · about 10 KB", "1:1 · 320 × 320 · 約10KB"),
                color = palette.muted,
                style = MaterialTheme.typography.labelSmall,
            )
        }

        AnimatedVisibility(
            visible = specialMoment,
            enter = fadeIn() + scaleIn(initialScale = 0.86f),
            exit = fadeOut(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        SwemoryIcons.Sparkle,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(52.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassPill {
                        Text(
                            tr("Особое воспоминание", "Special memory", "特別な思い出"),
                            color = palette.text,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("Редкий кадр в пантри", "A rare shot in Pantry", "パントリーの珍しい一枚"),
                        color = palette.muted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionState(
    hasPermission: Boolean,
    cameraError: Boolean,
    asked: Boolean,
    onRequest: () -> Unit,
    onSettings: () -> Unit,
) {
    val palette = LocalSwemory.current
    Column(
        modifier = Modifier.fillMaxSize().padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(CircleShape).background(palette.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(SwemoryIcons.Camera, contentDescription = null, tint = palette.accent, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            if (cameraError) "Камера не отвечает" else "Камере нужен доступ",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (cameraError) {
                "Попробуйте перезапустить приложение или выбрать другую камеру."
            } else {
                "Swemory снимает только в момент нажатия на затвор. Фото остаются на устройстве."
            },
            color = Color.White.copy(alpha = 0.62f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        AccentButton(text = if (asked) "Проверить доступ" else "Разрешить камеру", onClick = onRequest)
        Spacer(Modifier.height(8.dp))
        Text(
            "Открыть настройки",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.clickable(onClick = onSettings).padding(8.dp),
        )
    }
}

private fun pickHint(viewModel: MainViewModel, random: Random): Int {
    val settings = viewModel.settings.value
    val themeVibe = com.toolcute.swemory.ui.theme.SwemoryThemes
        .getOrElse(settings.themeId) { com.toolcute.swemory.ui.theme.SwemoryThemes[0] }
        .vibeId
    return Vibes.pick(themeVibe, settings.favouriteVibeId, random)
}

