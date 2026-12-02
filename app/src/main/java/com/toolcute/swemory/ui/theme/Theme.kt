package com.toolcute.swemory.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.toolcute.swemory.R
import com.toolcute.swemory.data.AppSettings
import com.toolcute.swemory.data.Vibes

data class SwemoryPalette(
    val id: Int,
    val title: String,
    val dark: Boolean,
    val bg: Color,
    val bgAlt: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val bannerStart: Color,
    val bannerEnd: Color,
    val vibeId: Int,
)

val SwemoryThemes = listOf(
    SwemoryPalette(
        id = 0,
        title = "Swemory",
        dark = true,
        bg = Color(0xFF140F0C),
        bgAlt = Color(0xFF1D1511),
        surface = Color(0xFF261A14),
        surfaceHigh = Color(0xFF35241B),
        accent = Color(0xFFF2B392),
        accentSoft = Color(0xFF6E4634),
        onAccent = Color(0xFF2A160D),
        text = Color(0xFFF7E9DD),
        muted = Color(0xFFB99C88),
        border = Color(0xFF3E2C22),
        bannerStart = Color(0xFFF7C6A8),
        bannerEnd = Color(0xFFC9835E),
        vibeId = 0,
    ),
    SwemoryPalette(
        id = 1,
        title = "Monet",
        dark = false,
        bg = Color(0xFFF2EADF),
        bgAlt = Color(0xFFE9DFD1),
        surface = Color(0xFFFBF5EC),
        surfaceHigh = Color(0xFFE7DAC8),
        accent = Color(0xFF7E8F6E),
        accentSoft = Color(0xFFC7D3B5),
        onAccent = Color(0xFF1F2A18),
        text = Color(0xFF332D26),
        muted = Color(0xFF7A6E61),
        border = Color(0xFFD6C8B5),
        bannerStart = Color(0xFFDCE8CE),
        bannerEnd = Color(0xFFAFC7A2),
        vibeId = 6,
    ),
    SwemoryPalette(
        id = 2,
        title = "Светлый",
        dark = false,
        bg = Color(0xFFF7F5F2),
        bgAlt = Color(0xFFF0ECE7),
        surface = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFEEEAE5),
        accent = Color(0xFFB26A4E),
        accentSoft = Color(0xFFF0D3C5),
        onAccent = Color(0xFFFFFFFF),
        text = Color(0xFF1E1B18),
        muted = Color(0xFF7C746C),
        border = Color(0xFFE2DCD5),
        bannerStart = Color(0xFFF7C6A8),
        bannerEnd = Color(0xFFE7A17E),
        vibeId = 4,
    ),
    SwemoryPalette(
        id = 3,
        title = "Тёмный",
        dark = true,
        bg = Color(0xFF0A0A0B),
        bgAlt = Color(0xFF111114),
        surface = Color(0xFF17171A),
        surfaceHigh = Color(0xFF222227),
        accent = Color(0xFFE9B493),
        accentSoft = Color(0xFF4A382D),
        onAccent = Color(0xFF241209),
        text = Color(0xFFF2EFEA),
        muted = Color(0xFF9A948E),
        border = Color(0xFF2A2A30),
        bannerStart = Color(0xFF5B6B8C),
        bannerEnd = Color(0xFF2D3548),
        vibeId = 8,
    ),
    SwemoryPalette(
        id = 4,
        title = "Зелёный",
        dark = true,
        bg = Color(0xFF0C150F),
        bgAlt = Color(0xFF101C14),
        surface = Color(0xFF142119),
        surfaceHigh = Color(0xFF1D2E23),
        accent = Color(0xFFA7CB92),
        accentSoft = Color(0xFF3D5A42),
        onAccent = Color(0xFF12200F),
        text = Color(0xFFECF4E8),
        muted = Color(0xFF93A98D),
        border = Color(0xFF2A4030),
        bannerStart = Color(0xFF9BC48A),
        bannerEnd = Color(0xFF4F7A55),
        vibeId = 1,
    ),
)

/**
 * A dark companion for Monet used on devices without Material You. It keeps
 * the sage and parchment soul of the light version, just after sunset.
 */
