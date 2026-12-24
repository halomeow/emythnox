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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalSettings
import dev.emyth.app.data.repository.ConversationRepository
import org.koin.compose.koinInject
import coil3.compose.AsyncImage
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.unit.TextUnit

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

private val Silver = Color(0xFFF5F1E8)
private val SilverDim = Color(0xFFB8B2A6)
private val SilverLine = Color(0xFFD8C8A0)
private val Champagne = Color(0xFFD8B56A)
private val PaleGold = Color(0xFFF3D99A)
private val DeepGold = Color(0xFF6E5324)
private val Ink = Color(0xFF07090D)

/** 无自定义壁纸时的冷调纯底 */
private val HomeBase = Color(0xFF0B0F14)

/** 英文花体：主入口与手账盖印共用 */
private val ScriptFont = FontFamily(Font(R.font.great_vibes))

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
    Chime("记忆柜", "MEMORY", R.drawable.home_tag_memory, 22.dp, 62.dp, -7f, 2650, 1.9f, 1.02f, 0.dp, Screen.MemoryBank),
    Chime("烛火账", "LEDGER", R.drawable.home_tag_stats, 82.dp, 56.dp, 4f, 3180, 2.4f, 0.84f, 6.dp, Screen.Stats),
    Chime("工坊", "WORKSHOP", R.drawable.home_tag_workspace, 10.dp, 72.dp, -2.5f, 2400, 1.6f, 1.18f, (-4).dp, Screen.Workspaces),
    Chime("机枢", "PACT", R.drawable.home_tag_settings, 96.dp, 54.dp, 6f, 2960, 2.6f, 0.78f, 8.dp, Screen.Setting),
    Chime("伴生", "COMPANION", R.drawable.home_tag_assistant, 50.dp, 58.dp, -4.5f, 2760, 2.1f, 1.00f, (-3).dp, Screen.Assistant),
)

/** 底部挂坠：收藏 / 玩具箱 / 音乐 / 咒文 */
private data class Charm(
    val label: String,
    val drawable: Int,
    val screen: Screen,
)

private val charms = listOf(
    Charm("收藏", R.drawable.home_charm_favorite, Screen.Favorite()),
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
    val conversationRepository: ConversationRepository = koinInject()
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
        HomeGround(settings)
        val hasWallpaper = !settings.getCurrentAssistant().background.isNullOrBlank()
        ManorDreamLayer(
            assistant = settings.getCurrentAssistant(),
            sceneAlpha = if (hasWallpaper) 0.62f else 1f,
        )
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
                    // 回到上一次对话；没有历史对话才新开一个。
                    // 用 clearAndNavigate 的等价语义会清掉首页；这里保持首页压栈底，
                    // 从对话返回才能回到风铃，而不是把页面弹空。
                    scope.launch {
                        val assistant = settings.getCurrentAssistant()
                        val lastId = runCatching {
                            conversationRepository.getRecentConversations(assistant.id, 1)
                                .firstOrNull()?.id?.toString()
                        }.getOrNull()
                        nav.navigate(
                            Screen.Chat(id = lastId ?: UUID.randomUUID().toString()),
                            builder = { popUpTo(Screen.Home) },
                        )
                    }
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
    val assistant = settings.getCurrentAssistant()
    val wallpaper = assistant.background
    val wallpaperAlpha = assistant.backgroundOpacity.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize().background(HomeBase)) {
        if (!wallpaper.isNullOrBlank()) {
            // 用户设了自定义壁纸。压暗交给下面那层统一的暗角去做——
            // 这里再叠一层，壁纸就要被吃掉两次，看起来比聊天页暗一大截。
            AsyncImage(
                model = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(wallpaperAlpha),
            )
        } else {
            // 没有壁纸：黑钻底 + 极淡的香槟金光
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF07090D),
                                Color(0xFF0E151A),
                                Color(0xFF08090C),
                            )
                        )
                    )
            )
            // 极淡的石纹，只当作纸的颗粒感
            Image(
                painter = painterResource(R.drawable.home_bg_stone),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.05f),
            )
            // 香槟金微光：从右上角斜下来的一层，极暗
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                DeepGold.copy(alpha = 0.30f),
                                Color(0xFF17181B).copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f),
                            radius = 1400f,
                        )
                    )
            )
        }

        // 上下压暗，中间留出呼吸区。
        // 有壁纸时压得更轻：壁纸是用户自己挑的，不该只剩一个剪影；
        // 没有壁纸时这里压的是渐变底，可以放心加深。
        val hasWallpaper = !wallpaper.isNullOrBlank()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = if (hasWallpaper) 0.34f else 0.58f),
                        0.40f to Color.Black.copy(alpha = 0.02f),
                        0.78f to Color.Black.copy(alpha = if (hasWallpaper) 0.14f else 0.28f),
                        1f to Color.Black.copy(alpha = if (hasWallpaper) 0.44f else 0.74f),
                    )
                )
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

        // 暖光：两团极暗的香槟金雾，只在暗底上留一点起伏
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DeepGold.copy(alpha = 0.20f),
                        Color(0xFF1E2024).copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.54f),
                    radius = size.height * 0.26f,
                ),
                radius = size.height * 0.26f,
                center = Offset(size.width * 0.22f, size.height * 0.54f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Champagne.copy(alpha = 0.10f),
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

        // 手账盖印：花体英文，两张不同笔迹斜贴着，慢慢浮起再沉下
        ScriptStamp(
            drawable = R.drawable.home_script_family,
            alpha = 0.30f,
            width = 128.dp,
            tilt = -5f,
            modifier = Modifier.offset(x = w * 0.045f, y = h * 0.482f),
            delayMs = 900,
            bobDp = 3.dp,
            period = 7200,
        )
        ScriptStamp(
            drawable = R.drawable.home_script_moments,
            alpha = 0.24f,
            width = 108.dp,
            tilt = 3.5f,
            modifier = Modifier.offset(x = w * 0.615f, y = h * 0.716f),
            delayMs = 1250,
            bobDp = -3.dp,
            period = 8400,
        )

        // 心潮：半开的叶簇，点一下进去看它此刻的天气
        XinchaoLeaf(
            x = w * 0.785f,
            y = h * 0.585f,
        )
    }
}

