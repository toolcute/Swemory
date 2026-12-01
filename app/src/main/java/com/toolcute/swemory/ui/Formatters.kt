package com.toolcute.swemory.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val ru = Locale("ru")

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMMM yyyy, HH:mm", ru).format(Date(millis))

fun formatDay(millis: Long): String =
    SimpleDateFormat("d MMMM yyyy", ru).format(Date(millis))

fun formatShortDay(millis: Long): String =
    SimpleDateFormat("d MMM", ru).format(Date(millis))

fun formatMonthYear(millis: Long): String =
    SimpleDateFormat("MMMM yyyy", ru).format(Date(millis))

fun formatMonthRange(first: Long?, last: Long?): String {
    if (first == null || last == null) return "пока нет снимков"
    val one = SimpleDateFormat("MMMM yyyy", ru).format(Date(first))
    val two = SimpleDateFormat("MMMM yyyy", ru).format(Date(last))
    return if (one == two) one else "$one - $two"
}

fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> {
        val kb = bytes / 1024.0
        if (kb < 10) String.format(Locale("ru"), "%.1f КБ", kb)
        else "${kb.roundToInt()} КБ"
    }
    else -> String.format(Locale("ru"), "%.1f МБ", bytes / 1024.0 / 1024.0)
}

fun formatCoordinates(lat: Double, lon: Double): String =
    String.format(Locale("ru"), "%.4f, %.4f", lat, lon)

fun memoryPlace(city: String?, country: String?): String? {
    val parts = listOfNotNull(
        city?.takeIf { it.isNotBlank() },
        country?.takeIf { it.isNotBlank() },
    ).distinct()
    return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
}