private val MonetDark = SwemoryPalette(
    id = 1,
    title = "Monet",
    dark = true,
    bg = Color(0xFF11150F),
    bgAlt = Color(0xFF161C13),
    surface = Color(0xFF1B221A),
    surfaceHigh = Color(0xFF263326),
    accent = Color(0xFFA8C79A),
    accentSoft = Color(0xFF3B4D36),
    onAccent = Color(0xFF17200F),
    text = Color(0xFFECF2E6),
    muted = Color(0xFFA5B29C),
    border = Color(0xFF35422F),
    bannerStart = Color(0xFF5A7350),
    bannerEnd = Color(0xFF2E422D),
    vibeId = 1,
)

/**
 * Monet listens to the phone: Material You colours on Android 12+ and the
 * light or dark sage palette on older versions.
 */
@Composable
private fun rememberMonetPalette(): SwemoryPalette {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val scheme = if (dark) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
        return SwemoryPalette(
            id = 1,
            title = "Monet",
            dark = dark,
            bg = scheme.background,
            bgAlt = scheme.surfaceVariant,
            surface = scheme.surface,
            surfaceHigh = scheme.surfaceVariant,
            accent = scheme.primary,
            accentSoft = scheme.secondaryContainer,
            onAccent = scheme.onPrimary,
            text = scheme.onBackground,
            muted = scheme.onSurfaceVariant,
            border = scheme.outlineVariant,
            bannerStart = scheme.primaryContainer,
            bannerEnd = scheme.tertiaryContainer,
            vibeId = nearestVibe(scheme.primary),
        )
    }
    return if (dark) MonetDark else SwemoryThemes[1]
}

private fun nearestVibe(color: Color): Int {
    val argb = color.toArgb()
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    return Vibes.all.minByOrNull { vibe ->
        val vr = (vibe.color shr 16) and 0xFF
        val vg = (vibe.color shr 8) and 0xFF
        val vb = vibe.color and 0xFF
        val dr = red - vr
        val dg = green - vg
        val db = blue - vb
        dr * dr * 0.3f + dg * dg * 0.59f + db * db * 0.11f
    }?.id ?: 1
}

@OptIn(ExperimentalTextApi::class)
private fun font(weight: Int, fontWeight: FontWeight) = androidx.compose.ui.text.font.Font(
    resId = R.font.nunito_variable,
    weight = fontWeight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val SwemoryFont = FontFamily(
    font(400, FontWeight.Normal),
    font(500, FontWeight.Medium),
    font(600, FontWeight.SemiBold),
    font(700, FontWeight.Bold),
    font(800, FontWeight.ExtraBold),
)

private fun buildTypography(
    family: FontFamily,
    bodyWeight: FontWeight,
    titleWeight: FontWeight,
): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = family,
        fontWeight = titleWeight,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = family,
        fontWeight = titleWeight,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = family,
        fontWeight = titleWeight,
        fontSize = 22.sp,
        lineHeight = 27.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontWeight = titleWeight,
        fontSize = 19.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontWeight = bodyWeight,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontWeight = bodyWeight,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

fun swemoryTypography(choice: Int): Typography = when (choice) {
    0 -> buildTypography(SwemoryFont, FontWeight.Normal, FontWeight.Bold)
    2 -> buildTypography(FontFamily.Default, FontWeight.Medium, FontWeight.Bold)
    else -> buildTypography(SwemoryFont, FontWeight.Bold, FontWeight.ExtraBold)
}

val SwemoryShapes = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

val LocalSwemory = staticCompositionLocalOf { SwemoryThemes[0] }

@Composable
fun SwemoryTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val monet = rememberMonetPalette()
    val palette = if (settings.themeId == 1) {
        monet
    } else {
        SwemoryThemes.getOrElse(settings.themeId) {
            if (isSystemInDarkTheme()) SwemoryThemes[0] else SwemoryThemes[2]
        }
    }
    val scheme = if (palette.dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentSoft,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accentSoft,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceHigh,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !palette.dark
                isAppearanceLightNavigationBars = !palette.dark
            }
        }
    }

    CompositionLocalProvider(LocalSwemory provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = swemoryTypography(settings.fontChoice),
            shapes = SwemoryShapes,
            content = content,
        )
    }
}
