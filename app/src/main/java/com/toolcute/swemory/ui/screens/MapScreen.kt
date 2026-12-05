package com.toolcute.swemory.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.toolcute.swemory.data.social.SocialPost
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.PostDetailDialog
import com.toolcute.swemory.ui.components.SwemoryCenterCard
import com.toolcute.swemory.ui.components.VibeIcon
import com.toolcute.swemory.ui.formatShortDay
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class MapPoint(
    val lat: Double,
    val lon: Double,
    val createdAt: Long,
    val localId: Long? = null,
    val localPath: String? = null,
    val post: SocialPost? = null,
) {
    val place: String?
        get() = post?.location?.place
}

@Composable
fun MapScreen(viewModel: MainViewModel, onOpenPhoto: (Long) -> Unit) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    var globalMode by remember { mutableStateOf(false) }
    var openPost by remember { mutableStateOf<String?>(null) }
    var selectedCluster by remember { mutableStateOf<List<MapPoint>?>(null) }

    val points = remember(memories, feed, globalMode) {
        if (globalMode) {
            feed.mapNotNull { post ->
                val l = post.location
                if (!l.visible || l.lat == null || l.lon == null) null
                else MapPoint(l.lat, l.lon, post.createdAt, post = post)
            }
        } else {
            memories.mapNotNull { m ->
                if (m.lat == null || m.lon == null) null
                else MapPoint(m.lat, m.lon, m.createdAt, localId = m.id, localPath = m.filePath)
            }
        }
    }

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted
        if (granted) viewModel.locationHelper.start()
    }

    val mapView = remember {
        Configuration.getInstance().apply {
            load(context, context.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE))
            userAgentValue = context.packageName
        }
        MapView(context).apply {
            setMultiTouchControls(true)
            setUseDataConnection(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setTilesScaledToDpi(true)
            minZoomLevel = 2.0
            maxZoomLevel = 19.0
            controller.setZoom(3.0)
            controller.setCenter(GeoPoint(48.0, 40.0))
        }
    }
    val heat = remember { HeatOverlay(context.resources.displayMetrics.density) }

    LaunchedEffect(Unit) {
        mapView.overlays.add(heat)
        if (permissionGranted) viewModel.locationHelper.start()
    }
    LaunchedEffect(globalMode) {
        if (globalMode) viewModel.refreshFeed(showSpinner = false)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.locationHelper.stop() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val pointsState = rememberUpdatedState(points)
    DisposableEffect(mapView) {
        var downX = 0f
        var downY = 0f
        var downAt = 0L
        mapView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    downAt = System.currentTimeMillis()
                }
                android.view.MotionEvent.ACTION_UP -> {
                    val moved = kotlin.math.hypot(event.x - downX, event.y - downY)
                    if (moved < 26f && System.currentTimeMillis() - downAt < 360L) {
                        findClusterAt(mapView, pointsState.value, event.x, event.y)?.let {
                            selectedCluster = it
                        }
                    }
                }
            }
            false
        }
        onDispose { mapView.setOnTouchListener(null) }
    }

    LaunchedEffect(palette.id) {
        mapView.setTileSource(
            EsriTileSource(
                name = if (palette.dark) "EsriDark" else "EsriLight",
                url = if (palette.dark) {
                    "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/"
                } else {
                    "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Light_Gray_Base/MapServer/tile/"
                },
            ),
        )
        mapView.setBackgroundColor(palette.bg.toArgb())
        mapView.overlayManager.tilesOverlay.setLoadingBackgroundColor(palette.bg.toArgb())
        mapView.overlayManager.tilesOverlay.setLoadingLineColor(palette.border.toArgb())
        heat.color = palette.accent.toArgb()
        mapView.invalidate()
    }

    var centered by remember { mutableStateOf(false) }
    LaunchedEffect(points, globalMode) {
        heat.points = points
        heat.color = palette.accent.toArgb()
        mapView.invalidate()
        if (!centered && points.isNotEmpty()) {
            centerMap(mapView, points)
            centered = true
        }
    }
    LaunchedEffect(globalMode) {
        centered = false
        if (points.isEmpty()) {
            mapView.controller.setZoom(2.3)
            mapView.controller.setCenter(GeoPoint(25.0, 20.0))
        }
    }

    fun locate() {
        if (!permissionGranted) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        viewModel.locationHelper.start()
        val current = viewModel.locationHelper.current()
        val target = current?.let { GeoPoint(it.latitude, it.longitude) }
            ?: points.maxByOrNull { it.createdAt }?.let { GeoPoint(it.lat, it.lon) }
        if (target != null) {
            mapView.controller.animateTo(target)
            mapView.controller.setZoom(13.0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(palette.accent.copy(alpha = 0.025f)))

        Box(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            GlassPill(modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(SwemoryIcons.Map, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("MemoryMap", color = palette.text, style = MaterialTheme.typography.labelLarge)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(palette.surface.copy(alpha = 0.88f))
                    .padding(3.dp),
            ) {
                MapModeChip(tr("Мои", "Mine", "自分"), !globalMode) { globalMode = false }
                MapModeChip("Global", globalMode) { globalMode = true }
            }
            IconCircleButton(
                icon = SwemoryIcons.LocationPin,
                contentDescription = tr("Я здесь", "My location", "現在地"),
                size = 44,
                modifier = Modifier.align(Alignment.CenterEnd),
                onClick = { locate() },
            )
        }

        if (points.isEmpty()) {
            GlassPill(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 30.dp),
            ) {
                Icon(SwemoryIcons.Map, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    if (globalMode) {
                        tr("В Memory List пока нет мест", "No places in Memory List yet", "メモリーリストにはまだ場所がありません")
                    } else {
                        tr("Добавь фото с геолокацией", "Add a photo with location", "位置情報付きの写真を追加してください")
                    },
                    color = palette.text,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "© Esri · OpenStreetMap",
                color = palette.muted.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.surface.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .align(Alignment.Start),
            )
            Spacer(Modifier.size(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(palette.surface.copy(alpha = 0.94f))
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    if (points.size == 1) tr("1 место", "1 place", "1つの場所")
                    else tr("${points.size} мест", "${points.size} places", "${points.size}の場所"),
                    color = palette.text,
                    style = MaterialTheme.typography.titleLarge,
                )
                if (points.isNotEmpty()) {
                    Text(
                        formatShortDay(points.minOfOrNull { it.createdAt } ?: 0L) + " - " +
                            formatShortDay(points.maxOfOrNull { it.createdAt } ?: 0L),
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }

    selectedCluster?.let { cluster ->
        MapClusterDialog(
            cluster = cluster,
            onDismiss = { selectedCluster = null },
            onOpenLocal = { id ->
                selectedCluster = null
                onOpenPhoto(id)
            },
            onOpenPost = { id ->
                selectedCluster = null
                openPost = id
            },
        )
    }
    openPost?.let { id ->
        PostDetailDialog(
            postId = id,
            viewModel = viewModel,
            onDismiss = { openPost = null },
            onOpenAuthor = { openPost = null },
        )
    }
}

@Composable
private fun MapModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Text(
        label,
        color = if (selected) palette.onAccent else palette.muted,
        fontSize = 9.sp,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) palette.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

private fun centerMap(mapView: MapView, points: List<MapPoint>) {
    val centerLat = points.map { it.lat }.average()
    val centerLon = points.map { it.lon }.average()
    val latSpan = points.maxOf { it.lat } - points.minOf { it.lat }
    val lonSpan = points.maxOf { it.lon } - points.minOf { it.lon }
    val span = maxOf(latSpan, lonSpan)
    val zoom = when {
        span > 60 -> 2.2
        span > 25 -> 3.5
        span > 8 -> 4.6
        span > 2 -> 6.8
        span > 0.4 -> 9.8
        else -> 12.5
    }
    mapView.controller.setZoom(zoom)
    mapView.controller.setCenter(GeoPoint(centerLat, centerLon))
}

private fun findClusterAt(mapView: MapView, points: List<MapPoint>, tapX: Float, tapY: Float): List<MapPoint>? {
    if (points.isEmpty()) return null
    val density = mapView.resources.displayMetrics.density
    val clusters = clusterPoints(points, 25.0)
    return clusters
        .mapNotNull { cluster ->
            val lat = cluster.map { it.lat }.average()
            val lon = cluster.map { it.lon }.average()
            val point = mapView.projection.toPixels(GeoPoint(lat, lon), null) ?: return@mapNotNull null
            val radius = (density * (18f + cluster.size.coerceAtMost(10) * 2.4f)).coerceAtMost(120f)
            val distance = kotlin.math.hypot(point.x - tapX, point.y - tapY)
            if (distance <= radius) cluster to distance else null
        }
        .minByOrNull { it.second }
        ?.first
}

private fun clusterPoints(points: List<MapPoint>, thresholdMeters: Double): List<List<MapPoint>> {
    val clusters = mutableListOf<MutableList<MapPoint>>()
    for (point in points) {
        val target = clusters.firstOrNull { cluster ->
            val first = cluster.first()
            distanceMeters(first.lat, first.lon, point.lat, point.lon) <= thresholdMeters
        }
        if (target != null) target += point else clusters += mutableListOf(point)
    }
    return clusters
}

private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dp = Math.toRadians(lat2 - lat1)
    val dl = Math.toRadians(lon2 - lon1)
    val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}

private class EsriTileSource(name: String, private val url: String) :
    OnlineTileSourceBase(name, 0, 19, 256, "", arrayOf(url)) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return url + z + "/" + y + "/" + x
    }
}

private class HeatOverlay(private val density: Float) : Overlay() {
    var points: List<MapPoint> = emptyList()
    var color: Int = 0xFFF2B392.toInt()

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || points.isEmpty()) return
        val zoom = mapView.zoomLevelDouble
        val zoomScale = (0.4f + zoom.toFloat() / 15f).coerceIn(0.4f, 1.35f)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        for (cluster in clusterPoints(points, 25.0)) {
            val lat = cluster.map { it.lat }.average()
            val lon = cluster.map { it.lon }.average()
            val px = mapView.projection.toPixels(GeoPoint(lat, lon), null) ?: continue
            val radius = (density * (16f + cluster.size.coerceAtMost(10) * 2.2f) * zoomScale)
                .coerceAtMost(260f)
            val x = px.x.toFloat()
            val y = px.y.toFloat()
            for (layer in 0 until 22) {
                val fraction = 1f - layer * 0.042f
                glow.color = withAlpha(color, 6 + layer)
                canvas.drawCircle(x, y, radius * fraction, glow)
            }
            glow.color = withAlpha(color, 235)
            canvas.drawCircle(x, y, (2.6f + cluster.size.coerceAtMost(8) * 0.4f) * density, glow)
        }
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        (argb and 0x00FFFFFF) or (alpha shl 24)
}

@Composable
private fun MapClusterDialog(
    cluster: List<MapPoint>,
    onDismiss: () -> Unit,
    onOpenLocal: (Long) -> Unit,
    onOpenPost: (String) -> Unit,
) {
    val palette = LocalSwemory.current
    val pager = rememberPagerState(pageCount = { cluster.size })
    val current = cluster.getOrNull(pager.currentPage) ?: cluster.first()
    SwemoryCenterCard(
        onDismiss = onDismiss,
        title = tr("Воспоминания здесь", "Memories here", "ここの思い出"),
        subtitle = if (cluster.size == 1) tr("1 фото", "1 photo", "1枚") else tr("${cluster.size} фото", "${cluster.size} photos", "${cluster.size}枚"),
    ) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().height(330.dp),
        ) { page ->
            val item = cluster[page]
            val canOpen = item.localId != null || item.post != null
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceHigh)
                    .clickable(enabled = canOpen) {
                        if (item.localId != null) onOpenLocal(item.localId)
                        else item.post?.let { onOpenPost(it.id) }
                    },
            ) {
                AsyncImage(
                    model = item.post?.imageUrl ?: item.localPath,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f)),
                    ),
                )
                Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    Text(formatShortDay(item.createdAt), color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(
                        item.place ?: tr("маленькое воспоминание", "a small memory", "小さな思い出"),
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Row(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                    if (item.post != null) {
                        VibeIcon(item.post.vibeId, 18.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${pager.currentPage + 1} / ${cluster.size}",
                color = palette.muted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f),
            )
            AccentButton(
                tr("Открыть", "Open", "開く"),
                onClick = {
                    if (current.localId != null) onOpenLocal(current.localId)
                    else current.post?.let { onOpenPost(it.id) }
                },
            )
        }
    }
}
