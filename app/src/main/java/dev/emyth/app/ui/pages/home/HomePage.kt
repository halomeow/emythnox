/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalSettings
import coil3.compose.AsyncImage
import java.util.UUID
import kotlinx.coroutines.delay

/**
 * 首页「命运风铃」。
 *
 * 三层：
 *  1. 哥特底图（石纹 / 锦缎 / 拼贴 / 暗角），助手设了自定义壁纸时整层换成壁纸 + 压暗；
 *  2. 从顶部垂下的吊牌菜单，最长不超过屏幕 2/5；
 *  3. 底部矮区：金属相框（点它进对话），框柱下方挂四枚小挂坠。
 *
 * 视觉取自 user 素材库（app/src/main/res/drawable-nodpi/home_*.webp）。
 */

private val Silver = Color(0xFFEDE7F0)
private val SilverDim = Color(0xFFA69EAC)
private val SilverLine = Color(0xFFD8D0DE)
private val Ink = Color(0xFF100E11)

/** 吊牌菜单项：五个功能自己起的名字 + 说明用的小字 */
private data class Chime(
    val label: String,
    val caption: String,
    val drawable: Int,
    val threadLength: Dp,
    val width: Dp,
    val tilt: Float,
    val swayMs: Int,
    val swayAmp: Float,
    /** 横向权重，故意不等，破坏均分 */
    val weight: Float,
    /** 额外横向偏移，制造错落 */
    val xOffset: Dp,
    val screen: Screen,
)

private val chimes = listOf(
    Chime("记忆柜", "MEMORY", R.drawable.home_tag_memory, 28.dp, 62.dp, -7f, 2650, 1.9f, 1.02f, 0.dp, Screen.MemoryBank),
    Chime("烛火账", "LEDGER", R.drawable.home_tag_stats, 108.dp, 56.dp, 4f, 3180, 2.4f, 0.84f, 6.dp, Screen.Stats),
    Chime("工坊", "WORKSHOP", R.drawable.home_tag_workspace, 14.dp, 72.dp, -2.5f, 2400, 1.6f, 1.18f, (-4).dp, Screen.Workspaces),
    Chime("机枢", "PACT", R.drawable.home_tag_settings, 126.dp, 54.dp, 6f, 2960, 2.6f, 0.78f, 8.dp, Screen.Setting),
    Chime("伴生", "COMPANION", R.drawable.home_tag_assistant, 62.dp, 58.dp, -4.5f, 2760, 2.1f, 1.00f, (-3).dp, Screen.Assistant),
)

/** 底部挂坠：收藏 / 玩具箱 / 音乐 / 咒文 */
private data class Charm(
    val label: String,
    val drawable: Int,
    val screen: Screen,
)

private val charms = listOf(
    Charm("收藏", R.drawable.home_charm_favorite, Screen.Favorite),
    Charm("玩具", R.drawable.home_charm_plugins, Screen.Toybox),
    Charm("音乐", R.drawable.home_charm_music, Screen.Music),
    Charm("咒文", R.drawable.home_charm_lore, Screen.Prompts),
)

@Composable
fun HomePage() {
    val settings = LocalSettings.current
    val nav = LocalNavController.current
    val haptic = LocalHapticFeedback.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
        HomeGround(settings)
        MidLayers()
        ScrapLayer()

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // ---- 风铃吊牌 ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.4f)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.Start,
            ) {
                chimes.forEachIndexed { index, chime ->
                    Box(modifier = Modifier.weight(chime.weight), contentAlignment = Alignment.TopCenter) {
                        ChimeTag(
                            chime = chime,
                            index = index,
                            onOpen = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                nav.navigate(chime.screen)
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // ---- 底部矮区 ----
            HomeDialPanel(
                onEnterChat = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    // 用 clearAndNavigate 的等价语义会清掉首页；这里保持首页压栈底，
                    // 从对话返回才能回到风铃，而不是把页面弹空。
                    nav.navigate(
                        Screen.Chat(id = UUID.randomUUID().toString()),
                        builder = { popUpTo(Screen.Home) },
                    )
                },
                onOpenCharm = { charm ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    nav.navigate(charm.screen)
                },
            )
        }
    }
}

