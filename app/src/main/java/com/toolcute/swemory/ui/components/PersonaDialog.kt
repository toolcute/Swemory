package com.toolcute.swemory.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.toolcute.swemory.data.Vibes
import com.toolcute.swemory.data.social.SocialUser
import com.toolcute.swemory.ui.MemoryStats
import com.toolcute.swemory.ui.i18n.AppLang
import com.toolcute.swemory.ui.i18n.LocalLang
import com.toolcute.swemory.ui.i18n.tr
import com.toolcute.swemory.ui.i18n.vibeNameFor
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * «Моя кикимора!!!» - a living blob instead of the old card pager. The persona
 * borrows the colour of the current vibe, blinks, reacts to taps and can take
 * the person on a short tour across all Swemory tabs.
 */
@Composable
fun PersonaDialog(
    user: SocialUser,
    stats: MemoryStats,
    initialVibeId: Int,
    onDismiss: () -> Unit,
    onStartTour: () -> Unit,
) {
    val palette = LocalSwemory.current
    val lang = LocalLang.current
    val scope = rememberCoroutineScope()

    var moodId by remember { mutableIntStateOf(Vibes.byId(initialVibeId).id) }
    var muted by remember { mutableStateOf(false) }
    var line by remember { mutableStateOf("") }
    var summaryOn by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    var thinking by remember { mutableStateOf(false) }

    val vibe = Vibes.byId(moodId)
    val vibeTitle = vibeNameFor(lang, vibe.id)
    val tint by animateColorAsState(Color(vibe.color), tween(700), label = "persona-tint")

    fun greeting(): String = when (lang) {
        AppLang.RU -> "Привет! Я твоя кикимора. Сегодня во мне живёт «$vibeTitle»."
        AppLang.EN -> "Hi! I am your kikimora. Today I feel «$vibeTitle»."
        AppLang.JA -> "こんにちは！私はあなたのキキーモラ。今日は「$vibeTitle」です。"
    }

    fun tapLine(): String {
        val index = (taps - 1).coerceAtLeast(0)
        return when (lang) {
            AppLang.RU -> listOf(
                "Ты меня нашёл. Я как раз думал о «$vibeTitle».",
                "Ещё раз? Мне щекотно.",
                "Внутри меня живёт «$vibeTitle». Не спрашивай как.",
                "Погладь ещё, я запомню этот момент.",
                "Если хочешь, я расскажу, что умеет Swemory.",
            )[index % 5]
            AppLang.EN -> listOf(
                "You found me. I was just thinking about «$vibeTitle».",
                "Again? That tickles.",
                "There is «$vibeTitle» living inside me. Do not ask how.",
                "Pat me again, I will remember this moment.",
                "If you want, I can show you what Swemory can do.",
            )[index % 5]
            AppLang.JA -> listOf(
                "見つけてくれたね。「$vibeTitle」のことを考えていたよ。",
                "もう一回？くすぐったい。",
                "私の中には「$vibeTitle」が住んでいるの。理由は聞かないで。",
                "もう一度なでて。この瞬間を覚えておくね。",
                "よかったら、Swemoryの機能を案内するよ。",
            )[index % 5]
        }
    }

    fun thoughts(): List<String> = when (lang) {
        AppLang.RU -> listOf(
            "Самое тёплое фото - то, которое не успел удалить.",
            "Плёнка помнит больше, чем галерея.",
            "Хороший день пахнет чем-то знакомым.",
            "Иногда достаточно одного кадра, чтобы вернуться.",
            "Если долго смотреть на облака, они начинают смотреть в ответ.",
            "Особые воспоминания не удаляются. Как и хорошие люди.",
        )
        AppLang.EN -> listOf(
            "The warmest photo is the one you almost deleted.",
            "Film remembers more than a gallery.",
            "A good day smells like something familiar.",
            "One frame is enough to come back.",
            "If you stare at clouds long enough, they stare back.",
            "Special memories cannot be deleted. Neither can good people.",
        )
        AppLang.JA -> listOf(
            "消さなくてよかった写真が、いちばん温かい。",
            "フィルムはギャラリーより多くを覚えている。",
            "いい日は、どこか懐かしい匂いがする。",
            "一枚の写真で、あの場所に戻れる。",
            "雲を長く見ていると、雲もこちらを見てくる。",
            "特別な思い出は消せない。いい人と同じで。",
        )
    }

    fun summary(): String {
        val topVibe = stats.topVibe?.let { vibeNameFor(lang, it.vibeId) } ?: "-"
        return when (lang) {
            AppLang.RU ->
                "Твой вайб сейчас - «$vibeTitle». Воспоминаний: ${stats.total}, особых: ${stats.special}, дней с Swemory: ${stats.daysActive}. Чаще всего ты выбираешь «$topVibe»."
            AppLang.EN ->
                "Your current vibe is «$vibeTitle». Memories: ${stats.total}, special: ${stats.special}, days with Swemory: ${stats.daysActive}. Most often you choose «$topVibe»."
            AppLang.JA ->
                "今の雰囲気は「$vibeTitle」。思い出 ${stats.total}枚、特別 ${stats.special}枚、Swemoryと ${stats.daysActive}日。いちばん多いのは「$topVibe」。"
        }
    }

    fun speak(value: String) {
        summaryOn = false
        thinking = false
        line = value
    }

    LaunchedEffect(Unit) { line = greeting() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(palette.bg)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.22f),
                            palette.bg.copy(alpha = 0.97f),
                            palette.bg,
                        ),
                        radius = 1200f,
                    ),
                ),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Моя кикимора!!!", "My kikimora!!!", "私のキキーモラ!!!"),
                            color = palette.text,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            tr(
                                "Это визуализация твоего вайба",
                                "This is a visualization of your vibe",
                                "あなたの雰囲気のビジュアル",
                            ),
                            color = palette.muted,
                            fontSize = 10.sp,
                        )
                    }
                    IconCircleButton(SwemoryIcons.Close, tr("Закрыть", "Close", "閉じる")) { onDismiss() }
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 168.dp, max = 232.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PersonaBlob(
                        tint = tint,
                        blinkPhase = Random.nextInt(),
                        moodId = moodId,
                        onTap = {
                            taps += 1
                            if (!muted) speak(tapLine())
                        },
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surface.copy(alpha = 0.9f))
                        .border(1.dp, tint.copy(alpha = 0.3f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when {
                            muted -> tr("Я молчу, но всё чувствую.", "I am quiet, but I still feel.", "静かにしているけど、感じているよ。")
                            thinking -> tr("Думаю…", "Thinking…", "考え中…")
                            line.isBlank() -> greeting()
                            else -> line
                        },
                        color = palette.text,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersonaAction(
                        label = if (muted) tr("Говори", "Speak", "話して") else tr("Тише", "Quiet", "静かに"),
                        icon = if (muted) SwemoryIcons.Sun else SwemoryIcons.Moon,
                        active = muted,
                        modifier = Modifier.weight(1f),
                    ) {
                        muted = !muted
                        if (muted) {
                            line = ""
                        } else {
                            speak(greeting())
                        }
                    }
                    PersonaAction(
                        label = tr("Настроение", "Mood", "気分"),
                        icon = SwemoryIcons.Sparkle,
                        modifier = Modifier.weight(1f),
                    ) {
                        moodId = (moodId + 1) % Vibes.all.size
                        if (!muted) {
                            val nextTitle = vibeNameFor(lang, moodId)
                            speak(
                                when (lang) {
                                    AppLang.RU -> "Новое настроение: «$nextTitle». Как тебе?"
                                    AppLang.EN -> "New mood: «$nextTitle». How do you like it?"
                                    AppLang.JA -> "新しい気分は「$nextTitle」。どう？"
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersonaAction(
                        label = tr("Итоги вайба", "Vibe summary", "雰囲気のまとめ"),
                        icon = SwemoryIcons.Feed,
                        active = summaryOn,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (muted) muted = false
                        summaryOn = true
                        line = summary()
                    }
                    PersonaAction(
                        label = tr("Случайная мысль", "Random thought", "ひとりごと"),
                        icon = SwemoryIcons.Hope,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (muted) muted = false
                        thinking = true
                        scope.launch {
                            kotlinx.coroutines.delay(420)
                            speak(thoughts().random())
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                AccentButton(
                    text = tr("Расскажи о функциях Swemory", "Tell me about Swemory", "Swemoryの機能を教えて"),
                    icon = SwemoryIcons.Person,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onDismiss()
                        onStartTour()
                    },
                )

                Spacer(Modifier.height(18.dp))
            }
            BetaOverlay()
        }
    }
}

@Composable
private fun PersonaAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalSwemory.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (active) palette.accent.copy(alpha = 0.2f) else palette.surface)
            .border(
                1.dp,
                if (active) palette.accent.copy(alpha = 0.6f) else palette.border.copy(alpha = 0.7f),
                CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) palette.accent else palette.muted, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = if (active) palette.accent else palette.text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun PersonaBlob(
    tint: Color,
    blinkPhase: Int,
    moodId: Int,
    onTap: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val bounce = remember { Animatable(1f) }
    val drift = rememberInfiniteTransition(label = "persona-drift")
    val phase by drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val blink by drift.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 5600
                0f at 0
                0f at 4800
                1f at 5000
                0f at 5200
                0f at 5600
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )
    val bob by drift.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )

    Canvas(
        modifier = Modifier
            .size(210.dp)
            .graphicsLayer {
                scaleX = bounce.value
                scaleY = 2f - bounce.value
            }
            .pointerInput(moodId) {
                detectTapGestures {
                    onTap()
                    scope.launch {
                        bounce.snapTo(0.9f)
                        bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 600f))
                    }
                }
            },
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f + bob
        val r = size.minDimension * 0.30f

        drawBlobLobes(cx, cy, r, phase, tint)
        drawBlobBody(cx, cy, r, phase, tint)
        drawEyes(cx, cy, r, blink)
    }
}

