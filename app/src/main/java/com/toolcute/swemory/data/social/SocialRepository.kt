package com.toolcute.swemory.data.social

import com.toolcute.swemory.data.BoardItem
import com.toolcute.swemory.data.Prefs
import com.toolcute.swemory.data.ProgressStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SocialRepository(private val prefs: Prefs) {

    private val api = ApiClient(prefs)

    suspend fun candidates(): Pair<List<String>, Boolean> = withContext(Dispatchers.IO) {
        val result = api.get("/api/id/candidates", auth = false, fallback = false)
        val ids = result.json.optJSONArray("ids")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        } ?: emptyList()
        ids to result.json.optBoolean("first_account", false)
    }

    suspend fun register(name: String, password: String, requestedId: String?): AuthResult =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("name", name)
                .put("password", password)
            if (!requestedId.isNullOrBlank()) body.put("requested_id", requestedId)
            val result = api.postJson("/api/register", body, auth = false, fallback = false)
            parseAuth(result)
        }

    suspend fun login(id: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val body = JSONObject().put("id", id).put("password", password)
        val result = api.postJson("/api/login", body, auth = false, fallback = false)
        parseAuth(result)
    }

    suspend fun me(): MeResult = withContext(Dispatchers.IO) {
        val result = api.get("/api/me")
        val user = result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("bad_response", 0)
        MeResult(
            user,
            result.json.optInt("remaining_today", 0),
            result.node,
            result.json.optInt("likes_total", 0),
            result.json.optString("trinkets"),
        )
    }

    suspend fun feed(limit: Int = 30, before: Long? = null): FeedPage = withContext(Dispatchers.IO) {
        val query = buildString {
            append("/api/feed?limit=").append(limit)
            if (before != null) append("&before=").append(before)
        }
        val result = api.get(query)
        FeedPage(
            posts = result.json.optJSONArray("posts")?.toPostList(result.base) ?: emptyList(),
            node = result.node,
            remainingToday = result.json.optInt("remaining_today", 0),
            me = result.json.optJSONObject("me")?.toSocialUser(result.base),
        )
    }

    suspend fun publicProfile(id: String): PublicProfile = withContext(Dispatchers.IO) {
        val result = api.get("/api/users/${encode(id)}", auth = true)
        val user = result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("not_found", 404)
        PublicProfile(
            user = user,
            posts = result.json.optJSONArray("posts")?.toPostList(result.base) ?: emptyList(),
        )
    }

    suspend fun postDetail(id: String): PostDetail = withContext(Dispatchers.IO) {
        val result = api.get("/api/posts/${encode(id)}")
        val post = result.json.optJSONObject("post")?.toSocialPost(result.base)
            ?: throw SocialException("not_found", 404)
        val comments = result.json.optJSONArray("comments")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toSocialComment(result.base) }
        } ?: emptyList()
        PostDetail(post, comments, result.node)
    }

    suspend fun publish(
        image: ByteArray,
        description: String,
        vibeId: Int,
        locationMode: String = "hidden",
        realLat: Double? = null,
        realLon: Double? = null,
        lat: Double? = null,
        lon: Double? = null,
        place: String? = null,
    ): Pair<SocialPost, Int> = withContext(Dispatchers.IO) {
        val fields = mutableMapOf(
            "description" to description,
            "vibe_id" to vibeId.toString(),
            "location_mode" to locationMode,
        )
        if (locationMode != "hidden") {
            fields["real_lat"] = realLat?.toString() ?: ""
            fields["real_lon"] = realLon?.toString() ?: ""
            fields["lat"] = lat?.toString() ?: ""
            fields["lon"] = lon?.toString() ?: ""
            fields["place"] = place ?: ""
        }
        val result = api.postMultipart("/api/posts", fields, image)
        val post = result.json.optJSONObject("post")?.toSocialPost(result.base)
            ?: throw SocialException("bad_response", 0)
        post to result.json.optInt("remaining_today", 0)
    }

    suspend fun updatePostTags(postId: String, tags: List<String>): SocialPost =
        withContext(Dispatchers.IO) {
            val arr = JSONArray()
            tags.forEach { arr.put(it) }
            val result = api.postJson(
                "/api/posts/${encode(postId)}/tags",
                JSONObject().put("tags", arr),
            )
            result.json.optJSONObject("post")?.toSocialPost(result.base)
                ?: throw SocialException("bad_response", 0)
        }

    suspend fun updateLocation(
        postId: String,
        mode: String,
        lat: Double? = null,
        lon: Double? = null,
        place: String? = null,
    ): SocialPost = withContext(Dispatchers.IO) {
        val body = JSONObject().put("mode", mode)
        if (lat != null) body.put("lat", lat)
        if (lon != null) body.put("lon", lon)
        if (place != null) body.put("place", place)
        val result = api.patchJson("/api/posts/${encode(postId)}/location", body)
        result.json.optJSONObject("post")?.toSocialPost(result.base)
            ?: throw SocialException("bad_response", 0)
    }

    suspend fun comment(postId: String, text: String): SocialComment = withContext(Dispatchers.IO) {
        val result = api.postJson("/api/posts/${encode(postId)}/comments", JSONObject().put("text", text))
        result.json.optJSONObject("comment")?.toSocialComment(result.base)
            ?: throw SocialException("bad_response", 0)
    }

    suspend fun updateBoard(items: List<BoardItem>) = withContext(Dispatchers.IO) {
        val arr = JSONArray(ProgressStore.boardToJson(items))
        api.postJson("/api/me/board", JSONObject().put("board", arr))
        Unit
    }

    suspend fun deleteComment(id: String) = withContext(Dispatchers.IO) {
        api.delete("/api/comments/${encode(id)}")
        Unit
    }

    suspend fun deletePost(id: String) = withContext(Dispatchers.IO) {
        api.delete("/api/posts/${encode(id)}")
        Unit
    }

    suspend fun react(postId: String, kind: String): Pair<ReactionCounts, String?> =
        withContext(Dispatchers.IO) {
            val result = api.postJson("/api/posts/${encode(postId)}/reactions", JSONObject().put("kind", kind))
            val counts = result.json.optJSONObject("reactions")?.let {
                ReactionCounts(
                    heart = it.optInt("heart", 0),
                    broken = it.optInt("broken", 0),
                    strawberry = it.optInt("strawberry", 0),
                )
            } ?: ReactionCounts()
            counts to result.json.optString("my_reaction").takeIf { it.isNotBlank() }
        }

    suspend fun report(targetType: String, targetId: String, reason: String) = withContext(Dispatchers.IO) {
        api.postJson(
            "/api/reports",
            JSONObject()
                .put("target_type", targetType)
                .put("target_id", targetId)
                .put("reason", reason),
        )
        Unit
    }

    suspend fun updateName(name: String): SocialUser = withContext(Dispatchers.IO) {
        val result = api.patchJson("/api/me", JSONObject().put("name", name))
        result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("bad_response", 0)
    }

    suspend fun updateMusic(track: ProfileMusic?): SocialUser = withContext(Dispatchers.IO) {
        val body = JSONObject()
        if (track == null) {
            body.put("id", "")
        } else {
            body.put("id", track.id)
            body.put("title", track.title)
            body.put("artist", track.artist)
            body.put("url", track.url)
            body.put("page_url", track.pageUrl)
            body.put("license", track.license)
            body.put("artwork_url", track.artworkUrl)
            body.put("source", track.source)
        }
        val result = api.postJson("/api/me/music", body)
        result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("bad_response", 0)
    }

    suspend fun updateTrinkets(json: String) = withContext(Dispatchers.IO) {
        api.postJson("/api/me/trinkets", JSONObject().put("trinkets", json))
        Unit
    }

    suspend fun uploadAvatar(bytes: ByteArray): SocialUser = withContext(Dispatchers.IO) {
        val result = api.postMultipart("/api/me/avatar", emptyMap(), bytes)
        result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("bad_response", 0)
    }

    suspend fun uploadHeader(bytes: ByteArray): SocialUser = withContext(Dispatchers.IO) {
        val result = api.postMultipart("/api/me/header", emptyMap(), bytes)
        result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("bad_response", 0)
    }

    suspend fun adminOverview(): AdminOverview = withContext(Dispatchers.IO) {
        val result = api.get("/api/admin/overview")
        val counts = result.json.optJSONObject("counts")
        val server = result.json.optJSONObject("server")
        val activity = result.json.optJSONArray("activity")?.let { arr ->
            (0 until arr.length()).mapNotNull { index ->
                val a = arr.optJSONObject(index) ?: return@mapNotNull null
                AdminActivity(
                    day = a.optLong("day", 0L),
                    posts = a.optInt("posts", 0),
                    comments = a.optInt("comments", 0),
                    users = a.optInt("users", 0),
                )
            }
        } ?: emptyList()
        val topUsers = result.json.optJSONArray("top_users")?.let { arr ->
            (0 until arr.length()).mapNotNull { index ->
                val u = arr.optJSONObject(index) ?: return@mapNotNull null
                AdminUser(
                    user = u.toSocialUser(result.base),
                    posts = u.optInt("posts", 0),
                    comments = u.optInt("comments", 0),
                )
            }
        } ?: emptyList()
        val recent = result.json.optJSONArray("recent")?.let { arr ->
            (0 until arr.length()).mapNotNull { index ->
                val r = arr.optJSONObject(index) ?: return@mapNotNull null
                AdminLogEntry(
                    id = r.optLong("id", 0L),
                    actorId = r.optString("actor_id"),
                    actorName = r.optString("actor_name"),
                    action = r.optString("action"),
                    target = r.optStringOrNull("target"),
                    createdAt = r.optLong("created_at", 0L),
                )
            }
        } ?: emptyList()
        AdminOverview(
            counts = AdminCounts(
                users = counts?.optInt("users", 0) ?: 0,
                posts = counts?.optInt("posts", 0) ?: 0,
                comments = counts?.optInt("comments", 0) ?: 0,
                reports = counts?.optInt("reports", 0) ?: 0,
                reportsResolved = counts?.optInt("reports_resolved", 0) ?: 0,
                frozen = counts?.optInt("frozen", 0) ?: 0,
                staff = counts?.optInt("staff", 0) ?: 0,
                reactions = counts?.optInt("reactions", 0) ?: 0,
                usersToday = counts?.optInt("users_today", 0) ?: 0,
                postsToday = counts?.optInt("posts_today", 0) ?: 0,
                commentsToday = counts?.optInt("comments_today", 0) ?: 0,
                reportsToday = counts?.optInt("reports_today", 0) ?: 0,
                usersWeek = counts?.optInt("users_week", 0) ?: 0,
                postsWeek = counts?.optInt("posts_week", 0) ?: 0,
                commentsWeek = counts?.optInt("comments_week", 0) ?: 0,
            ),
            role = result.json.optString("role", "user"),
            server = ServerStatus(
                node = server?.optString("node", result.node) ?: result.node,
                primary = result.node == "vaio",
                php = server?.optString("php")?.takeIf { it.isNotBlank() },
                dbBytes = server?.optLong("db_bytes", 0L) ?: 0L,
                diskFree = server?.optLong("disk_free", 0L) ?: 0L,
                workerUrl = server?.optString("worker_url")?.takeIf { it.isNotBlank() },
                workerOk = server?.optJSONObject("worker")?.optBoolean("ok", false) ?: false,
                workerNode = server?.optJSONObject("worker")?.optString("node")?.takeIf { it.isNotBlank() },
                colo = server?.optString("colo")?.takeIf { it.isNotBlank() },
            ),
            activity = activity,
            topUsers = topUsers,
            recent = recent,
            perms = result.json.optStringList("perms"),
        )
    }

    suspend fun setPermissions(id: String, perms: List<String>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        perms.forEach { arr.put(it) }
        api.postJson("/api/admin/users/${encode(id)}/perms", JSONObject().put("perms", arr))
        Unit
    }

    suspend fun adminReports(): List<AdminReport> = withContext(Dispatchers.IO) {
        val result = api.get("/api/admin/reports")
        val arr = result.json.optJSONArray("reports") ?: JSONArray()
        (0 until arr.length()).mapNotNull { index ->
            val r = arr.optJSONObject(index) ?: return@mapNotNull null
            val target = r.optJSONObject("target")
            AdminReport(
                id = r.optString("id"),
                targetType = r.optString("target_type"),
                reason = r.optString("reason"),
                reporterId = r.optString("reporter_id").takeIf { it.isNotBlank() },
                reporterName = r.optString("reporter_name").takeIf { it.isNotBlank() },
                createdAt = r.optLong("created_at", 0L),
                resolved = r.optBoolean("resolved", false),
                targetKind = target?.optString("kind"),
                targetId = target?.optString("id"),
                targetText = target?.optString("text"),
                targetImage = target?.optString("image_url")?.let { absoluteMedia(result.base, it) },
                targetAuthorId = target?.optString("author_id"),
                targetAuthorName = target?.optString("author_name"),
            )
        }
    }

    suspend fun adminUsers(query: String = ""): List<AdminUser> = withContext(Dispatchers.IO) {
        val path = if (query.isBlank()) "/api/admin/users" else "/api/admin/users?q=${encode(query)}"
        val result = api.get(path)
        val arr = result.json.optJSONArray("users") ?: JSONArray()
        (0 until arr.length()).mapNotNull { index ->
            val u = arr.optJSONObject(index) ?: return@mapNotNull null
            AdminUser(
                user = u.toSocialUser(result.base),
                posts = u.optInt("posts", 0),
                comments = u.optInt("comments", 0),
            )
        }
    }

    suspend fun adminPosts(): List<SocialPost> = withContext(Dispatchers.IO) {
        val result = api.get("/api/admin/posts")
        result.json.optJSONArray("posts")?.toPostList(result.base) ?: emptyList()
    }

    suspend fun setRole(id: String, role: String) = withContext(Dispatchers.IO) {
        api.postJson("/api/admin/users/${encode(id)}/role", JSONObject().put("role", role))
        Unit
    }

    suspend fun freeze(id: String, frozen: Boolean) = withContext(Dispatchers.IO) {
        api.postJson("/api/admin/users/${encode(id)}/freeze", JSONObject().put("frozen", frozen))
        Unit
    }

    suspend fun resolveReport(id: String) = withContext(Dispatchers.IO) {
        api.postJson("/api/admin/reports/${encode(id)}/resolve", JSONObject())
        Unit
    }

    fun probe(): Pair<String, String>? = api.probe()

    private fun parseAuth(result: ApiClient.Result): AuthResult {
        val token = result.json.optString("token")
        val user = result.json.optJSONObject("user")?.toSocialUser(result.base)
            ?: throw SocialException("bad_response", 0)
        if (token.isBlank()) throw SocialException("bad_response", 0)
        return AuthResult(
            token = token,
            user = user,
            bootstrapAdmin = result.json.optBoolean("bootstrap_admin", false),
            remainingToday = result.json.optInt("remaining_today", 0),
            node = result.node,
        )
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
