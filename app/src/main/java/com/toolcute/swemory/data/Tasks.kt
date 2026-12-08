package com.toolcute.swemory.data

import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

enum class TaskPeriod { DAILY, WEEKLY, SPECIAL }

data class TaskDef(
    val id: String,
    val period: TaskPeriod,
    val titleRu: String,
    val titleEn: String,
    val titleJa: String,
    val descriptionRu: String,
    val descriptionEn: String,
    val descriptionJa: String,
    val counterKey: String? = null,
    val target: Int = 1,
    val xp: Long = 0,
    val coinsCents: Long = 0,
    val trinketId: Int? = null,
)

data class TaskState(
    val dayKey: String = currentDayKey(),
    val weekKey: String = currentWeekKey(),
    val dailyCounts: Map<String, Int> = emptyMap(),
    val weeklyCounts: Map<String, Int> = emptyMap(),
    val claimedDaily: Set<String> = emptySet(),
    val claimedWeekly: Set<String> = emptySet(),
    val specialDone: Set<String> = emptySet(),
    val specialClaimed: Set<String> = emptySet(),
) {
    fun normalized(): TaskState {
        var out = this
        if (dayKey != currentDayKey()) {
            out = out.copy(
                dayKey = currentDayKey(),
                dailyCounts = emptyMap(),
                claimedDaily = emptySet(),
            )
        }
        if (weekKey != currentWeekKey()) {
            out = out.copy(
                weekKey = currentWeekKey(),
                weeklyCounts = emptyMap(),
                claimedWeekly = emptySet(),
            )
        }
        return out
    }

    fun progress(task: TaskDef): Int {
        val raw = when (task.period) {
            TaskPeriod.DAILY -> dailyCounts[task.counterKey].orZero()
            TaskPeriod.WEEKLY -> weeklyCounts[task.counterKey].orZero()
            TaskPeriod.SPECIAL -> if (task.id in specialDone) task.target else 0
        }
        return raw.coerceAtMost(task.target)
    }

    fun done(task: TaskDef): Boolean = progress(task) >= task.target

    fun claimed(task: TaskDef): Boolean = when (task.period) {
        TaskPeriod.DAILY -> task.id in claimedDaily
        TaskPeriod.WEEKLY -> task.id in claimedWeekly
        TaskPeriod.SPECIAL -> task.id in specialClaimed
    }

    private fun Int?.orZero(): Int = this ?: 0
}

object Tasks {
    val daily = listOf(
        TaskDef(
            "daily_photo", TaskPeriod.DAILY,
            "Снять 3 воспоминания", "Take 3 memories", "思い出を3枚撮る",
            "Три новых кадра в MemoryCam", "Three new shots in MemoryCam", "MemoryCamで新しい写真を3枚",
            counterKey = "photos", target = 3, xp = 12, coinsCents = 1000,
        ),
        TaskDef(
            "daily_comment", TaskPeriod.DAILY,
            "Написать комментарий", "Write a comment", "コメントを書く",
            "Оставь тёплое слово под чужим воспоминанием", "Leave a kind word under someone's memory", "誰かの思い出にやさしい言葉を残す",
            counterKey = "comments", target = 1, xp = 10, coinsCents = 1500,
        ),
        TaskDef(
            "daily_like", TaskPeriod.DAILY,
            "Поставить реакцию", "Leave a reaction", "リアクションする",
            "Сердечко или разбитое сердце под постом", "A heart or a broken heart under a post", "投稿にハートかブロークンハートを",
            counterKey = "likes", target = 1, xp = 5, coinsCents = 1200,
        ),
        TaskDef(
            "daily_publish", TaskPeriod.DAILY,
            "Выложить воспоминание", "Publish a memory", "思い出を投稿する",
            "Один пост в Memory List", "One post in Memory List", "Memory Listに1件投稿",
            counterKey = "posts", target = 1, xp = 20, coinsCents = 2000,
        ),
    )

    val weekly = listOf(
        TaskDef(
            "weekly_photo", TaskPeriod.WEEKLY,
            "Снять 40 воспоминаний", "Take 40 memories", "思い出を40枚撮る",
            "Сорок новых кадров за неделю", "Forty new shots in a week", "1週間に40枚の新しい写真",
            counterKey = "photos", target = 40, xp = 120, coinsCents = 5000, trinketId = 131,
        ),
        TaskDef(
            "weekly_publish", TaskPeriod.WEEKLY,
            "Выложить 7 воспоминаний", "Publish 7 memories", "思い出を7件投稿する",
            "Семь постов в Memory List за неделю", "Seven posts in Memory List in a week", "1週間にMemory Listへ7件投稿",
            counterKey = "posts", target = 7, xp = 120, coinsCents = 5000, trinketId = 56,
        ),
    )

