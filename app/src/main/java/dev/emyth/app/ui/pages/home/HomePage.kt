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
    val screen: Screen,
)

private val chimes = listOf(
    Chime("记忆柜", "MEMORY", R.drawable.home_tag_memory, 34.dp, 62.dp, -6f, 2650, 1.9f, Screen.MemoryBank),
    Chime("烛火账", "LEDGER", R.drawable.home_tag_stats, 58.dp, 58.dp, 3.5f, 3180, 2.4f, Screen.Stats),
    Chime("工坊", "WORKSHOP", R.drawable.home_tag_workspace, 24.dp, 64.dp, -2f, 2400, 1.6f, Screen.Workspaces),
    Chime("机枢", "PACT", R.drawable.home_tag_settings, 68.dp, 58.dp, 5f, 2960, 2.6f, Screen.Setting),
    Chime("伴生", "COMPANION", R.drawable.home_tag_assistant, 42.dp, 60.dp, -4.5f, 2760, 2.1f, Screen.Assistant),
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
    Charm("音乐", R.drawable.home_charm_music, Screen.SettingSystemTools),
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

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // ---- 风铃吊牌 ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.4f)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                chimes.forEachIndexed { index, chime ->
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

            Spacer(modifier = Modifier.weight(1f))

            // ---- 底部矮区 ----
            HomeDialPanel(
                onEnterChat = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    nav.navigate(Screen.Chat(id = UUID.randomUUID().toString()))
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
                        listOf(Color(0xFF171418), Color(0xFF221D21), Color(0xFF0A090B))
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
                modifier = Modifier.fillMaxSize().alpha(0.22f),
            )
            Image(
                painter = painterResource(R.drawable.home_bg_damask),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.10f),
            )
            Image(
                painter = painterResource(R.drawable.home_bg_collage),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = 180f }
                    .alpha(0.30f),
            )
        }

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
            modifier = Modifier.fillMaxSize().alpha(0.30f),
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
            .widthIn(min = 48.dp, max = 72.dp)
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
            .padding(bottom = 10.dp, start = 12.dp, end = 12.dp)
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * 60f
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 金属相框 = 进入对话的主入口
        Box(
            modifier = Modifier
                .width(288.dp)
                .height(213.dp),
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
                modifier = Modifier.fillMaxSize().alpha(0.94f),
            )
            // 框内里衬：让文字压在暗底上，不跟金属反光打架
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 34.dp, vertical = 30.dp)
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.home_bow),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.width(46.dp).alpha(0.9f),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "推门入梦",
                        color = Silver,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 4.sp,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "进入对话",
                        color = SilverDim.copy(alpha = 0.8f),
                        fontSize = 8.sp,
                        letterSpacing = 2.sp,
                    )
                }
            }
        }

        // 框柱下方挂的小挂坠，往上咬住相框底边，制造层级
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-6).dp)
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
