package com.toolcute.swemory.data.social

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Small translation helper. MyMemory is free and does not need a key; the
 * source language is detected locally from the script so the request always
 * uses an explicit language pair.
 */
class TranslationService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4000, TimeUnit.MILLISECONDS)
        .readTimeout(9000, TimeUnit.MILLISECONDS)
        .callTimeout(11000, TimeUnit.MILLISECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, String>()

    suspend fun translate(text: String, target: String): String? = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext clean
        val source = detectSource(clean)
        if (source == target) return@withContext clean
        val key = "$source|$target|$clean"
        cache[key]?.let { return@withContext it }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=$source%7C$target"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Swemory/1.6 (Android)")
            .get()
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                if (root.optInt("responseStatus", 0) != 200) return@runCatching null
                val translated = root.optJSONObject("responseData")?.optString("translatedText")
                    ?.takeIf { it.isNotBlank() && !it.startsWith("'") }
                if (translated != null) cache[key] = translated
                translated
            }
        }.getOrNull()
    }

    private fun detectSource(text: String): String {
        var cyrillic = 0
        var japanese = 0
        var latin = 0
        for (ch in text) {
            when {
                ch in '\u0400'..'\u04FF' -> cyrillic++
                ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF' -> japanese++
                ch in 'A'..'Z' || ch in 'a'..'z' -> latin++
            }
        }
        return when {
            japanese > 0 -> "ja"
            cyrillic >= latin && cyrillic > 0 -> "ru"
            latin > 0 -> "en"
            else -> "en"
        }
    }
}
