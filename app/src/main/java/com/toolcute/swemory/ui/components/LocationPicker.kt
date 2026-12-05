package com.toolcute.swemory.ui.components

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.TilesOverlay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.max
import kotlin.math.sqrt

@Composable
fun LocationPickerDialog(
    realLat: Double,
    realLon: Double,
    initialLat: Double? = null,
    initialLon: Double? = null,
    onDismiss: () -> Unit,
    onPick: (Double, Double) -> Unit,
) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    var selected by remember {
        mutableStateOf(GeoPoint(initialLat ?: realLat, initialLon ?: realLon))
    }
    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            setUseDataConnection(true)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(15.5)
            controller.setCenter(GeoPoint(realLat, realLon))
            setTileSource(
                EsriPickerTileSource(
                    if (palette.dark) {
                        "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/"
                    } else {
                        "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Light_Gray_Base/MapServer/tile/"
                    },
                ),
            )
            setBackgroundColor(AndroidColor.TRANSPARENT)
        }
    }

    val marker = remember {
        Marker(mapView).apply {
            position = selected
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "Swemory"
        }
    }

    LaunchedEffect(Unit) {
        val circle = Polygon(mapView).apply {
            points = Polygon.pointsAsCircle(GeoPoint(realLat, realLon), 250.0)
            val argb = palette.accent.toArgb()
            fillPaint.color = (argb and 0x00FFFFFF) or (0x20 shl 24)
            outlinePaint.color = argb
            outlinePaint.strokeWidth = 3f
            title = "250 m"
        }
        mapView.overlays.add(circle)
        mapView.overlays.add(marker)
        mapView.overlays.add(
            MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    val clamped = clampToRadius(realLat, realLon, p.latitude, p.longitude, 250.0)
                    selected = GeoPoint(clamped.first, clamped.second)
                    marker.position = selected
                    mapView.invalidate()
                    return true
                }

                override fun longPressHelper(p: GeoPoint): Boolean = false
            }),
        )
        mapView.invalidate()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.surface)
                    .padding(16.dp),
            ) {
                Text(
                    tr("Точка на карте", "Pick a point", "地図で地点を選ぶ"),
                    color = palette.text,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "Не дальше 250 метров от места съёмки",
                        "Within 250 metres of the photo",
                        "写真の場所から250メートル以内",
                    ),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                AndroidView(
                    factory = { mapView },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    update = { it.invalidate() },
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedSwemoryButton(
                        text = tr("Отмена", "Cancel", "キャンセル"),
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                    AccentButton(
                        text = tr("Готово", "Done", "完了"),
                        modifier = Modifier.weight(1f),
                        icon = SwemoryIcons.Check,
                        onClick = { onPick(selected.latitude, selected.longitude) },
                    )
                }
            }
        }
    }
}

@Composable
private fun OutlinedSwemoryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalSwemory.current
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(palette.surfaceHigh.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = palette.text, style = MaterialTheme.typography.titleMedium)
    }
}

private class EsriPickerTileSource(private val base: String) :
    OnlineTileSourceBase("SwemoryPicker", 0, 19, 256, "", arrayOf(base)) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return base + z + "/" + y + "/" + x
    }
}

private fun clampToRadius(lat: Double, lon: Double, targetLat: Double, targetLon: Double, maxMeters: Double): Pair<Double, Double> {
    val distance = distanceMeters(lat, lon, targetLat, targetLon)
    if (distance <= maxMeters) return targetLat to targetLon
    val bearing = bearingRadians(lat, lon, targetLat, targetLon)
    val latDelta = (maxMeters * cos(bearing)) / 111320.0
    val lonDelta = (maxMeters * sin(bearing)) / (111320.0 * max(0.2, cos(Math.toRadians(lat))))
    return lat + latDelta to lon + lonDelta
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

private fun bearingRadians(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dl = Math.toRadians(lon2 - lon1)
    return atan2(sin(dl) * cos(p2), cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl))
}
