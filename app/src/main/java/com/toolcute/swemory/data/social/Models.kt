package com.toolcute.swemory.data.social

import com.toolcute.swemory.data.BoardItem
import com.toolcute.swemory.data.ProgressStore
import org.json.JSONArray
import org.json.JSONObject

data class SocialUser(
    val id: String,
    val name: String,
    val role: String,
    val verified: Boolean,
    val frozen: Boolean,
    val avatarUrl: String?,
    val headerUrl: String?,
    val createdAt: Long,
    val board: List<BoardItem> = emptyList(),
    val perms: List<String> = emptyList(),
    val likes500: Boolean = false,
    val music: ProfileMusic? = null,
) {
    val isStaff: Boolean get() = role == "admin" || role == "moderator"
    val isAdmin: Boolean get() = role == "admin"

    /** Admin always can; a moderator only when the developer granted the flag. */
    fun canModerate(perm: String): Boolean =
        isAdmin || (role == "moderator" && perm in perms)
    val roleLabel: String
        get() = when (role) {
            "admin" -> "Разработчик"
            "moderator" -> "Модератор"
            "star" -> "Со звёздочкой!"
            else -> ""
        }
    val isStar: Boolean get() = role == "star"
}

data class ProfileMusic(
    val id: String,
    val title: String,
    val artist: String,
    val url: String,
    val pageUrl: String = "",
    val license: String = "",
    val duration: String = "",
    val artworkUrl: String = "",
    val source: String = "",
)

data class PostLocation(
    val mode: String = "hidden",
    val lat: Double? = null,
    val lon: Double? = null,
    val place: String? = null,
    val canManage: Boolean = false,
    val realLat: Double? = null,
    val realLon: Double? = null,
) {
    val visible: Boolean get() = mode != "hidden" && lat != null && lon != null
}

data class ReactionCounts(
    val heart: Int = 0,
    val broken: Int = 0,
    val strawberry: Int = 0,
) {
    fun of(kind: String): Int = when (kind) {
        "heart" -> heart
        "broken" -> broken
        "strawberry" -> strawberry
        else -> 0
    }
}

data class SocialPost(
    val id: String,
    val imageUrl: String,
    val description: String,
    val tags: List<String> = emptyList(),
    val vibeId: Int,
    val createdAt: Long,
    val author: SocialUser,
    val reactions: ReactionCounts,
    val myReaction: String?,
    val comments: Int,
    val location: PostLocation = PostLocation(),
)

data class SocialComment(
    val id: String,
    val text: String,
    val createdAt: Long,
    val author: SocialUser,
)

data class FeedPage(
    val posts: List<SocialPost>,
    val node: String,
    val remainingToday: Int,
    val me: SocialUser?,
)

data class PostDetail(
    val post: SocialPost,
    val comments: List<SocialComment>,
    val node: String,
)

data class AuthResult(
    val token: String,
    val user: SocialUser,
    val bootstrapAdmin: Boolean,
    val remainingToday: Int,
    val node: String,
)

data class MeResult(
    val user: SocialUser,
    val remainingToday: Int,
    val node: String,
    val likesTotal: Int = 0,
    val trinkets: String = "",
)

data class PublicProfile(
    val user: SocialUser,
    val posts: List<SocialPost>,
)

data class AdminCounts(
    val users: Int = 0,
    val posts: Int = 0,
    val comments: Int = 0,
    val reports: Int = 0,
    val reportsResolved: Int = 0,
    val frozen: Int = 0,
    val staff: Int = 0,
    val reactions: Int = 0,
    val usersToday: Int = 0,
    val postsToday: Int = 0,
    val commentsToday: Int = 0,
    val reportsToday: Int = 0,
    val usersWeek: Int = 0,
    val postsWeek: Int = 0,
    val commentsWeek: Int = 0,
)

data class AdminActivity(
    val day: Long = 0L,
    val posts: Int = 0,
    val comments: Int = 0,
    val users: Int = 0,
)

data class AdminLogEntry(
    val id: Long = 0L,
    val actorId: String = "",
    val actorName: String = "",
    val action: String = "",
    val target: String? = null,
    val createdAt: Long = 0L,
)

data class ServerStatus(
    val node: String,
    val primary: Boolean,
    val php: String? = null,
    val dbBytes: Long = 0,
    val diskFree: Long = 0,
    val workerUrl: String? = null,
    val workerOk: Boolean = false,
    val workerNode: String? = null,
    val colo: String? = null,
)

