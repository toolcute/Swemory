package com.toolcute.swemory.data

import kotlin.math.pow

/**
 * Ten colour moods. Every photo gets exactly one of them.
 * The integer values are stored in the database, so do not reorder.
 */
data class Vibe(
    val id: Int,
    val title: String,
    val subtitle: String,
    val color: Long,
    val shadow: Int,
    val highlight: Int,
    val gamma: Float,
    val saturation: Float,
    val grain: Int,
    val speckles: Float,
    val vignette: Float,
)

object Vibes {
    val all = listOf(
        Vibe(
            id = 0,
            title = "Уютный",
            subtitle = "коричневый",
            color = 0xFF9C6A48,
            shadow = 0xFF160C07.toInt(),
            highlight = 0xFFE0AE82.toInt(),
            gamma = 1.18f,
            saturation = 0.72f,
            grain = 24,
            speckles = 0.010f,
            vignette = 0.58f,
        ),
        Vibe(
            id = 1,
            title = "Спокойный",
            subtitle = "зелёный",
            color = 0xFF7E9E63,
            shadow = 0xFF040D07.toInt(),
            highlight = 0xFFA9C77C.toInt(),
            gamma = 1.30f,
            saturation = 0.78f,
            grain = 30,
            speckles = 0.018f,
            vignette = 0.62f,
        ),
        Vibe(
            id = 2,
            title = "Тёплый",
            subtitle = "янтарный",
            color = 0xFFD9A441,
            shadow = 0xFF170E05.toInt(),
            highlight = 0xFFF2CD7B.toInt(),
            gamma = 1.12f,
            saturation = 0.84f,
            grain = 22,
            speckles = 0.010f,
            vignette = 0.48f,
        ),
        Vibe(
            id = 3,
            title = "Ночной",
            subtitle = "индиго",
            color = 0xFF48579C,
            shadow = 0xFF04050D.toInt(),
            highlight = 0xFF7483C6.toInt(),
            gamma = 1.32f,
            saturation = 0.68f,
            grain = 28,
            speckles = 0.012f,
            vignette = 0.64f,
        ),
        Vibe(
            id = 4,
            title = "Нежный",
            subtitle = "персиковый",
            color = 0xFFD89A8C,
            shadow = 0xFF170B0C.toInt(),
            highlight = 0xFFF0C5BC.toInt(),
            gamma = 1.20f,
            saturation = 0.62f,
            grain = 21,
            speckles = 0.008f,
            vignette = 0.46f,
        ),
        Vibe(
            id = 5,
            title = "Мечтательный",
            subtitle = "лавандовый",
            color = 0xFF9B7FB8,
            shadow = 0xFF0B0712.toInt(),
            highlight = 0xFFC8B4E2.toInt(),
            gamma = 1.22f,
            saturation = 0.68f,
            grain = 26,
            speckles = 0.012f,
            vignette = 0.56f,
        ),
        Vibe(
            id = 6,
            title = "Свежий",
            subtitle = "мятный",
            color = 0xFF6FB7A4,
            shadow = 0xFF04120E.toInt(),
            highlight = 0xFF9FDCCD.toInt(),
            gamma = 1.20f,
            saturation = 0.78f,
            grain = 24,
            speckles = 0.010f,
            vignette = 0.52f,
        ),
        Vibe(
            id = 7,
            title = "Пряный",
            subtitle = "терракотовый",
            color = 0xFFA34E3F,
            shadow = 0xFF140605.toInt(),
            highlight = 0xFFD27B60.toInt(),
            gamma = 1.25f,
            saturation = 0.84f,
            grain = 29,
            speckles = 0.014f,
            vignette = 0.60f,
        ),
        Vibe(
            id = 8,
            title = "Тихий",
            subtitle = "дымчатый",
            color = 0xFF9AA0A6,
            shadow = 0xFF07080A.toInt(),
            highlight = 0xFFC4C9CE.toInt(),
            gamma = 1.16f,
            saturation = 0.24f,
            grain = 20,
            speckles = 0.006f,
            vignette = 0.44f,
        ),
        Vibe(
            id = 9,
            title = "Солнечный",
            subtitle = "золотистый",
            color = 0xFFE08A35,
            shadow = 0xFF160B03.toInt(),
            highlight = 0xFFF7BA5F.toInt(),
            gamma = 1.10f,
            saturation = 0.90f,
            grain = 23,
            speckles = 0.012f,
            vignette = 0.44f,
        ),
    )

    fun byId(id: Int): Vibe = all.getOrElse(id) { all[0] }

    /**
     * The selected app theme gives +2 percentage points to its matching vibe,
     * the favourite colour gives +5. The rest of the 100 % is shared evenly
     * between all other vibes, so the sum is always exactly 100.
     */
    fun weights(themeVibeId: Int, favouriteVibeId: Int): List<Double> {
        val bonus = IntArray(all.size)
        bonus[themeVibeId.coerceIn(0, 9)] += 2
        bonus[favouriteVibeId.coerceIn(0, 9)] += 5
        val chosen = bonus.count { it > 0 }
        val selectedTotal = (0 until all.size)
            .filter { bonus[it] > 0 }
            .sumOf { 10.0 + bonus[it] }
        val rest = (100.0 - selectedTotal) / (all.size - chosen).coerceAtLeast(1)
        return (0 until all.size).map { index ->
            if (bonus[index] > 0) 10.0 + bonus[index] else rest
        }
    }

    fun pick(themeVibeId: Int, favouriteVibeId: Int, random: java.util.Random): Int {
        val weights = weights(themeVibeId, favouriteVibeId)
        val roll = random.nextDouble() * 100.0
        var acc = 0.0
        for (i in weights.indices) {
            acc += weights[i]
            if (roll <= acc) return i
        }
        return weights.lastIndex
    }

    /** Approximate perceived brightness of a colour, 0..1. */
    fun luminance(argb: Int): Float {
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return (0.299f * r + 0.587f * g + 0.114f * b).pow(1.0f)
    }
}
