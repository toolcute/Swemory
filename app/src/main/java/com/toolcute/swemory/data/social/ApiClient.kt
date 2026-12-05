package com.toolcute.swemory.data.social

import com.toolcute.swemory.data.Prefs
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class SocialException(
    val code: String,
    val status: Int,
    val suggestions: List<String> = emptyList(),
    message: String? = null,
) : Exception(message ?: code)

class ApiClient(private val prefs: Prefs) {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val imageMedia = "image/jpeg".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(9000, TimeUnit.MILLISECONDS)
        .writeTimeout(9000, TimeUnit.MILLISECONDS)
        .callTimeout(11000, TimeUnit.MILLISECONDS)
        .build()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(2200, TimeUnit.MILLISECONDS)
        .readTimeout(2600, TimeUnit.MILLISECONDS)
        .callTimeout(3000, TimeUnit.MILLISECONDS)
        .build()

    private val uploadClient = OkHttpClient.Builder()
        .connectTimeout(3000, TimeUnit.MILLISECONDS)
        .readTimeout(30000, TimeUnit.MILLISECONDS)
        .writeTimeout(30000, TimeUnit.MILLISECONDS)
        .callTimeout(45000, TimeUnit.MILLISECONDS)
        .build()

    data class Result(
        val json: JSONObject,
        val node: String,
        val base: String,
    )

    val primaryBase: String
        get() = prefs.serverBaseOverride.ifBlank { SocialConfig.PRIMARY }
    val fallbackBase: String
        get() = SocialConfig.FALLBACK

    fun get(path: String, auth: Boolean = true, fallback: Boolean = true): Result =
        execute("GET", path, null, null, auth, fallback, upload = false)

    fun postJson(path: String, body: JSONObject, auth: Boolean = true, fallback: Boolean = true): Result =
        execute("POST", path, body, null, auth, fallback, upload = false)

    fun patchJson(path: String, body: JSONObject, auth: Boolean = true, fallback: Boolean = true): Result =
        execute("PATCH", path, body, null, auth, fallback, upload = false)

    fun delete(path: String, auth: Boolean = true, fallback: Boolean = true): Result =
        execute("DELETE", path, null, null, auth, fallback, upload = false)

    fun postMultipart(
        path: String,
        fields: Map<String, String>,
        image: ByteArray?,
        imageField: String = "image",
        auth: Boolean = true,
        fallback: Boolean = true,
    ): Result {
        val form = MultipartBody.Builder().setType(MultipartBody.FORM)
        fields.forEach { (key, value) -> form.addFormDataPart(key, value) }
        if (image != null) {
            form.addFormDataPart(imageField, "memory.jpg", image.toRequestBody(imageMedia))
        }
        return execute("POST", path, null, form.build(), auth, fallback, upload = true)
    }

    /** Lightweight reachability check used by the List header and settings. */
    fun probe(): Pair<String, String>? {
        val bases = listOf(primaryBase to "vaio", fallbackBase to "cloudflare")
        for ((base, node) in bases) {
            try {
                val request = Request.Builder().url(base.trimEnd('/') + "/api/health").get().build()
                probeClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val parsed = runCatching { JSONObject(body) }.getOrNull()
                        return (parsed?.optString("node")?.ifBlank { node } ?: node) to base
                    }
                }
            } catch (_: IOException) {
                // try the next node
            }
        }
        return null
    }

    private fun execute(
        method: String,
        path: String,
        body: JSONObject?,
        multipart: RequestBody?,
        auth: Boolean,
        allowFallback: Boolean,
        upload: Boolean,
    ): Result {
        val bases = buildList {
            add(primaryBase)
            if (allowFallback) add(fallbackBase)
        }
        var lastError: SocialException? = null
        var lastIo: IOException? = null
        for ((index, base) in bases.withIndex()) {
            val isPrimary = index == 0
            val node = if (base == fallbackBase && base != primaryBase) "cloudflare" else "vaio"
            try {
                val result = executeOnce(method, base, path, body, multipart, auth, upload)
                val parsedNode = result.optString("node").ifBlank { node }
                return Result(result, parsedNode, base)
            } catch (e: SocialException) {
                if (e.status in 500..599 && isPrimary && allowFallback) {
                    lastError = e
                    continue
                }
                throw e
            } catch (e: IOException) {
                lastIo = e
                if (isPrimary && allowFallback) continue
                throw SocialException("network", 0, message = e.message)
            }
        }
        throw lastError ?: SocialException("network", 0, message = lastIo?.message)
    }

    private fun executeOnce(
        method: String,
        base: String,
        path: String,
        body: JSONObject?,
        multipart: RequestBody?,
        auth: Boolean,
        upload: Boolean,
    ): JSONObject {
        val url = base.trimEnd('/') + "/" + path.trimStart('/')
        val builder = Request.Builder().url(url)
        if (auth) {
            prefs.serverToken?.takeIf { it.isNotBlank() }?.let {
                builder.header("Authorization", "Bearer $it")
            }
        }
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete()
            "PATCH" -> builder.patch(body?.toString()?.toRequestBody(jsonMedia) ?: ByteArray(0).toRequestBody(jsonMedia))
            else -> builder.post(multipart ?: body?.toString()?.toRequestBody(jsonMedia) ?: ByteArray(0).toRequestBody(jsonMedia))
        }
        val http = if (upload) uploadClient else client
        http.newCall(builder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsed = runCatching { JSONObject(raw) }.getOrNull()
                val code = parsed?.optString("error")?.ifBlank { "http_${response.code}" } ?: "http_${response.code}"
                val suggestions = parsed?.optJSONArray("suggestions")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                } ?: emptyList()
                throw SocialException(code, response.code, suggestions)
            }
            return if (raw.isBlank()) JSONObject() else runCatching { JSONObject(raw) }
                .getOrElse { throw SocialException("bad_json", response.code) }
        }
    }
}

object SocialConfig {
    // Primary: the Sony VAIO, exposed with Tailscale Funnel (stable HTTPS).
    const val PRIMARY = "https://swemory.tailf08c43.ts.net"
    // Free failover: Cloudflare Worker + D1.
    const val FALLBACK = "https://swemory.cutetool.workers.dev"
}
