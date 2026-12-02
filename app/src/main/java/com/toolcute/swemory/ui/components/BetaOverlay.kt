package com.toolcute.swemory.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * The film layer. Default on, gently alive: the grain drifts, scanlines
 * breathe and the vignette softly pulses. It never captures touches.
 */
@Composable
fun BetaOverlay(modifier: Modifier = Modifier) {
    val palette = LocalSwemory.current
    val noise = remember(palette.id) {
        val size = 192
        val random = Random(2315)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val grey = random.nextInt(40, 236)
            val alpha = random.nextInt(10, 90)
            pixels[i] = (alpha shl 24) or (grey shl 16) or (grey shl 8) or grey
        }
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }.asImageBitmap()
    }

    val transition = rememberInfiniteTransition(label = "film")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "filmPhase",
    )
    val pulse = (sin(phase * 2f * PI.toFloat()) * 0.5f + 0.5f)

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(palette.accent.copy(alpha = 0.05f))

            val shiftX = (phase * 38f).toInt()
            val shiftY = (phase * 22f).toInt()
            drawImage(
                image = noise,
                dstOffset = IntOffset(-shiftX, -shiftY),
                dstSize = IntSize(
                    size.width.toInt().coerceAtLeast(1) + 80,
                    size.height.toInt().coerceAtLeast(1) + 48,
                ),
                alpha = 0.095f + pulse * 0.012f,
                filterQuality = FilterQuality.None,
            )

            val step = 3.dp.toPx()
            var y = -step + phase * step
            while (y < size.height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.05f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += step
            }

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.36f + pulse * 0.06f),
                    ),
                    center = Offset(
                        size.width / 2f + (phase - 0.5f) * 18f,
                        size.height * 0.45f,
                    ),
                    radius = size.maxDimension * 0.76f,
                ),
                size = Size(size.width, size.height),
            )
        }
    }
}
