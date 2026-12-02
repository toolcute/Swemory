package com.toolcute.swemory.image

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.toolcute.swemory.R

/**
 * Legacy fallback watermark for older memories. New photos get their mark
 * drawn inside the film pipeline, so it picks up the same grain and tint.
 */
object WatermarkRenderer {
    fun draw(context: Context, canvas: Canvas, size: Int) {
        val typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.nunito_variable)
        }.getOrNull() ?: Typeface.DEFAULT
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = size * 0.085f
            color = 0xFFF6E7DA.toInt()
            setShadowLayer(size * 0.008f, 0f, size * 0.004f, 0xBB140F0C.toInt())
        }
        val margin = size * 0.05f
        canvas.drawText("Swemory", margin, size - margin, paint)
    }
}
