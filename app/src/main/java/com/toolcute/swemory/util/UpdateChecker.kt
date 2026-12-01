package com.toolcute.swemory.util

import com.toolcute.swemory.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val releaseUrl: String,
    val downloadUrl: String?,
    val notes: String,
)

object UpdateChecker {

    private const val API = "https://api.github.com/repos/toolcute/Swemory/releases/latest"

    suspend fun check(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 12_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Swemory/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (connection.responseCode !in 200..299) {
                    error("GitHub ответил ${connection.responseCode}")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name").removePrefix("v").removePrefix("V")
                val url = json.optString("html_url")
                val notes = json.optString("body").take(600)
                val assets = json.optJSONArray("assets")
                var apk: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apk = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                UpdateInfo(tag, url, apk, notes)
            } finally {
                connection.disconnect()
            }
        }
    }

    fun isNewer(latest: String, current: String = BuildConfig.VERSION_NAME): Boolean {
        fun parts(value: String): List<Int> =
            value.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }
}