    val special = listOf(
        TaskDef(
            "first_memory", TaskPeriod.SPECIAL,
            "Снять первое воспоминание", "Take your first memory", "最初の思い出を撮る",
            "Первый кадр в MemoryCam", "The first shot in MemoryCam", "MemoryCamで最初の1枚",
            xp = 10, coinsCents = 1500, trinketId = 53,
        ),
        TaskDef(
            "post_calm", TaskPeriod.SPECIAL,
            "Выложить воспоминание с вайбом «Спокойный»", "Publish a memory with the Calm vibe", "「穏やか」の思い出を投稿",
            "Пост в Memory List с вайбом «Спокойный»", "A Memory List post with the Calm vibe", "「穏やか」の雰囲気でMemory Listに投稿",
            xp = 5, coinsCents = 100, trinketId = 54,
        ),
        TaskDef(
            "post_spicy", TaskPeriod.SPECIAL,
            "Выложить воспоминание с вайбом «Пряный»", "Publish a memory with the Spicy vibe", "「スパイシー」の思い出を投稿",
            "Пост в Memory List с вайбом «Пряный»", "A Memory List post with the Spicy vibe", "「スパイシー」の雰囲気でMemory Listに投稿",
            xp = 50, trinketId = 79,
        ),
        TaskDef(
            "post_warm", TaskPeriod.SPECIAL,
            "Выложить воспоминание с вайбом «Тёплый»", "Publish a memory with the Warm vibe", "「あたたかい」の思い出を投稿",
            "Пост в Memory List с вайбом «Тёплый»", "A Memory List post with the Warm vibe", "「あたたかい」の雰囲気でMemory Listに投稿",
            xp = 6, coinsCents = 700, trinketId = 102,
        ),
        TaskDef(
            "post_dreamy", TaskPeriod.SPECIAL,
            "Выложить воспоминание с вайбом «Мечтательный»", "Publish a memory with the Dreamy vibe", "「夢見がち」の思い出を投稿",
            "Пост в Memory List с вайбом «Мечтательный»", "A Memory List post with the Dreamy vibe", "「夢見がち」の雰囲気でMemory Listに投稿",
            trinketId = 82,
        ),
        TaskDef(
            "post_quiet", TaskPeriod.SPECIAL,
            "Выложить воспоминание с вайбом «Тихий»", "Publish a memory with the Quiet vibe", "「静か」の思い出を投稿",
            "Пост в Memory List с вайбом «Тихий»", "A Memory List post with the Quiet vibe", "「静か」の雰囲気でMemory Listに投稿",
            xp = 25, coinsCents = 1000, trinketId = 104,
        ),
        TaskDef(
            "friend_comment", TaskPeriod.SPECIAL,
            "Получить комментарий от @Friend", "Get a comment from @Friend", "@Friendからコメントをもらう",
            "Комментарий от @Friend под вашим постом", "A comment from @Friend under your post", "あなたの投稿への@Friendのコメント",
            coinsCents = 2000, trinketId = 86,
        ),
        TaskDef(
            "delete_memory", TaskPeriod.SPECIAL,
            "Удалить воспоминание", "Delete a memory", "思い出を削除する",
            "Одно удалённое воспоминание", "One deleted memory", "思い出を1つ削除",
            xp = 20, trinketId = 112,
        ),
        TaskDef(
            "question_text", TaskPeriod.SPECIAL,
            "Написать пост или комментарий с символом ?", "Post or comment with a ? symbol", "「?」を含む投稿やコメント",
            "Пост или комментарий, в котором есть «?»", "A post or comment containing a question mark", "「?」を含む投稿またはコメント",
            xp = 8, coinsCents = 800, trinketId = 119,
        ),
        TaskDef(
            "post_location", TaskPeriod.SPECIAL,
            "Выложить воспоминание с геометкой", "Publish a memory with a location", "位置情報付きの思い出を投稿",
            "Пост в Memory List с видимой геометкой", "A Memory List post with a visible location", "位置情報を表示したMemory Listへの投稿",
            xp = 25, coinsCents = 3000, trinketId = 55,
        ),
    )

    val all = daily + weekly + special
    private val byId = all.associateBy { it.id }

    fun get(id: String): TaskDef? = byId[id]

    fun currentDayKey(): String = LocalDate.now().toString()

    fun currentWeekKey(): String {
        val date = LocalDate.now()
        val week = date.get(WeekFields.ISO.weekOfWeekBasedYear())
        val year = date.get(WeekFields.ISO.weekBasedYear())
        return "$year-$week"
    }
}

private fun currentDayKey(): String = Tasks.currentDayKey()
private fun currentWeekKey(): String = Tasks.currentWeekKey()
