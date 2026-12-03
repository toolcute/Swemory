package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.BuildConfig
import com.toolcute.swemory.R
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.GlassPill
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.components.SectionTitle
import com.toolcute.swemory.ui.components.SwemoryCard
import com.toolcute.swemory.ui.components.SwemoryLogo
import com.toolcute.swemory.ui.components.SwemorySwitch
import com.toolcute.swemory.ui.components.VibeDot
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.ui.theme.SwemoryFont
import com.toolcute.swemory.ui.theme.SwemoryThemes
import com.toolcute.swemory.util.ShareHelper
import com.toolcute.swemory.util.UpdateChecker
import com.toolcute.swemory.util.UpdateInfo
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val palette = LocalSwemory.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 30.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton(
                icon = SwemoryIcons.ArrowBack,
                contentDescription = "Назад",
                onClick = onBack,
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Настройки", color = palette.text, style = MaterialTheme.typography.displayMedium)
                Text("Сделайте Swemory своим", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            }
            GlassPill {
                Text("v${BuildConfig.VERSION_NAME}", color = palette.muted, style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Тема")
        Spacer(Modifier.height(4.dp))
        Text(
            "Пять настроений интерфейса. Тема даёт +2 % к своему вайбу.",
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column {
                SwemoryThemes.forEachIndexed { index, theme ->
                    val selected = settings.themeId == theme.id
                    val swatch = if (theme.id == 1 && settings.themeId == 1) palette else theme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setTheme(theme.id) }
                            .background(if (selected) palette.accent.copy(alpha = 0.09f) else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(swatch.bg).border(1.dp, swatch.border, CircleShape))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(swatch.surface).border(1.dp, swatch.border, CircleShape))
                            Box(Modifier.size(14.dp).clip(CircleShape).background(swatch.accent))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(theme.title, color = palette.text, style = MaterialTheme.typography.titleMedium)
                            Text(
                                when {
                                    theme.id == 1 -> "системные цвета и тема"
                                    theme.dark -> "тёплая тёмная палитра"
                                    else -> "светлая палитра"
                                },
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (selected) {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape).background(palette.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(SwemoryIcons.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    if (index != SwemoryThemes.lastIndex) {
                        HorizontalDivider(color = palette.border.copy(alpha = 0.4f))
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Шрифт")
        Spacer(Modifier.height(4.dp))
        Text(
            "Плотность букв. Новый шрифт включён по умолчанию и меняется сразу.",
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FontChoiceCard(
                    label = "Старый",
                    family = SwemoryFont,
                    weight = FontWeight.Normal,
                    selected = settings.fontChoice == 0,
                    onClick = { viewModel.setFontChoice(0) },
                    modifier = Modifier.weight(1f),
                )
                FontChoiceCard(
                    label = "Обычный",
                    family = SwemoryFont,
                    weight = FontWeight.ExtraBold,
                    selected = settings.fontChoice == 1,
                    onClick = { viewModel.setFontChoice(1) },
                    modifier = Modifier.weight(1f),
                )
                FontChoiceCard(
                    label = "Системный",
                    family = FontFamily.Default,
                    weight = FontWeight.Bold,
                    selected = settings.fontChoice == 2,
                    onClick = { viewModel.setFontChoice(2) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Иконка")
        Spacer(Modifier.height(4.dp))
        Text(
            "Как Swemory выглядит на домашнем экране.",
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconStyleCard(
                    label = "Тёмная",
                    white = false,
                    selected = settings.iconStyle == 0,
                    onClick = { viewModel.setIconStyle(0) },
                    modifier = Modifier.weight(1f),
                )
                IconStyleCard(
                    label = "Белая",
                    white = true,
                    selected = settings.iconStyle == 1,
                    onClick = { viewModel.setIconStyle(1) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Любимый цвет")
        Spacer(Modifier.height(4.dp))
        Text(
            "Даёт +5 % к шансу вайба этого цвета. Вместе с темой бонусы складываются.",
            color = palette.muted,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(12.dp)) {
                Vibes.all.chunked(5).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        row.forEach { vibe ->
                            val selected = settings.favouriteVibeId == vibe.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) palette.accent.copy(alpha = 0.13f) else Color.Transparent)
                                    .border(
                                        if (selected) 1.dp else 0.dp,
                                        if (selected) palette.accent.copy(alpha = 0.6f) else Color.Transparent,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .clickable { viewModel.setFavouriteVibe(vibe.id) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                VibeDot(vibe.id, 26)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    vibe.title,
                                    color = if (selected) palette.text else palette.muted,
                                    fontSize = 9.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Эксперименты")
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SwemoryIcons.Watermark, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Плёнка поверх приложения",
                        color = palette.text,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Зерно, тонировка и виньетка как у ваших фото. Чуть живые и только на экране. Отключите, если нужен чистый интерфейс.",
                        color = palette.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.size(10.dp))
                SwemorySwitch(
                    checked = settings.betaOverlay,
                    onCheckedChange = { viewModel.setBetaOverlay(it) },
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("О приложении")
        Spacer(Modifier.height(10.dp))
        SwemoryCard {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SwemoryLogo(size = 46)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Swemory", color = palette.text, style = MaterialTheme.typography.titleLarge)
                        Text("Sweet Memory · версия ${BuildConfig.VERSION_NAME}", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Квадратные воспоминания в сверхнизком разрешении. Меньше места, больше чувств. Всё хранится только на этом устройстве.",
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Удалить можно 5 воспоминаний в неделю. Особые воспоминания не удаляются.",
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                AccentButton(
                    text = if (checking) "Проверяем GitHub..." else "Проверить обновления",
                    modifier = Modifier.fillMaxWidth(),
                    icon = SwemoryIcons.Refresh,
                    enabled = !checking,
                    onClick = {
                        scope.launch {
                            checking = true
                            checkError = null
                            update = null
                            val result = UpdateChecker.check()
                            checking = false
                            checked = true
                            result.onSuccess { info ->
                                if (UpdateChecker.isNewer(info.version)) {
                                    update = info
                                } else {
                                    update = info.copy(version = "")
                                }
                            }.onFailure {
                                checkError = it.message ?: "Не удалось связаться с GitHub"
                            }
                        }
                    },
                )
                if (checked && checkError == null) {
                    Spacer(Modifier.height(10.dp))
                    if (update?.version.isNullOrBlank()) {
                        Text(
                            "У вас последняя версия. Можно спокойно идти снимать.",
                            color = palette.accent,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else if (update != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.accent.copy(alpha = 0.11f))
                                .padding(12.dp),
                        ) {
                            Text(
                                "Доступна версия ${update!!.version}",
                                color = palette.text,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (update!!.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    update!!.notes.take(260),
                                    color = palette.muted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 5,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            AccentButton(
                                text = "Открыть релиз",
                                icon = SwemoryIcons.External,
                                onClick = {
                                    val target = update!!.downloadUrl ?: update!!.releaseUrl
                                    ShareHelper.openUrl(context, target)
                                },
                            )
                        }
                    }
                }
                if (checkError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(checkError!!, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(palette.surfaceHigh.copy(alpha = 0.7f))
                        .clickable { ShareHelper.openUrl(context, "https://github.com/toolcute/Swemory") }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("GitHub", color = palette.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(SwemoryIcons.External, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Сделано с любовью к маленьким кадрам.",
            color = palette.muted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun IconStyleCard(
    label: String,
    white: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.13f) else palette.surfaceHigh.copy(alpha = 0.45f))
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) palette.accent.copy(alpha = 0.7f) else palette.border.copy(alpha = 0.5f),
                RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (white) Color.White else Color(0xFF1B120E))
                .border(1.dp, palette.border.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = label,
                modifier = Modifier.fillMaxSize().padding(2.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = if (selected) palette.text else palette.muted,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun FontChoiceCard(
    label: String,
    family: FontFamily,
    weight: FontWeight,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSwemory.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.13f) else palette.surfaceHigh.copy(alpha = 0.45f))
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) palette.accent.copy(alpha = 0.7f) else palette.border.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Аа",
            color = if (selected) palette.accent else palette.text,
            fontFamily = family,
            fontWeight = weight,
            fontSize = 25.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (selected) palette.text else palette.muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
