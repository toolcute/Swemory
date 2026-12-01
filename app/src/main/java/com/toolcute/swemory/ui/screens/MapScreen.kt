package com.toolcute.swemory.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.data.MemoryEntity
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.formatMonthRange
import com.toolcute.swemory.ui.theme.LocalSwemory
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import kotlin.math.round

@Composable
fun MapScreen(viewModel: MainViewModel) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val located = remember(memories) { memories.filter { it.lat != null && it.lon != null } }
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

    LaunchedEffect(palette.id) {
        val dark = palette.dark
        mapView.setTileSource(
            if (dark) {
                EsriTileSource(
                    name = "EsriDark",
                    url = "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/",
                )
            } else {
                EsriTileSource(
                    name = "EsriLight",
                    url = "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Light_Gray_Base/MapServer/tile/",
                )
            },
        )
        mapView.setBackgroundColor(palette.bg.toArgb())
        mapView.overlayManager.tilesOverlay.setLoadingBackgroundColor(palette.bg.toArgb())
        mapView.overlayManager.tilesOverlay.setLoadingLineColor(palette.border.toArgb())
        heat.color = palette.accent.toArgb()
        mapView.invalidate()
    }

    var centered by remember { mutableStateOf(false) }
    LaunchedEffect(located.size) {
        heat.points = located
        heat.color = palette.accent.toArgb()
        mapView.invalidate()
        if (!centered && located.isNotEmpty()) {
            val centerLat = located.map { it.lat!! }.average()
            val centerLon = located.map { it.lon!! }.average()
            val latSpan = (located.maxOf { it.lat!! } - located.minOf { it.lat!! })
            val lonSpan = (located.maxOf { it.lon!! } - located.minOf { it.lon!! })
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
            centered = true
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
            ?: located.maxByOrNull { it.createdAt }?.let { GeoPoint(it.lat!!, it.lon!!) }
        if (target != null) {
            mapView.controller.animateTo(target)
            mapView.controller.setZoom(13.0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(palette.accent.copy(alpha = 0.035f)))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPill {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(6.dp))
                Text("MemoryMap", color = palette.text, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.weight(1f))
            IconCircleButton(
                icon = Icons.Rounded.LocationSearching,
                contentDescription = "Где я",
                onClick = { locate() },
            )
        }

        if (located.isEmpty()) {
            GlassPill(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 30.dp),
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(7.dp))
                Text(
                    "Снимки с геометкой появятся здесь",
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
                    "${located.size} фото",
                    color = palette.text,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    formatMonthRange(located.minOfOrNull { it.createdAt }, located.maxOfOrNull { it.createdAt }),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/**
 * Esri Canvas tiles use the z/y/x order, so osmdroid needs a tiny adapter.
 */
private class EsriTileSource(name: String, private val url: String) :
    OnlineTileSourceBase(name, 0, 19, 256, "", arrayOf(url)) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return url + z + "/" + y + "/" + x
    }
}

/**
 * A soft thermal style layer, drawn from the photos that have coordinates.
 * Nearby photos melt into one glow, like in Google Photos.
 */
private class HeatOverlay(private val density: Float) : Overlay() {
    var points: List<MemoryEntity> = emptyList()
    var color: Int = 0xFFF2B392.toInt()

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || points.isEmpty()) return
        val zoom = mapView.zoomLevelDouble
        val step = when {
            zoom < 4.5 -> 1.0
            zoom < 7.0 -> 0.25
            zoom < 10.0 -> 0.06
            else -> 0.008
        }
        val groups = points.groupBy { memory ->
            val lat = memory.lat ?: return@groupBy 0.0 to 0.0
            val lon = memory.lon ?: return@groupBy 0.0 to 0.0
            round(lat / step) * step to round(lon / step) * step
        }
        groups.forEach { (_, list) ->
            val anchor = list.firstOrNull() ?: return@forEach
            val lat = anchor.lat ?: return@forEach
            val lon = anchor.lon ?: return@forEach
            val screen = mapView.projection.toPixels(GeoPoint(lat, lon), null) ?: return@forEach
            val px = screen.x.toFloat()
            val py = screen.y.toFloat()
            val zoomScale = (0.4f + zoom.toFloat() / 15f).coerceIn(0.4f, 1.35f)
            val radius = (density * (16f + list.size.coerceAtMost(10) * 2.2f) * zoomScale)
                .coerceAtMost(260f)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            for (layer in 0 until 22) {
                val fraction = 1f - layer * 0.042f
                glow.color = withAlpha(color, 6 + layer)
                canvas.drawCircle(px, py, radius * fraction, glow)
            }
            glow.color = withAlpha(color, 235)
            canvas.drawCircle(px, py, (2.6f + list.size.coerceAtMost(8) * 0.4f) * density, glow)
        }
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        (argb and 0x00FFFFFF) or (alpha shl 24)
}
