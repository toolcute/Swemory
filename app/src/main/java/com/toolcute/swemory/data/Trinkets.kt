package com.toolcute.swemory.data

import kotlin.random.Random
import java.time.LocalDate

enum class Rarity {
    COMMON,
    RARE,
    SPECIAL,
    LEGENDARY,
    UNIQUE,
}

sealed class TrinketSource {
    data class Banner(val bannerId: String) : TrinketSource()
    data class Task(val taskId: String) : TrinketSource()
    data object Developer : TrinketSource()
    data object Moderator : TrinketSource()
}

data class Trinket(
    val id: Int,
    val rarity: Rarity,
    val source: TrinketSource,
)

data class Banner(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val titleJa: String,
    val color: Int,
    val itemCount: Int,
    val items: List<Int>,
    val eternal: Boolean = false,
)

data class BoardItem(
    val trinketId: Int,
    val x: Float,
    val y: Float,
    val customName: String = "",
)

data class TrinketState(
    val owned: Set<Int> = emptySet(),
    val obtainedAt: Map<Int, Long> = emptyMap(),
    val customNames: Map<Int, String> = emptyMap(),
    val board: List<BoardItem> = emptyList(),
) {
    val ownedList: List<Int> get() = owned.sorted()
    fun nameOf(id: Int): String = customNames[id].orEmpty()
    fun isOnBoard(id: Int): Boolean = board.any { it.trinketId == id }
}

object Trinkets {
    val banners: List<Banner> = listOf(
        Banner(
            "satiated", "Сытые нулевые", "Satiated Zeroes", "満たされたゼロたち",
            0xFF8FE01C.toInt(), 18,
            listOf(1, 3, 36, 47, 68, 72, 83, 84, 101, 105, 106, 107, 108, 109, 110, 113, 114, 118),
        ),
        Banner(
            "notfunny", "Не смешное", "Not Funny", "笑えない",
            0xFFE00000.toInt(), 18,
            listOf(4, 11, 18, 21, 57, 59, 60, 61, 64, 65, 66, 69, 74, 76, 78, 116, 117, 123),
        ),
        Banner(
            "multiverse1", "Мультиверс ч.1", "Multiverse pt.1", "マルチバース 前編",
            0xFFFFA6D4.toInt(), 20,
            listOf(12, 25, 28, 29, 34, 38, 39, 41, 62, 63, 77, 88, 89, 90, 91, 92, 93, 94, 95, 96),
        ),
        Banner(
            "multiverse2", "Мультиверс ч.2", "Multiverse pt.2", "マルチバース 後編",
            0xFFA64FD0.toInt(), 20,
            listOf(13, 14, 15, 17, 20, 22, 23, 24, 26, 30, 32, 33, 35, 40, 42, 43, 44, 52, 85, 103),
        ),
        Banner(
            "tasty", "Вкусные штуки", "Tasty Things", "おいしいもの",
            0xFF9FD3F0.toInt(), 16,
            listOf(31, 37, 45, 49, 100, 111, 120, 122, 124, 125, 126, 127, 128, 129, 130, 131),
        ),
        Banner(
            "being", "Бытие", "Being", "存在",
            0xFFF2CF5A.toInt(), 23,
            listOf(2, 5, 6, 7, 8, 9, 10, 16, 19, 46, 48, 50, 51, 67, 70, 71, 73, 75, 80, 81, 97, 98, 99),
            eternal = true,
        ),
    )

    private val legendary = setOf(113, 114, 4, 65, 62, 25, 91, 23, 26, 126, 50, 75)
    private val rare = setOf(
        8, 10, 14, 15, 16,
        18, 19, 24, 28, 30,
        31, 40, 41, 46, 49, 59,
        60, 67, 76, 81,
        84, 85, 90,
        92, 93, 97, 108, 120,
    )

    private val taskSources: Map<Int, String> = mapOf(
        53 to "first_memory",
        54 to "post_calm",
        79 to "post_spicy",
        102 to "post_warm",
        82 to "post_dreamy",
        104 to "post_quiet",
        86 to "friend_comment",
        112 to "delete_memory",
        119 to "question_text",
        55 to "post_location",
        56 to "weekly_publish",
    )

    private val bannerById: Map<Int, Banner> =
        banners.flatMap { banner -> banner.items.map { it to banner } }.toMap()

    val removed = setOf(27, 58, 87, 121)

    val all: List<Trinket> = (1..132).filterNot { it in removed }.map { id ->
        when {
            id == 115 -> Trinket(id, Rarity.UNIQUE, TrinketSource.Developer)
            id == 132 -> Trinket(id, Rarity.UNIQUE, TrinketSource.Moderator)
            taskSources.containsKey(id) -> Trinket(id, Rarity.SPECIAL, TrinketSource.Task(taskSources.getValue(id)))
            id in legendary -> Trinket(id, Rarity.LEGENDARY, TrinketSource.Banner(bannerById.getValue(id).id))
            id in rare -> Trinket(id, Rarity.RARE, TrinketSource.Banner(bannerById.getValue(id).id))
            else -> Trinket(id, Rarity.COMMON, TrinketSource.Banner(bannerById.getValue(id).id))
        }
    }

    val realIds: Set<Int> = all.map { it.id }.toSet()

    private val byId: Map<Int, Trinket> = all.associateBy { it.id }

    fun get(id: Int): Trinket = byId[id] ?: byId.getValue(1)
    val monthlyBannerIds = listOf(
        "satiated", "notfunny", "multiverse1", "multiverse2", "tasty",
        "satiated", "notfunny", "multiverse1", "multiverse2", "tasty",
        "satiated", "multiverse1",
    )

    fun bannerForMonth(month: Int): Banner =
        banner(monthlyBannerIds[(month - 1).coerceIn(0, 11)]) ?: banners.first()

    fun activeTemporary(month: Int = LocalDate.now().monthValue): Banner = bannerForMonth(month)

    fun canPull(bannerId: String, month: Int = LocalDate.now().monthValue): Boolean {
        val banner = banner(bannerId) ?: return false
        return banner.eternal || banner.id == bannerForMonth(month).id
    }

    fun monthsFor(bannerId: String): List<Int> =
        monthlyBannerIds.mapIndexedNotNull { index, id -> if (id == bannerId) index + 1 else null }

    fun nextMonthFor(bannerId: String, from: Int = LocalDate.now().monthValue): Int? {
        val months = monthsFor(bannerId)
        return months.firstOrNull { it > from } ?: months.firstOrNull()
    }

    fun banner(id: String): Banner? = banners.firstOrNull { it.id == id }
    fun bannerOf(id: Int): Banner? = bannerById[id]
    fun rarityOf(id: Int): Rarity = get(id).rarity
    fun countByRarity(banner: Banner, rarity: Rarity): Int =
        banner.items.count { rarityOf(it) == rarity }

    fun pull(bannerId: String, owned: Set<Int>, random: Random): Int? {
        val banner = banner(bannerId) ?: return null
        val available = banner.items.filter { it !in owned }
        if (available.isEmpty()) return null
        val roll = random.nextInt(100)
        val wanted = when {
            roll < 3 -> Rarity.LEGENDARY
            roll < 20 -> Rarity.RARE
            else -> Rarity.COMMON
        }
        val exact = available.filter { rarityOf(it) == wanted }
        val fallback = if (exact.isEmpty()) available else exact
        return fallback.random(random)
    }
}
