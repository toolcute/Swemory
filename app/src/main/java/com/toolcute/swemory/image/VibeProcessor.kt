package com.toolcute.swemory.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.toolcute.swemory.data.Vibe
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Random
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Turns a normal camera frame into a tiny, grainy, tinted memory.
 *
 * The pipeline is intentionally lossy:
 * 1. centre crop to 1:1 and scale down to 160 px,
 * 2. crush shadows, tint the highlights, desaturate and posterise,
 * 3. add sensor grain, colour flecks, scanlines and a heavy vignette,
 * 4. double every pixel to 320 px and save a low quality JPEG.
 *
 * A finished photo is usually 8-20 KB, which is the whole point.
 */
object VibeProcessor {

    const val OUTPUT_SIZE = 320
    private const val WORK_SIZE = 160
    private const val JPEG_QUALITY = 54

    fun decodeJpeg(bytes: ByteArray): Bitmap? {
        val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val rotation = runCatching {
            when (
                ExifInterface(ByteArrayInputStream(bytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        if (rotation == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotation) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun centreSquare(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        return Bitmap.createBitmap(source, x, y, side, side)
    }

    fun process(
        source: Bitmap,
        vibe: Vibe,
        watermark: Boolean = false,
        seed: Long = System.nanoTime(),
    ): Bitmap {
        val square = centreSquare(source)
        val scaled = Bitmap.createScaledBitmap(square, WORK_SIZE, WORK_SIZE, true)
        val small = scaled.copy(Bitmap.Config.ARGB_8888, true) ?: scaled
        if (watermark) {
            val canvas = android.graphics.Canvas(small)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF6E7DA.toInt()
                textSize = 19f
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                setShadowLayer(2.4f, 0f, 1.2f, 0xBB140F0C.toInt())
            }
            val label = "Swemory"
            val x = WORK_SIZE - 7f - paint.measureText(label)
            canvas.drawText(label, x, WORK_SIZE - 8f, paint)
        }
        val input = IntArray(WORK_SIZE * WORK_SIZE)
        small.getPixels(input, 0, WORK_SIZE, 0, 0, WORK_SIZE, WORK_SIZE)

        val random = Random(seed)
        val shadowR = vibe.shadow shr 16 and 0xFF
        val shadowG = vibe.shadow shr 8 and 0xFF
        val shadowB = vibe.shadow and 0xFF
        val highR = vibe.highlight shr 16 and 0xFF
        val highG = vibe.highlight shr 8 and 0xFF
        val highB = vibe.highlight and 0xFF
        val centre = (WORK_SIZE - 1) / 2f
        val maxDist = sqrt(2f) * centre

        val output = IntArray(OUTPUT_SIZE * OUTPUT_SIZE)
        for (y in 0 until WORK_SIZE) {
            val scan = if (y % 4 == 0) 0.955f else 1f
            for (x in 0 until WORK_SIZE) {
                val sourceColor = input[y * WORK_SIZE + x]
                val sr = sourceColor shr 16 and 0xFF
                val sg = sourceColor shr 8 and 0xFF
                val sb = sourceColor and 0xFF

                var luma = (0.299f * sr + 0.587f * sg + 0.114f * sb) / 255f
                luma = ((luma - 0.04f) / 0.96f).coerceIn(0f, 1f)
                luma = ((luma - 0.5f) * 1.12f + 0.5f).coerceIn(0f, 1f)
                luma = luma.pow(vibe.gamma)

                val tintR = shadowR + (highR - shadowR) * luma
                val tintG = shadowG + (highG - shadowG) * luma
                val tintB = shadowB + (highB - shadowB) * luma

                val keep = 0.42f + (1f - vibe.saturation) * 0.20f
                var r = sr * keep + tintR * (1f - keep)
                var g = sg * keep + tintG * (1f - keep)
                var b = sb * keep + tintB * (1f - keep)

                val lift = 0.33f + 0.94f * luma
                r *= lift
                g *= lift
                b *= lift

                val colourGrain = (random.nextFloat() - 0.5f) * vibe.grain
                r += colourGrain * 0.92f
                g += colourGrain
                b += colourGrain * 1.06f

                if (random.nextFloat() < vibe.speckles) {
                    val power = 50f + random.nextFloat() * 120f
                    when (random.nextInt(3)) {
                        0 -> r += power
                        1 -> g += power
                        else -> b += power
                    }
                }

                val dx = (x - centre) / maxDist
                val dy = (y - centre) / maxDist
                val dist = sqrt(dx * dx + dy * dy)
                val vignette = (1f - vibe.vignette * 0.85f * dist * dist).coerceIn(0.18f, 1f)

                r *= vignette * scan
                g *= vignette * scan
                b *= vignette * scan

                val out = 0xFF000000.toInt() or
                    (quantise(r) shl 16) or
                    (quantise(g) shl 8) or
                    quantise(b)

                val dy2 = y * 2
                val dx2 = x * 2
                val row = dy2 * OUTPUT_SIZE + dx2
                output[row] = out
                output[row + 1] = out
                output[row + OUTPUT_SIZE] = out
                output[row + OUTPUT_SIZE + 1] = out
            }
        }

        small.recycle()
        return Bitmap.createBitmap(output, OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
    }

    private fun quantise(value: Float): Int {
        val v = value.toInt().coerceIn(0, 255)
        return (v / 15) * 15 + 7
    }

    fun saveJpeg(bitmap: Bitmap, file: File): Long {
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
        }
        return file.length()
    }

    /**
     * Builds a slightly bigger share copy with the Swemory stamp.
     */
    fun withWatermark(context: android.content.Context, source: Bitmap): Bitmap {
        val scale = 3
        val size = source.width * scale
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = false
        }
        canvas.drawBitmap(source, null, android.graphics.Rect(0, 0, size, size), paint)
        WatermarkRenderer.draw(context, canvas, size)
        return out
    }

    /** A tiny stand in for a camera roll when there are no photos yet. */
    fun placeholder(size: Int, top: Int, bottom: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x22FFFFFF
            maskFilter = android.graphics.BlurMaskFilter(size * 0.12f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(size * 0.7f, size * 0.25f, size * 0.28f, glow)
        return bitmap
    }

    fun softCircle(radius: Int, color: Int): android.graphics.Bitmap {
        val size = radius * 2
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                radius.toFloat(), radius.toFloat(), radius.toFloat(),
                intArrayOf(color, color and 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(radius.toFloat(), radius.toFloat(), radius.toFloat(), paint)
        return bitmap
    }
}
