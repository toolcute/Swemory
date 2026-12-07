package com.toolcute.swemory.data

/**
 * One place for the experience curve. The level itself is only a beautiful
 * number in the profile, it does not unlock anything.
 */
object Levels {
    val thresholds = listOf(
        100L,
        500L,
        1_000L,
        2_000L,
        4_000L,
        5_000L,
        10_000L,
        50_000L,
        100_000L,
    )

    fun levelFor(experience: Long): Int =
        1 + thresholds.count { experience >= it }

    fun nextThreshold(experience: Long): Long? =
        thresholds.firstOrNull { experience < it }

    fun previousThreshold(experience: Long): Long {
        val level = levelFor(experience)
        return if (level <= 1) 0L else thresholds[level - 2]
    }

    fun levelProgress(experience: Long): Float {
        val next = nextThreshold(experience) ?: return 1f
        val previous = previousThreshold(experience)
        val span = (next - previous).coerceAtLeast(1L)
        return ((experience - previous).toFloat() / span).coerceIn(0f, 1f)
    }

    fun experienceIntoLevel(experience: Long): Long {
        val next = nextThreshold(experience) ?: return thresholds.last() - previousThreshold(experience)
        return experience - previousThreshold(experience)
    }

    fun experienceForLevel(experience: Long): Long {
        val next = nextThreshold(experience) ?: return thresholds.last() - previousThreshold(experience)
        return next - previousThreshold(experience)
    }
}

data class ProgressState(
    val experience: Long = 0L,
    val coinsCents: Long = 0L,
) {
    val level: Int get() = Levels.levelFor(experience)
    val coins: Float get() = coinsCents / 100f
}

fun formatCoins(cents: Long): String {
    val whole = cents / 100
    val rest = (cents % 100).toInt().coerceAtLeast(0)
    return if (rest == 0) whole.toString() else "$whole.${rest.toString().padStart(2, '0')}"
}
