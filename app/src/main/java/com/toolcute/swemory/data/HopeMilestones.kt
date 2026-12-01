package com.toolcute.swemory.data

data class HopeMilestone(
    val photos: Int,
    val title: String,
)

object HopeMilestones {
    /**
     * One Hope is granted on first launch, then at 100 photos, 500 photos and
     * so on. The steps keep growing so the pantry always has something ahead.
     */
    val steps = listOf(
        HopeMilestone(0, "Первый запуск"),
        HopeMilestone(100, "100 воспоминаний"),
        HopeMilestone(500, "500 воспоминаний"),
        HopeMilestone(1_000, "1 000 воспоминаний"),
        HopeMilestone(2_500, "2 500 воспоминаний"),
        HopeMilestone(5_000, "5 000 воспоминаний"),
        HopeMilestone(10_000, "10 000 воспоминаний"),
        HopeMilestone(25_000, "25 000 воспоминаний"),
        HopeMilestone(50_000, "50 000 воспоминаний"),
        HopeMilestone(100_000, "100 000 воспоминаний"),
        HopeMilestone(250_000, "250 000 воспоминаний"),
        HopeMilestone(500_000, "500 000 воспоминаний"),
        HopeMilestone(1_000_000, "1 000 000 воспоминаний"),
    )

    fun nextAfter(photoCount: Int): HopeMilestone? =
        steps.firstOrNull { it.photos > photoCount }
}