/* ---------------------------------------------------------------------------
 * 第一层：哥特底图
 * ------------------------------------------------------------------------- */

/**
 * 底图分五层叠出来：渐变底 → 石纹 → 锦缎 → 拼贴 → 暗角。
 * 助手设了自定义壁纸时，前四层换成那张壁纸，暗角照旧压在最后，
 * 保证壁纸再怎么亮，吊牌上的银字依然读得清。
 */
@Composable
private fun HomeGround(settings: Settings) {
    val wallpaper = settings.getCurrentAssistant().background
    val wallpaperAlpha = settings.getCurrentAssistant().backgroundOpacity.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF15100F), Color(0xFF1F1917), Color(0xFF080709))
                    )
                )
        )

        if (!wallpaper.isNullOrBlank()) {
            AsyncImage(
                model = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(wallpaperAlpha),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.home_bg_stone),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.11f),
            )
            Image(
                painter = painterResource(R.drawable.home_bg_damask),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.15f),
            )
            Image(
                painter = painterResource(R.drawable.home_bg_collage),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = 180f }
                    .alpha(0.05f),
            )
        }

        // 暖色覆盖：压掉纹理里的冷蓝，暗部带一点烛火的棕
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF5A3A22).copy(alpha = 0.12f),
                            Color(0xFF3A2418).copy(alpha = 0.06f),
                            Color(0xFF6B3A1C).copy(alpha = 0.10f),
                        )
                    )
                )
        )

        // 上下压暗，中间留出呼吸区
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.62f),
                        0.42f to Color.Black.copy(alpha = 0.10f),
                        0.75f to Color.Black.copy(alpha = 0.34f),
                        1f to Color.Black.copy(alpha = 0.80f),
                    )
                )
        )
        Image(
            painter = painterResource(R.drawable.home_bg_grunge),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.20f),
        )
    }
}

/* ---------------------------------------------------------------------------
 * 中间层：垂挂长链 + 烛光光晕
 *
 * 上下两块之间的空档不填东西会显得空。这里放两样很淡的东西：
 * 一条从吊牌下缘一直垂到相框上方的银链（纵深上的连接），
 * 以及左下角一团暖光（烛火），让暗底有明暗呼吸。
 * ------------------------------------------------------------------------- */

@Composable
private fun MidLayers() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight

        // 烛光：两团叠起来的径向渐变，暖色极淡
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD9A8).copy(alpha = 0.16f),
                        Color(0xFFE9A46B).copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.20f, size.height * 0.52f),
                    radius = size.height * 0.26f,
                ),
                radius = size.height * 0.26f,
                center = Offset(size.width * 0.20f, size.height * 0.52f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFBBD2E8).copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.86f, size.height * 0.34f),
                    radius = size.height * 0.18f,
                ),
                radius = size.height * 0.18f,
                center = Offset(size.width * 0.86f, size.height * 0.34f),
            )
        }

        // 长链：右侧一根垂到相框上方，左侧一根更短，破坏对称
        BeadedChain(
            modifier = Modifier
                .width(8.dp)
                .height(h * 0.20f)
                .offset(x = w * 0.665f, y = h * 0.335f),
            headAlpha = 0.34f,
            beadCount = 8,
        )
        BeadedChain(
            modifier = Modifier
                .width(8.dp)
                .height(h * 0.075f)
                .offset(x = w * 0.225f, y = h * 0.425f),
            headAlpha = 0.20f,
            beadCount = 3,
        )
    }
}

