package com.toolcute.swemory.ui.i18n

import androidx.compose.runtime.Composable
import com.toolcute.swemory.data.formatCoins

/**
 * No coin glyph anywhere: only the amount and the word in the theme accent.
 */
@Composable
fun coinText(cents: Long): String {
    val lang = LocalLang.current
    val amount = formatCoins(cents)
    return when (lang) {
        AppLang.RU -> "$amount ${russianCoinWord(cents)}"
        AppLang.EN -> "$amount ${if (cents % 100L == 0L && cents == 100L) "coin" else "coins"}"
        AppLang.JA -> "$amount コイン"
    }
}

@Composable
fun coinWord(cents: Long): String = when (LocalLang.current) {
    AppLang.RU -> russianCoinWord(cents)
    AppLang.EN -> if (cents % 100L == 0L && cents == 100L) "coin" else "coins"
    AppLang.JA -> "コイン"
}

private fun russianCoinWord(cents: Long): String {
    if (cents % 100L != 0L) return "монет"
    val value = cents / 100L
    val lastTwo = (value % 100).toInt()
    val last = (value % 10).toInt()
    return when {
        lastTwo in 11..14 -> "монет"
        last == 1 -> "монета"
        last in 2..4 -> "монеты"
        else -> "монет"
    }
}