/**
 * 主页上的心潮入口。
 *
 * 复用那片叶子素材，只提亮一点点、加一枚细字，不做出按钮的样子：
 * 它和周围的纸屑是同一层东西，只是这一片可以点。
 */
@Composable
private fun XinchaoLeaf(x: Dp, y: Dp) {
    val nav = LocalNavController.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "xinchao-leaf-press",
    )

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(880)
        shown = true
    }
    val reveal by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "xinchao-leaf-reveal",
    )

    val drift = rememberInfiniteTransition(label = "xinchao-leaf-drift")
    val bob by drift.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "xinchao-leaf-bob",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset(x = x, y = y + 4.dp * bob)
            .graphicsLayer {
                alpha = reveal * 0.92f
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                nav.navigate(Screen.Xinchao)
            },
    ) {
        Image(
            painter = painterResource(R.drawable.home_deco_leaf),
            contentDescription = "心潮",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(50.dp)
                .graphicsLayer { rotationZ = -22f },
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "心潮",
            color = Silver.copy(alpha = 0.86f),
            fontSize = 9.sp,
            fontFamily = FontFamily.Serif,
            letterSpacing = 2.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** 一张花体盖印贴纸：淡入 + 极慢起伏 */
@Composable
private fun ScriptStamp(
    drawable: Int,
    alpha: Float,
    width: Dp,
    tilt: Float,
    modifier: Modifier = Modifier,
    delayMs: Long = 0L,
    bobDp: Dp = 3.dp,
    period: Int = 7600,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        shown = true
    }
    val reveal by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(1100, easing = FastOutSlowInEasing),
        label = "stamp-reveal-$drawable",
    )
    val drift = rememberInfiniteTransition(label = "stamp-drift-$drawable")
    val bob by drift.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(period, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "stamp-bob-$drawable",
    )
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .width(width)
            .graphicsLayer {
                this.alpha = alpha * reveal
                rotationZ = tilt
                translationY = bobDp.toPx() * bob + (1f - reveal) * -14f
            },
    )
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
    val pressGlow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(180),
        label = "chime-press-glow-$index",
    )
    val glow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200 + index * 280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chime-glow-$index",
    )
    val glint by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600 + index * 430, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "chime-glint-$index",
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

        Box(
            modifier = Modifier
                .width(chime.width + 28.dp)
                .height(104.dp),
            contentAlignment = Alignment.Center,
        ) {
            val auraAlpha = 0.08f + glow * 0.07f + pressGlow * 0.20f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                PaleGold.copy(alpha = auraAlpha),
                                Champagne.copy(alpha = auraAlpha * 0.35f),
                                Color.Transparent,
                            )
                        ),
                        RoundedCornerShape(50),
                    )
                    .border(
                        1.dp,
                        Champagne.copy(alpha = 0.10f + glow * 0.08f + pressGlow * 0.22f),
                        RoundedCornerShape(50),
                    ),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sparkAlpha = sin(glint * 6.2831855f).coerceAtLeast(0f)
                val sparkX = size.width * (0.18f + glint * 0.64f)
                val sparkY = size.height * (0.24f + sin(glint * 6.2831855f * 2f) * 0.08f)
                val ray = (4.5f + sparkAlpha * 3.5f).dp.toPx()
                drawCircle(
                    PaleGold.copy(alpha = sparkAlpha * 0.16f),
                    radius = ray * 2.4f,
                    center = Offset(sparkX, sparkY),
                )
                drawLine(
                    PaleGold.copy(alpha = sparkAlpha * 0.86f),
                    Offset(sparkX - ray, sparkY),
                    Offset(sparkX + ray, sparkY),
                    strokeWidth = 0.8.dp.toPx(),
                )
                drawLine(
                    PaleGold.copy(alpha = sparkAlpha * 0.86f),
                    Offset(sparkX, sparkY - ray),
                    Offset(sparkX, sparkY + ray),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            Image(
                painter = painterResource(chime.drawable),
                contentDescription = chime.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(chime.width)
                    .heightIn(max = 96.dp)
                    .graphicsLayer { rotationZ = chime.tilt },
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(7.dp)
                .background(Champagne.copy(alpha = 0.72f)),
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .graphicsLayer { rotationZ = 45f }
                .background(PaleGold.copy(alpha = 0.88f))
                .border(1.dp, DeepGold, RoundedCornerShape(1.dp)),
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = chime.label,
            color = Silver,
            fontSize = 12.sp,
            fontFamily = FontFamily.Serif,
            letterSpacing = 2.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        Text(
            text = chime.caption,
            color = SilverDim.copy(alpha = 0.72f),
            fontSize = 7.2.sp,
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
                    Champagne.copy(alpha = 0.26f),
                    PaleGold.copy(alpha = 0.92f),
                    SilverLine.copy(alpha = 0.48f),
                )
            ),
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
        )
        // 三颗珍珠，越往下越暗，制造纵深
        repeat(3) { i ->
            val t = (i + 1) / 4f
            drawCircle(
                color = PaleGold.copy(alpha = 0.90f - i * 0.18f),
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
                .width(336.dp)
                .height(190.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                DeepGold.copy(alpha = 0.24f),
                                Champagne.copy(alpha = 0.06f),
                                Color.Transparent,
                            )
                        )
                    ),
            )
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
                modifier = Modifier
                    .width(300.dp)
                    .height(164.dp)
                    .alpha(0.92f),
            )
            Image(
                painter = painterResource(R.drawable.rite_sparkles_silver),
                contentDescription = null,
                colorFilter = ColorFilter.tint(PaleGold),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-2).dp)
                    .width(82.dp)
                    .alpha(0.34f),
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
                    .clip(RoundedCornerShape(1.dp))
                    .border(1.dp, Champagne.copy(alpha = 0.46f), RoundedCornerShape(1.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF141B20).copy(alpha = 0.90f),
                                Color(0xFF070A0D).copy(alpha = 0.96f),
                            )
                        )
                    )
                    .clickable(interactionSource = interaction, indication = null, onClick = onEnterChat)
                    .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
                contentAlignment = Alignment.Center,
            ) {
                // 两行居中：英文花体主句 + 一行小字副题
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Enter the Dream",
                        color = PaleGold,
                        fontSize = 30.sp,
                        fontFamily = ScriptFont,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(1.dp)
                                .background(SilverLine.copy(alpha = 0.45f))
                    )
                        Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "进入对话",
                            color = SilverDim.copy(alpha = 0.9f),
                            fontSize = 9.sp,
                            letterSpacing = 3.sp,
                            maxLines = 1,
                    )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(1.dp)
                                .background(SilverLine.copy(alpha = 0.45f))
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
