package com.toolcute.swemory.ui.i18n

import androidx.compose.runtime.Composable

@Composable
fun memoriesText(count: Int): String = when (LocalLang.current) {
    AppLang.RU -> when {
        count % 10 == 1 && count % 100 != 11 -> "$count воспоминание"
        count % 10 in 2..4 && count % 100 !in 12..14 -> "$count воспоминания"
        else -> "$count воспоминаний"
    }
    AppLang.EN -> if (count == 1) "1 memory" else "$count memories"
    AppLang.JA -> "${count}つの思い出"
}

@Composable
fun postsText(count: Int): String = when (LocalLang.current) {
    AppLang.RU -> when {
        count % 10 == 1 && count % 100 != 11 -> "$count публикация"
        count % 10 in 2..4 && count % 100 !in 12..14 -> "$count публикации"
        else -> "$count публикаций"
    }
    AppLang.EN -> if (count == 1) "1 post" else "$count posts"
    AppLang.JA -> "${count}件の投稿"
}