/** 一串珠子：细线 + 沿线递减的珍珠，末端带坠子 */
@Composable
private fun BeadedChain(
    modifier: Modifier = Modifier,
    headAlpha: Float,
    beadCount: Int,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val bottom = size.height
        // 细银线
        val path = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx + 3.5f, bottom * 0.5f, cx, bottom)
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(
                    SilverLine.copy(alpha = 0f),
                    SilverLine.copy(alpha = headAlpha),
                    SilverLine.copy(alpha = headAlpha * 0.45f),
                )
            ),
            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round),
        )
        // 串珠：越往下越稀、越暗
        val step = bottom / (beadCount + 1).toFloat()
        repeat(beadCount) { i ->
            val y = step * (i + 1)
            val r = if (i % 3 == 0) 2.4f else 1.6f
            drawCircle(
                color = Silver.copy(alpha = (headAlpha * 1.3f - i * 0.035f).coerceIn(0f, 1f)),
                radius = r.dp.toPx(),
                center = Offset(cx + 3.5f * (1f - abs(2f * (y / bottom) - 1f)), y),
            )
        }
        // 尾部坠子
        drawCircle(color = Silver.copy(alpha = headAlpha * 1.9f), radius = 2.8.dp.toPx(), center = Offset(cx, bottom))
        drawCircle(color = Ink.copy(alpha = 0.6f), radius = 1.3.dp.toPx(), center = Offset(cx, bottom))
    }
}

/* ---------------------------------------------------------------------------
 * 中间装饰层（手账拼贴）
 *
 * 全部是不可点击的纯装饰，压在 Column 下面，所以吊牌和主牌的手感一点不受影响。
 * 排布刻意不对称：每张都有独立的角度、偏移和浮动周期，有几张贴到屏幕边缘外，
 * 让中段看起来像被人手一张张粘上去的。
 * ------------------------------------------------------------------------- */

private data class Scrap(
    val drawable: Int,
    /** 横向位置占屏宽比例（0..1，可为负或大于 1，允许出血到屏幕外） */
    val x: Float,
    /** 纵向位置占屏高比例 */
    val y: Float,
    /** 宽度，dp */
    val width: Dp,
    /** 倾斜，度 */
    val tilt: Float,
    /** 基础不透明度 */
    val alpha: Float,
    /** 浮动幅度，dp（正负都行） */
    val floatY: Dp,
    /** 浮动周期毫秒 */
    val period: Int,
    /** 入场延迟毫秒 */
    val delay: Long,
)

private val scraps = listOf(
    // 左侧一簇：玫瑰半出血、月亮贴着边
    Scrap(R.drawable.home_deco_rose, -0.02f, 0.565f, 68.dp, -18f, 0.34f, 5.dp, 5200, 240),
    Scrap(R.drawable.home_deco_moon, 0.10f, 0.635f, 46.dp, 14f, 0.26f, -4.dp, 6400, 460),
    // 右侧：麦穗竖插在长链旁边，叶子从右上角探出
    Scrap(R.drawable.home_deco_wheat, 0.905f, 0.545f, 34.dp, 9f, 0.30f, 6.dp, 5800, 360),
    Scrap(R.drawable.home_deco_leaf, 0.82f, 0.605f, 44.dp, -24f, 0.24f, -5.dp, 7000, 620),
    // 打印字条：斜着压在中段，左右都出血
    Scrap(R.drawable.home_deco_note, 0.055f, 0.735f, 156.dp, -7f, 0.30f, 4.dp, 7600, 520),
    // 灰色「Precious memories」压印，跟字条上下错开重叠
    Scrap(R.drawable.home_deco_precious, 0.365f, 0.676f, 118.dp, 4.5f, 0.17f, -3.dp, 8200, 700),
    // 右上角探出枝桠
    Scrap(R.drawable.home_deco_sprig, 0.94f, 0.455f, 40.dp, 26f, 0.22f, 3.dp, 6600, 800),
    // 蝴蝶压在左下角边缘
    Scrap(R.drawable.home_deco_butterfly, -0.03f, 0.455f, 74.dp, -13f, 0.28f, 5.dp, 6100, 300),
)

