package com.toolcute.swemory.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Tiny JSON codecs for the per-account progress, trinkets and tasks. They are
 * stored in SharedPreferences snapshots so every account keeps its own set.
 */
object ProgressStore {

    fun trinketsToJson(state: TrinketState): String {
        val owned = JSONObject()
        state.owned.sorted().forEach { id -> owned.put(id.toString(), state.obtainedAt[id] ?: 0L) }
        val names = JSONObject()
        state.customNames.forEach { (id, name) -> if (name.isNotBlank()) names.put(id.toString(), name) }
        val board = JSONArray()
        state.board.forEach { item ->
            board.put(
                JSONObject()
                    .put("id", item.trinketId)
                    .put("x", item.x.toDouble())
                    .put("y", item.y.toDouble())
                    .put("name", item.customName),
            )
        }
        return JSONObject()
            .put("owned", owned)
            .put("names", names)
            .put("board", board)
            .toString()
    }

    fun trinketsFromJson(raw: String?): TrinketState {
        if (raw.isNullOrBlank()) return TrinketState()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return TrinketState()
        val ownedObj = root.optJSONObject("owned")
        val owned = mutableSetOf<Int>()
        val obtained = mutableMapOf<Int, Long>()
        if (ownedObj != null) {
            ownedObj.keys().forEach { key ->
                val id = key.toIntOrNull() ?: return@forEach
                if (id !in Trinkets.realIds) return@forEach
                owned += id
                obtained[id] = ownedObj.optLong(key, 0L)
            }
        }
        val names = mutableMapOf<Int, String>()
        root.optJSONObject("names")?.let { obj ->
            obj.keys().forEach { key ->
                val id = key.toIntOrNull() ?: return@forEach
                val name = obj.optString(key)
                if (name.isNotBlank()) names[id] = name.take(40)
            }
        }
        val board = mutableListOf<BoardItem>()
        root.optJSONArray("board")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optInt("id", 0)
                if (id !in Trinkets.realIds) continue
                if (id !in owned) {
                    owned += id
                    if (id !in obtained) obtained[id] = 0L
                }
                board += BoardItem(
                    trinketId = id,
                    x = o.optDouble("x", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                    y = o.optDouble("y", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                    customName = o.optString("name").take(40),
                )
            }
        }
        return TrinketState(owned, obtained, names, board.distinctBy { it.trinketId }.take(12))
    }

    fun tasksToJson(state: TaskState): String {
        fun counts(map: Map<String, Int>) = JSONObject().apply {
            map.forEach { (k, v) -> put(k, v) }
        }
        fun set(values: Set<String>) = JSONArray().apply { values.forEach { put(it) } }
        return JSONObject()
            .put("day", state.dayKey)
            .put("week", state.weekKey)
            .put("daily", counts(state.dailyCounts))
            .put("weekly", counts(state.weeklyCounts))
            .put("claimedDaily", set(state.claimedDaily))
            .put("claimedWeekly", set(state.claimedWeekly))
            .put("specialDone", set(state.specialDone))
            .put("specialClaimed", set(state.specialClaimed))
            .toString()
    }

    fun tasksFromJson(raw: String?): TaskState {
        if (raw.isNullOrBlank()) return TaskState().normalized()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return TaskState().normalized()
        fun readCounts(name: String): Map<String, Int> {
            val obj = root.optJSONObject(name) ?: return emptyMap()
            return obj.keys().asSequence().associateWith { key -> obj.optInt(key, 0) }
        }
        fun readSet(name: String): Set<String> {
            val arr = root.optJSONArray(name) ?: return emptySet()
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
        }
        return TaskState(
            dayKey = root.optString("day", Tasks.currentDayKey()),
            weekKey = root.optString("week", Tasks.currentWeekKey()),
            dailyCounts = readCounts("daily"),
            weeklyCounts = readCounts("weekly"),
            claimedDaily = readSet("claimedDaily"),
            claimedWeekly = readSet("claimedWeekly"),
            specialDone = readSet("specialDone"),
            specialClaimed = readSet("specialClaimed"),
        ).normalized()
    }

    fun tagsToJson(tags: Map<String, Set<String>>): String {
        val root = JSONObject()
        tags.forEach { (key, values) ->
            if (key.isBlank() || values.isEmpty()) return@forEach
            val arr = JSONArray()
            values.forEach { arr.put(it) }
            root.put(key, arr)
        }
        return root.toString()
    }

    fun tagsFromJson(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val out = mutableMapOf<String, Set<String>>()
        root.keys().forEach { key ->
            val arr = root.optJSONArray(key) ?: return@forEach
            val values = (0 until arr.length())
                .mapNotNull { Hashtags.clean(arr.optString(it)) }
                .toSet()
            if (values.isNotEmpty()) out[key] = values
        }
        return out
    }

    fun boardToJson(items: List<BoardItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.trinketId)
                    .put("x", item.x.toDouble())
                    .put("y", item.y.toDouble())
                    .put("name", item.customName),
            )
        }
        return arr.toString()
    }

    fun boardFromServer(raw: String?): List<BoardItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<BoardItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optInt("id", 0)
            if (id !in Trinkets.realIds) continue
            out += BoardItem(
                trinketId = id,
                x = o.optDouble("x", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                y = o.optDouble("y", 0.5).toFloat().coerceIn(0.04f, 0.96f),
                customName = o.optString("name").take(40),
            )
        }
        return out.distinctBy { it.trinketId }.take(12)
    }
}
