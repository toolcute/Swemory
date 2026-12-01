package com.toolcute.swemory.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlin.random.Random

/**
 * The Beta film. It lies on top of the whole app, adds grain, a colour wash,
 * scanlines and a vignette. It does not capture touches.
 */
@Composable
fun BetaOverlay(modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    val noise = remember(palette.id) {
        val size = 160
        val random = Random(2315)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val grey = random.nextInt(40, 236)
            val alpha = random.nextInt(10, 90)
            pixels[i] = (alpha shl 24) or (grey shl 16) or (grey shl 8) or grey
        }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        bitmap.asImageBitmap()
    }

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(palette.accent.copy(alpha = 0.055f))
            drawImage(
                image = noise,
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                alpha = 0.11f,
                filterQuality = FilterQuality.None,
            )
            var y = 0f
            val step = 3.dp.toPx()
            while (y < size.height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.055f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += step
            }
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = size.maxDimension * 0.75f,
                ),
                size = Size(size.width, size.height),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 10.dp, end = 16.dp)
                .background(palette.accent.copy(alpha = 0.16f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                "BETA · плёнка",
                color = palette.accent,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
            )
        }
        Spacer(Modifier.size(0.dp))
    }
}