@Composable
private fun ScrapLayer() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight

        scraps.forEachIndexed { index, scrap ->
            // 入场：逐张淡入并往下落一点点，像一张张贴上去
            var shown by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(scrap.delay)
                shown = true
            }
            val reveal by animateFloatAsState(
                targetValue = if (shown) 1f else 0f,
                animationSpec = tween(900, easing = FastOutSlowInEasing),
                label = "scrap-reveal-$index",
            )

            // 极慢的上下浮动，周期彼此错开，避免节奏同步
            val drift = rememberInfiniteTransition(label = "scrap-drift-$index")
            val bob by drift.animateFloat(
                initialValue = -1f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(scrap.period, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "scrap-bob-$index",
            )

            Image(
                painter = painterResource(scrap.drawable),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(scrap.width)
                    .offset(x = w * scrap.x, y = h * scrap.y + scrap.floatY * bob)
                    .graphicsLayer {
                        alpha = scrap.alpha * reveal
                        rotationZ = scrap.tilt
                        translationY = (1f - reveal) * -18f
                    },
            )
        }

        // 打字机文本：手账上的盖印，两句，一上一下斜着
        StampText(
            text = "A lifetime of memories",
            fontSize = 13.sp,
            modifier = Modifier
                .offset(x = w * 0.075f, y = h * 0.487f)
                .graphicsLayer { rotationZ = -3.5f },
            delayMs = 900,
        )
        StampText(
            text = "Sanctuary",
            fontSize = 20.sp,
            letterSpacing = 4.sp,
            color = Silver.copy(alpha = 0.5f),
            modifier = Modifier
                .offset(x = w * 0.70f, y = h * 0.712f)
                .graphicsLayer { rotationZ = 2.5f },
            delayMs = 1200,
        )
        StampText(
            text = "— est. 2026 —",
            fontSize = 8.sp,
            letterSpacing = 2.sp,
            color = SilverDim.copy(alpha = 0.55f),
            modifier = Modifier
                .offset(x = w * 0.685f, y = h * 0.757f)
                .graphicsLayer { rotationZ = 2.5f },
            delayMs = 1450,
        )
    }
}

/** 逐字打出来的盖印文字，打完留在原地 */
@Composable
private fun StampText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 12.sp,
    letterSpacing: TextUnit = 1.5.sp,
    color: Color = Silver.copy(alpha = 0.62f),
    delayMs: Long = 0L,
) {
    var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        while (count < text.length) {
            count++
            delay(45)
        }
    }
    Column(horizontalAlignment = Alignment.Start, modifier = modifier) {
        Text(
            text = text.take(count),
            color = color,
            fontSize = fontSize,
            fontFamily = FontFamily.Monospace,
            letterSpacing = letterSpacing,
            maxLines = 1,
        )
        // 光标：打完之前是一条竖线，打完之后收成一条极短的横线
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .width(if (count >= text.length) 14.dp else 1.dp)
                .height(if (count >= text.length) 1.dp else (fontSize.value * 0.9f).dp)
                .background(color.copy(alpha = 0.7f))
        )
    }
}

/* ---------------------------------------------------------------------------
 * 第二层：风铃吊牌
 * ------------------------------------------------------------------------- */

