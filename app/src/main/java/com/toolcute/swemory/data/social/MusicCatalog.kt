package com.toolcute.swemory.data.social

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Music is never stored on Swemory servers. We keep only track metadata and a
 * preview link. Deezer and Apple Music provide legal 30-second previews with a
 * broad Russian/CIS catalogue; ccMixter remains an open Creative Commons
 * fallback when neither service answers.
 */
object MusicCatalog {
    private const val DEEZER = "https://api.deezer.com/search"
    private const val ITUNES = "https://itunes.apple.com/search"
    private const val CCMIXTER = "https://ccmixter.org/api/query"

    /**
     * Curated CIS starting suggestions. Explicit search is not limited: users
     * can still find any artist, we only keep the default shelf neutral.
     */
    private val popularQueries = listOf(
        "Кризис Лучшее чувство",
        "CUPSIZE",
        "MACAN",
        "Баста",
        "Скриптонит",
        "Три дня дождя",
        "Zivert",
        "Династия",
    )

    suspend fun search(query: String): List<ProfileMusic> = withContext(Dispatchers.IO) {
        val text = query.trim()
        if (text.isBlank()) return@withContext popular()
        try {
            val result = deezer(text, 30)
            if (result.isNotEmpty()) return@withContext result
        } catch (_: Exception) {
        }
        try {
            val result = itunes(text, 30)
            if (result.isNotEmpty()) return@withContext result
        } catch (_: Exception) {
        }
        try {
            ccmixter(text)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun popular(): List<ProfileMusic> = coroutineScope {
        popularCache?.let { return@coroutineScope it }
        val groups = popularQueries.map { query ->
            async(Dispatchers.IO) {
                try {
                    val deezer = deezer(query, 2)
                    if (deezer.isNotEmpty()) return@async deezer
                } catch (_: Exception) {
                }
                try {
                    itunes(query, 2)
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }.awaitAll()
        val seen = mutableSetOf<String>()
        val out = ArrayList<ProfileMusic>()
        groups.flatten().forEach { track ->
            if (seen.add(track.id)) out += track
        }
        out.take(24).also { popularCache = it }
    }

    @Volatile
    private var popularCache: List<ProfileMusic>? = null


    /** Deezer preview links are time-signed, so ask for a fresh one before playing. */
    suspend fun resolvePlaybackUrl(music: ProfileMusic): String = withContext(Dispatchers.IO) {
        if (music.source.equals("deezer", ignoreCase = true) && music.id.isNotBlank()) {
            try {
                val json = getJson("https://api.deezer.com/track/" + encode(music.id))
                val fresh = json.optString("preview")
                if (fresh.isNotBlank()) return@withContext fresh
            } catch (_: Exception) {
            }
        }
        music.url
    }

    private fun deezer(query: String, limit: Int): List<ProfileMusic> {
        val json = getJson(DEEZER + "?q=" + encode(query) + "&limit=" + limit)
        val arr = json.optJSONArray("data") ?: return emptyList()
        val out = ArrayList<ProfileMusic>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val preview = item.optString("preview")
            if (preview.isBlank()) continue
            val album = item.optJSONObject("album")
            val artwork = album?.optString("cover_big").orEmpty()
                .ifBlank { album?.optString("cover_medium").orEmpty() }
            out += ProfileMusic(
                id = item.optString("id"),
                title = clean(item.optString("title")).ifBlank { "Без названия" },
                artist = clean(item.optJSONObject("artist")?.optString("name").orEmpty())
                    .ifBlank { "Deezer artist" },
                url = preview,
                pageUrl = item.optString("link"),
                license = "Deezer · 30-сек превью",
                duration = formatDuration(item.optInt("duration", 0)),
                artworkUrl = artwork,
                source = "deezer",
            )
        }
        return out
    }

    private fun itunes(query: String, limit: Int): List<ProfileMusic> {
        val json = getJson(
            ITUNES + "?term=" + encode(query) + "&entity=song&limit=" + limit + "&country=ru",
        )
        val arr = json.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<ProfileMusic>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val preview = item.optString("previewUrl")
            if (preview.isBlank()) continue
            val artwork = item.optString("artworkUrl100")
                .replace("100x100", "600x600")
            out += ProfileMusic(
                id = item.optString("trackId"),
                title = clean(item.optString("trackName")).ifBlank { "Без названия" },
                artist = clean(item.optString("artistName")).ifBlank { "Apple Music artist" },
                url = preview,
                pageUrl = item.optString("trackViewUrl"),
                license = "Apple Music · 30-сек превью",
                duration = formatDuration(item.optLong("trackTimeMillis", 0L) / 1000L),
                artworkUrl = artwork,
                source = "itunes",
            )
        }
        return out
    }

    private fun ccmixter(query: String): List<ProfileMusic> {
        val url = CCMIXTER + "?f=json&limit=24&search=" + encode(query)
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Swemory/1.9 (Android)")
            setRequestProperty("Referer", "https://ccmixter.org/")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("ccMixter ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(body)
            val out = ArrayList<ProfileMusic>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val music = item.toMixterMusic() ?: continue
                out += music
            }
            return out
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONObject.toMixterMusic(): ProfileMusic? {
        val id = optString("upload_id").takeIf { it.isNotBlank() } ?: return null
        val file = audioFile() ?: return null
        val url = file.optString("download_url").takeIf { it.isNotBlank() } ?: return null
        val title = clean(optString("upload_name")).ifBlank { "Без названия" }
        val artist = clean(
            optString("user_real_name").ifBlank { optString("user_name") },
        ).ifBlank { "ccMixter artist" }
        val duration = file.optJSONObject("file_format_info")?.optString("ps").orEmpty()
        return ProfileMusic(
            id = id,
            title = title,
            artist = artist,
            url = url,
            pageUrl = optString("file_page_url"),
            license = optString("license_name"),
            duration = duration,
            source = "ccmixter",
        )
    }

    private fun JSONObject.audioFile(): JSONObject? {
        val raw = opt("files") ?: return null
        val files = when (raw) {
            is JSONArray -> (0 until raw.length()).mapNotNull { raw.optJSONObject(it) }
            is JSONObject -> listOf(raw)
            else -> emptyList()
        }
        return files.firstOrNull { file ->
            val mime = file.optJSONObject("file_format_info")?.optString("mime_type").orEmpty()
            val name = file.optString("file_name")
            file.optString("download_url").isNotBlank() &&
                (mime.startsWith("audio/", ignoreCase = true) ||
                    name.endsWith(".mp3", ignoreCase = true))
        }
    }

    private fun getJson(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Swemory/1.9 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return ""
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }

    private fun formatDuration(seconds: Long): String = formatDuration(seconds.toInt())

    private fun clean(value: String): String =
        runCatching { Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
            .getOrDefault(value.trim())
}
