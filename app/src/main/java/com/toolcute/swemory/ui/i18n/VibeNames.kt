package com.toolcute.swemory.ui.i18n

import androidx.compose.runtime.Composable
import com.toolcute.swemory.data.Vibes

private val english = mapOf(
    0 to "Cozy",
    1 to "Calm",
    2 to "Warm",
    3 to "Night",
    4 to "Tender",
    5 to "Dreamy",
    6 to "Fresh",
    7 to "Spicy",
    8 to "Quiet",
)

private val japanese = mapOf(
    0 to "居心地のよい",
    1 to "穏やか",
    2 to "あたたかい",
    3 to "夜",
    4 to "やさしい",
    5 to "夢見がち",
    6 to "フレッシュ",
    7 to "スパイシー",
    8 to "静か",
)

fun vibeNameFor(lang: AppLang, id: Int): String = when (lang) {
    AppLang.RU -> Vibes.byId(id).title
    AppLang.EN -> english[id] ?: Vibes.byId(id).title
    AppLang.JA -> japanese[id] ?: Vibes.byId(id).title
}

@Composable
fun vibeName(id: Int): String = vibeNameFor(LocalLang.current, id)
