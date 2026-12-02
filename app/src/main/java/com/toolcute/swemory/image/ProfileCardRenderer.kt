package com.toolcute.swemory.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.toolcute.swemory.R
import com.toolcute.swemory.data.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CardPalette(
    val bg: Int,
    val surface: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val accent2: Int,
    val onAccent: Int,
)

object ProfileCardRenderer {

    fun render(
        context: Context,
        profile: UserProfile,
        memories: Int,
        special: Int,
        topVibe: String,
        palette: CardPalette,
        avatar: Bitmap?,
        header: Bitmap? = null,
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.nunito_variable)
        }.getOrNull() ?: Typeface.DEFAULT
        val bold = Typeface.create(typeface, Typeface.BOLD)

        canvas.drawColor(palette.bg)

        val card = RectF(40f, 40f, 1040f, 1310f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface }
        canvas.drawRoundRect(card, 58f, 58f, cardPaint)

        canvas.save()
        val banner = Path().apply {
            addRoundRect(RectF(40f, 40f, 1040f, 430f), 58f, 58f, Path.Direction.CW)
        }
        canvas.clipPath(banner)
        if (header != null) {
            val side = minOf(header.width, header.height)
            val left = (header.width - side) / 2
            val top = (header.height - side) / 2
            val src = android.graphics.Rect(left, top, left + side, top + side)
            val dst = RectF(40f, 40f, 1040f, 430f)
            canvas.drawBitmap(header, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    40f, 260f, 40f, 430f,
                    0x0016100D, 0xCC16100D.toInt(), Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(dst, shade)
        } else {
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    40f, 40f, 1040f, 430f,
                    palette.accent2, palette.accent, Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(RectF(40f, 40f, 1040f, 430f), bannerPaint)
        }
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(palette.onAccent, if (header == null) 34 else 12) }
        canvas.drawCircle(880f, 150f, 220f, glow)
        canvas.restore()

        val avatarPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawCircle(190f, 410f, 100f, avatarPaint.apply { color = palette.surface })
        canvas.save()
        canvas.clipPath(Path().apply { addCircle(190f, 410f, 91f, Path.Direction.CW) })
        if (avatar != null) {
            val rect = RectF(99f, 319f, 281f, 501f)
            canvas.drawBitmap(avatar, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawColor(palette.accent2)
            val letter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onAccent
                textSize = 100f
                textAlign = Paint.Align.CENTER
                this.typeface = bold
            }
            canvas.drawText(
                profile.idWord.take(1).uppercase(Locale.getDefault()),
                190f,
                445f,
                letter,
            )
        }
        canvas.restore()

        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.text
            textSize = 62f
            this.typeface = bold
        }
        val displayName = profile.name.ifBlank { "Без имени" }
        canvas.drawText(displayName.take(22), 320f, 500f, namePaint)

        val idPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted
            textSize = 36f
            this.typeface = typeface
        }
        canvas.drawText("@${profile.idWord}", 322f, 552f, idPaint)

        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(palette.text, 30) }
        canvas.drawRect(100f, 610f, 980f, 612f, divider)

        drawStat(canvas, 200f, 700f, memories.toString(), "воспоминаний", palette, bold, typeface)
        drawStat(canvas, 540f, 700f, special.toString(), "особых", palette, bold, typeface)
        val days = ((System.currentTimeMillis() - profile.firstLaunch) / 86_400_000L).coerceAtLeast(0)
        drawStat(canvas, 880f, 700f, maxOf(1L, days).toString(), "дней со мной", palette, bold, typeface)

        val vibePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
        val vibeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onAccent
            textSize = 32f
            this.typeface = bold
            textAlign = Paint.Align.CENTER
        }
        val label = "чаще всего: $topVibe"
        val pillWidth = vibeText.measureText(label) + 90f
        canvas.drawRoundRect(
            RectF(540f - pillWidth / 2f, 790f, 540f + pillWidth / 2f, 866f),
            38f, 38f, vibePaint,
        )
        canvas.drawText(label, 540f, 840f, vibeText)

        canvas.drawRect(100f, 950f, 980f, 952f, divider)

        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.text
            textSize = 34f
            this.typeface = bold
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Мои маленькие воспоминания", 540f, 1040f, footer)
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted
            textSize = 28f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val date = SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(Date(profile.firstLaunch))
        canvas.drawText("первый день · $date", 540f, 1092f, sub)
        canvas.drawText("сделано в Swemory · v1.9", 540f, 1192f, sub.also { it.textSize = 24f })

        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
        canvas.drawCircle(135f, 1240f, 26f, logoPaint)
        val logoDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface }
        canvas.drawCircle(135f, 1240f, 13f, logoDot)
        val logoDot2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.onAccent }
        canvas.drawCircle(135f, 1240f, 6f, logoDot2)

        return bitmap
    }

    private fun drawStat(
        canvas: Canvas,
        x: Float,
        baseline: Float,
        value: String,
        label: String,
        palette: CardPalette,
        bold: Typeface,
        regular: Typeface,
    ) {
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.text
            textSize = 62f
            textAlign = Paint.Align.CENTER
            this.typeface = bold
        }
        canvas.drawText(value, x, baseline, valuePaint)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.muted
            textSize = 27f
            textAlign = Paint.Align.CENTER
            this.typeface = regular
        }
        canvas.drawText(label, x, baseline + 42f, labelPaint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}
