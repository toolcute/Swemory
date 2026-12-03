package com.toolcute.swemory.data

/**
 * The special memory chance: 0.1 % for the first hundred photos, then a slow
 * +0.025 percentage point step for every photo after that, capped at 10 %.
 */
object SpecialChance {
    const val BASE = 0.001
    const val STEP = 0.00025
    const val START_AFTER = 100
    const val CAP = 0.10

    fun forNextPhoto(photoCount: Int): Double {
        val extra = if (photoCount >= START_AFTER) {
            (photoCount - START_AFTER + 1) * STEP
        } else {
            0.0
        }
        return (BASE + extra).coerceAtMost(CAP)
    }

    fun percent(photoCount: Int): Double = forNextPhoto(photoCount) * 100.0

    fun formatPercent(photoCount: Int): String {
        val text = String.format(java.util.Locale("ru"), "%.3f", percent(photoCount))
            .trimEnd('0').trimEnd(',')
        return "$text%"
    }
}
