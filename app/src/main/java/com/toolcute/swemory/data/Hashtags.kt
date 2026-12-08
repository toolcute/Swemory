package com.toolcute.swemory.data

import java.util.Locale

/**
 * Hashtag helpers shared by the viewer, the feed and the tag search panel.
 * Tags are stored and compared in lowercase without the leading '#'.
 */
object Hashtags {
    private val pattern = Regex("(?<![\\p{L}\\p{N}_])#([\\p{L}\\p{N}_]{2,24})")

    fun parse(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return pattern.findAll(text)
            .map { it.groupValues[1].lowercase(Locale.ROOT) }
            .distinct()
            .toList()
    }

    fun clean(raw: String): String? {
        val value = raw.trim().trimStart('#').lowercase(Locale.ROOT)
        if (value.length !in 2..24) return null
        if (value.any { !(it.isLetterOrDigit() || it == '_') }) return null
        return value
    }

    fun display(tag: String): String = "#$tag"

    fun merge(text: String?, extras: Collection<String>): List<String> =
        (parse(text) + extras.mapNotNull { clean(it) }).distinct()

    fun containsTag(text: String?, tag: String): Boolean {
        val cleanTag = clean(tag) ?: return false
        return parse(text).contains(cleanTag)
    }
}