private fun DrawScope.drawBlobLobes(
    cx: Float,
    cy: Float,
    r: Float,
    phase: Float,
    tint: Color,
) {
    val swing = sin(phase * PI.toFloat() * 2f)
    val topLobe = Offset(cx - r * 0.50f + swing * r * 0.05f, cy - r * 0.52f)
    val sideLobe = Offset(cx - r * 0.62f, cy + r * 0.28f + swing * r * 0.04f)
    drawCircle(color = tint, radius = r * 0.42f, center = topLobe)
    drawCircle(color = tint, radius = r * 0.34f, center = sideLobe)
}

private fun DrawScope.drawBlobBody(
    cx: Float,
    cy: Float,
    r: Float,
    phase: Float,
    tint: Color,
) {
    val path = Path()
    val steps = 84
    for (i in 0..steps) {
        val a = i.toFloat() / steps * PI.toFloat() * 2f
        val wobble = 1f +
            0.052f * sin(3f * a + phase * PI.toFloat() * 2f) +
            0.034f * cos(5f * a - phase * PI.toFloat() * 2f) +
            0.018f * sin(7f * a + phase * PI.toFloat() * 4f)
        val radius = r * 1.04f * wobble
        val x = cx + cos(a) * radius * 1.04f
        val y = cy + sin(a) * radius * 0.94f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = tint)
}

private fun DrawScope.drawEyes(cx: Float, cy: Float, r: Float, blink: Float) {
    val eyeW = r * 0.16f
    val eyeH = r * 0.32f * (1f - blink * 0.88f)
    val gap = r * 0.27f
    val top = cy - r * 0.16f - (r * 0.32f - eyeH) / 2f
    listOf(cx - gap, cx + gap).forEach { x ->
        drawRoundRect(
            color = Color(0xFFFBF7F0),
            topLeft = Offset(x - eyeW / 2f, top),
            size = Size(eyeW, eyeH),
            cornerRadius = CornerRadius(eyeW / 2f, eyeW / 2f),
        )
    }
}