@Composable
private fun ChimeTag(
    chime: Chime,
    index: Int,
    onOpen: () -> Unit,
) {
    // 入场：从上往下掉，逐枚错开
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(90L * index + 60L)
        appeared = true
    }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing),
        label = "chime-enter-$index",
    )

    // 风铃摆动：绕线头旋转
    val transition = rememberInfiniteTransition(label = "chime-sway-$index")
    val sway by transition.animateFloat(
        initialValue = -chime.swayAmp,
        targetValue = chime.swayAmp,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = chime.swayMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chime-angle-$index",
    )

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "chime-press-$index",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 44.dp, max = 72.dp)
            .offset(x = chime.xOffset)
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * -56f
                rotationZ = sway * enter
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onOpen,
            ),
    ) {
        SilverThread(length = chime.threadLength, seed = index)

        Image(
            painter = painterResource(chime.drawable),
            contentDescription = chime.label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(chime.width)
                .heightIn(max = 96.dp)
                .graphicsLayer { rotationZ = chime.tilt },
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = chime.label,
            color = Silver,
            fontSize = 11.sp,
            fontFamily = FontFamily.Serif,
            letterSpacing = 2.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = chime.caption,
            color = SilverDim.copy(alpha = 0.72f),
            fontSize = 6.5.sp,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** 一根细银线：轻微垂坠 + 三颗珍珠，线长可变 */
@Composable
private fun SilverThread(length: Dp, seed: Int) {
    Canvas(modifier = Modifier.width(20.dp).height(length)) {
        val w = size.width
        val h = size.height
        val sag = if (seed % 2 == 0) 2.5f else -2.5f
        val line = Path().apply {
            moveTo(w / 2f, 0f)
            quadraticTo(w / 2f + sag, h * 0.5f, w / 2f, h)
        }
        drawPath(
            path = line,
            brush = Brush.verticalGradient(
                listOf(
                    SilverLine.copy(alpha = 0.30f),
                    SilverLine.copy(alpha = 0.92f),
                    SilverLine.copy(alpha = 0.55f),
                )
            ),
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
        )
        // 三颗珍珠，越往下越暗，制造纵深
        repeat(3) { i ->
            val t = (i + 1) / 4f
            drawCircle(
                color = Silver.copy(alpha = 0.85f - i * 0.18f),
                radius = (1.5f - i * 0.15f).dp.toPx(),
                center = Offset(w / 2f + sag * (1f - abs(2f * t - 1f)), h * t),
            )
        }
    }
}

/* ---------------------------------------------------------------------------
 * 第三层：底部矮区
 * ------------------------------------------------------------------------- */

@Composable
private fun HomeDialPanel(
    onEnterChat: () -> Unit,
    onOpenCharm: (Charm) -> Unit,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(460)
        appeared = true
    }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "dial-enter",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 4.dp, start = 12.dp, end = 12.dp)
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * 60f
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 金属相框 = 进入对话的主入口
        Box(
            modifier = Modifier
                .width(300.dp)
                .height(164.dp),
            contentAlignment = Alignment.Center,
        ) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (pressed) 0.96f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "plate-press",
            )

            Image(
                painter = painterResource(R.drawable.home_plate_chat),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().alpha(0.84f),
            )
            // 蝴蝶结骑在相框上沿，靠金属高光衬出黑色缎面的轮廓
            Image(
                painter = painterResource(R.drawable.home_bow),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-26).dp)
                    .width(84.dp)
                    .graphicsLayer { rotationZ = -1.5f },
            )
            // 框内里衬：让文字压在暗底上，不跟金属反光打架
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 26.dp, vertical = 20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF262127).copy(alpha = 0.86f),
                                Color(0xFF100D12).copy(alpha = 0.94f),
                            )
                        )
                    )
                    .clickable(interactionSource = interaction, indication = null, onClick = onEnterChat)
                    .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
                contentAlignment = Alignment.Center,
            ) {
                // 版画式排布：左窄栏放装饰线，右侧主文案上下错落，不再居中堆叠
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 左栏：竖线 + 小字，做出「门牌」的感觉
                    Column(
                        modifier = Modifier.fillMaxHeight().width(1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .weight(1f)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, SilverLine.copy(alpha = 0.5f), Color.Transparent)
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = "推门入梦",
                            color = Silver,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 6.sp,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(1.dp)
                                    .background(SilverLine.copy(alpha = 0.55f))
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "进入对话",
                                color = SilverDim.copy(alpha = 0.85f),
                                fontSize = 8.5.sp,
                                letterSpacing = 2.4.sp,
                                maxLines = 1,
                            )
                        }
                    }
                    // 右栏：一枚小小的入场指示，靠边站着
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "✦",
                            color = SilverLine.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                        )
                    }
                }
            }
        }

        // 框柱下方挂的小挂坠，往上咬住相框底边，制造层级
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-18).dp)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            charms.forEachIndexed { index, charm ->
                CharmItem(charm = charm, index = index, onClick = { onOpenCharm(charm) })
            }
        }
    }
}

/** 一条两端渐隐的细银线，用来在留白里做节奏 */
@Composable
private fun ThinRule(width: Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        SilverLine.copy(alpha = 0.55f),
                        Color.Transparent,
                    )
                )
            )
    )
}

@Composable
private fun CharmItem(
    charm: Charm,
    index: Int,
    onClick: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "charm-sway-$index")
    val sway by transition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200 + index * 260, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "charm-angle-$index",
    )

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "charm-press-$index",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer {
                rotationZ = sway
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Box(
            modifier = Modifier.size(42.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(charm.drawable),
                contentDescription = charm.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().alpha(0.92f),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = charm.label,
            color = SilverDim,
            fontSize = 9.sp,
            fontFamily = FontFamily.Serif,
            letterSpacing = 1.6.sp,
            maxLines = 1,
        )
    }
}