data class AdminOverview(
    val counts: AdminCounts,
    val role: String,
    val server: ServerStatus,
    val activity: List<AdminActivity> = emptyList(),
    val topUsers: List<AdminUser> = emptyList(),
    val recent: List<AdminLogEntry> = emptyList(),
    val perms: List<String> = emptyList(),
)

data class AdminReport(
    val id: String,
    val targetType: String,
    val reason: String,
    val reporterId: String?,
    val reporterName: String?,
    val createdAt: Long,
    val resolved: Boolean,
    val targetKind: String?,
    val targetId: String?,
    val targetText: String?,
    val targetImage: String?,
    val targetAuthorId: String?,
    val targetAuthorName: String?,
)

data class AdminUser(
    val user: SocialUser,
    val posts: Int,
    val comments: Int,
)

fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = optString(key, "")
    return value.ifBlank { null }
}

fun JSONObject.optStringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).mapNotNull { index ->
        arr.optString(index).takeIf { it.isNotBlank() }
    }
}

fun JSONObject.toSocialUser(base: String): SocialUser = SocialUser(
    id = optString("id"),
    name = optString("name"),
    role = optString("role", "user"),
    verified = optBoolean("verified", false),
    frozen = optBoolean("frozen", false),
    avatarUrl = optStringOrNull("avatar_url")?.let { absoluteMedia(base, it) },
    headerUrl = optStringOrNull("header_url")?.let { absoluteMedia(base, it) },
    createdAt = optLong("created_at", 0L),
    board = ProgressStore.boardFromServer(optStringOrNull("board")),
    perms = optStringList("perms"),
    likes500 = optBoolean("likes500", false),
    music = optJSONObject("music")?.toProfileMusic(),
)

fun JSONObject.toProfileMusic(): ProfileMusic? {
    val id = optString("id").takeIf { it.isNotBlank() } ?: return null
    return ProfileMusic(
        id = id,
        title = optString("title"),
        artist = optString("artist"),
        url = optString("url"),
        pageUrl = optString("page_url"),
        license = optString("license"),
        duration = optString("duration"),
        artworkUrl = optString("artwork_url"),
        source = optString("source"),
    )
}

fun JSONObject.toReactionCounts(): ReactionCounts {
    val r = optJSONObject("reactions") ?: JSONObject()
    return ReactionCounts(
        heart = r.optInt("heart", 0),
        broken = r.optInt("broken", 0),
        strawberry = r.optInt("strawberry", 0),
    )
}

fun JSONObject.toSocialPost(base: String): SocialPost = SocialPost(
    id = optString("id"),
    imageUrl = absoluteMedia(base, optString("image_url")),
    description = optString("description"),
    tags = optStringList("tags"),
    vibeId = optInt("vibe_id", 1),
    createdAt = optLong("created_at", 0L),
    author = optJSONObject("author")?.toSocialUser(base)
        ?: SocialUser("unknown", "unknown", "user", false, false, null, null, 0L),
    reactions = toReactionCounts(),
    myReaction = optStringOrNull("my_reaction"),
    comments = optInt("comments", 0),
    location = optJSONObject("location")?.let { l ->
        PostLocation(
            mode = l.optString("mode", "hidden"),
            lat = if (l.has("lat") && !l.isNull("lat")) l.optDouble("lat") else null,
            lon = if (l.has("lon") && !l.isNull("lon")) l.optDouble("lon") else null,
            place = l.optString("place").takeIf { it.isNotBlank() },
            canManage = l.optBoolean("can_manage", false),
            realLat = if (l.has("real_lat") && !l.isNull("real_lat")) l.optDouble("real_lat") else null,
            realLon = if (l.has("real_lon") && !l.isNull("real_lon")) l.optDouble("real_lon") else null,
        )
    } ?: PostLocation(),
)

fun JSONObject.toSocialComment(base: String): SocialComment = SocialComment(
    id = optString("id"),
    text = optString("text"),
    createdAt = optLong("created_at", 0L),
    author = optJSONObject("author")?.toSocialUser(base)
        ?: SocialUser("unknown", "unknown", "user", false, false, null, null, 0L),
)

fun JSONArray.toPostList(base: String): List<SocialPost> {
    val out = ArrayList<SocialPost>(length())
    for (i in 0 until length()) {
        val item = optJSONObject(i) ?: continue
        out += item.toSocialPost(base)
    }
    return out
}

fun absoluteMedia(base: String, path: String?): String {
    if (path.isNullOrBlank()) return ""
    if (path.startsWith("http://") || path.startsWith("https://")) return path
    return base.trimEnd('/') + "/" + path.trimStart('/')
}
