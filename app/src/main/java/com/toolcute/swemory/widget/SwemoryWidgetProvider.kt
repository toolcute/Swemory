package com.toolcute.swemory.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import com.toolcute.swemory.R
import com.toolcute.swemory.data.AppDatabase
import com.toolcute.swemory.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * A square 2 x 2 widget with a wide Monet colored border and one random
 * memory. It refreshes when the phone is unlocked and every 30 minutes.
 */
class SwemoryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAll(context)
    }

    override fun onEnabled(context: Context) {
        updateAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_USER_UNLOCKED,
            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        updateBlocking(context.applicationContext)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        fun updateAll(context: Context) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                updateBlocking(context.applicationContext)
            }
        }

        private suspend fun updateBlocking(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, SwemoryWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val prefs = Prefs(context)
            val memory = AppDatabase.get(context).memoryDao().getAll(prefs.activeSpaceKey).randomOrNull()
            val bitmap = render(context, memory?.filePath)
            val views = RemoteViews(context.packageName, R.layout.widget_swemory).apply {
                setImageViewBitmap(R.id.swemory_widget_image, bitmap)
            }
            manager.updateAppWidget(ids, views)
        }

        private fun accentColor(context: Context): Int {
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val scheme = if (night) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
                return scheme.primary.toArgb()
            }
            return if (night) 0xFFA7CB92.toInt() else 0xFF7E8F6E.toInt()
        }

        private fun render(context: Context, path: String?): Bitmap {
            val size = 512
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val accent = accentColor(context)
            val outer = RectF(0f, 0f, size.toFloat(), size.toFloat())
            val outerRadius = size * 0.2f
            canvas.drawRoundRect(
                outer,
                outerRadius,
                outerRadius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent },
            )

            val inset = size * 0.045f
            val inner = RectF(inset, inset, size - inset, size - inset)
            // Concentric radii keep the border width identical on the sides and in the corners.
            val innerRadius = outerRadius - inset
            val clip = Path().apply {
                addRoundRect(inner, innerRadius, innerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clip)

            val photo = path?.let { BitmapFactory.decodeFile(it) }
            if (photo != null) {
                val side = minOf(photo.width, photo.height)
                val left = (photo.width - side) / 2
                val top = (photo.height - side) / 2
                canvas.drawBitmap(
                    photo,
                    Rect(left, top, left + side, top + side),
                    inner,
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                )
                photo.recycle()
            } else {
                canvas.drawColor(0xFF1B120E.toInt())
                drawStar(canvas, size / 2f, size / 2f, size * 0.14f, 0xFFF2B392.toInt())
            }

            // The same gentle film layer as inside Swemory: fine scanlines
            // and a soft vignette so the widget is not cleaner than the app.
            val line = Paint().apply { color = 0x12000000 }
            var y = inner.top
            while (y < inner.bottom) {
                canvas.drawRect(inner.left, y, inner.right, y + 1.2f, line)
                y += 4.4f
            }
            val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.RadialGradient(
                    inner.centerX(),
                    inner.centerY(),
                    inner.width() * 0.74f,
                    intArrayOf(0x00000000, 0x00000000, 0x52000000),
                    floatArrayOf(0f, 0.55f, 1f),
                    android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(inner, vignette)
            canvas.restore()
            return bitmap
        }

        private fun drawStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
            val path = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius else radius * 0.42f
                val angle = Math.toRadians((-90 + i * 36).toDouble())
                val x = cx + (kotlin.math.cos(angle) * r).toFloat()
                val y = cy + (kotlin.math.sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        }
    }
}
