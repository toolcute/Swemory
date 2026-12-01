package com.toolcute.swemory.image

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.toolcute.swemory.R

/**
 * A small stamp instead of a lonely line of text: a soft dark badge, a tiny
 * photo mark, the name and a micro line. Drawn at export size so it stays
 * crisp on shared and downloaded copies.
 */
object WatermarkRenderer {

    fun draw(context: Context, canvas: Canvas, size: Int) {
        val pad = size * 0.034f
        val height = size * 0.112f
        val width = size * 0.425f
        val left = size - pad - width
        val top = size - pad - height
        val radius = height * 0.38f
        val typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.nunito_variable)
        }.getOrNull() ?: Typeface.DEFAULT

        val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xB316100D.toInt()
        }
        canvas.drawRoundRect(RectF(left, top, left + width, top + height), radius, radius, badge)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.0022f
            color = 0x55F6E7DA
        }
        canvas.drawRoundRect(
            RectF(left, top, left + width, top + height),
            radius,
            radius,
            border,
        )

        val logoX = left + height * 0.53f
        val logoY = top + height * 0.5f
        val logoRadius = height * 0.29f
        val logo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2B392.toInt() }
        canvas.drawCircle(logoX, logoY, logoRadius, logo)

        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.0024f
            color = 0xFF2A160D.toInt()
        }
        val fw = logoRadius * 1.08f
        val fh = logoRadius * 0.9f
        canvas.drawRoundRect(
            RectF(logoX - fw / 2f, logoY - fh / 2f, logoX + fw / 2f, logoY + fh / 2f),
            fw * 0.18f,
            fw * 0.18f,
            frame,
        )
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2A160D.toInt() }
        canvas.drawCircle(logoX - fw * 0.22f, logoY - fh * 0.2f, logoRadius * 0.1f, dot)
        val hill = Path().apply {
            moveTo(logoX - fw * 0.38f, logoY + fh * 0.3f)
            lineTo(logoX - fw * 0.05f, logoY - fh * 0.05f)
            lineTo(logoX + fw * 0.12f, logoY + fh * 0.18f)
            lineTo(logoX + fw * 0.36f, logoY + fh * 0.3f)
            close()
        }
        canvas.drawPath(hill, dot)

        val sparkle = Path().apply {
            val cx = logoX + logoRadius * 0.62f
            val cy = logoY - logoRadius * 0.58f
            val s = logoRadius * 0.4f
            moveTo(cx, cy - s)
            cubicTo(cx + s * 0.25f, cy - s * 0.25f, cx + s * 0.25f, cy - s * 0.25f, cx + s, cy)
            cubicTo(cx + s * 0.25f, cy + s * 0.25f, cx + s * 0.25f, cy + s * 0.25f, cx, cy + s)
            cubicTo(cx - s * 0.25f, cy + s * 0.25f, cx - s * 0.25f, cy + s * 0.25f, cx - s, cy)
            cubicTo(cx - s * 0.25f, cy - s * 0.25f, cx - s * 0.25f, cy - s * 0.25f, cx, cy - s)
            close()
        }
        canvas.drawPath(
            sparkle,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF6E7DA.toInt() },
        )

        val textX = left + height * 0.98f
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = height * 0.335f
            color = 0xFFF6E7DA.toInt()
        }
        canvas.drawText("by Swemory", textX, top + height * 0.49f, title)

        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = height * 0.205f
            color = 0x9AF6E7DA.toInt()
            letterSpacing = 0.04f
        }
        canvas.drawText("sweet memory · 320 px", textX, top + height * 0.79f, sub)
    }
}
