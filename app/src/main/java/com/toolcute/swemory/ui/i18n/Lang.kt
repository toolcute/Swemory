package com.toolcute.swemory.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLang(val code: String, val label: String) {
    RU("ru", "Русский"),
    EN("en", "English"),
    JA("ja", "日本語");

    companion object {
        fun from(code: String?): AppLang = when (code) {
            "ru" -> RU
            "ja" -> JA
            else -> EN
        }
    }
}

val LocalLang = staticCompositionLocalOf { AppLang.RU }

@Composable
fun tr(ru: String, en: String, ja: String): String = when (LocalLang.current) {
    AppLang.RU -> ru
    AppLang.EN -> en
    AppLang.JA -> ja
}

fun trFor(lang: AppLang, ru: String, en: String, ja: String): String = when (lang) {
    AppLang.RU -> ru
    AppLang.EN -> en
    AppLang.JA -> ja
}

fun localeFor(lang: AppLang): Locale = when (lang) {
    AppLang.RU -> Locale("ru", "RU")
    AppLang.EN -> Locale.ENGLISH
    AppLang.JA -> Locale.JAPANESE
}
