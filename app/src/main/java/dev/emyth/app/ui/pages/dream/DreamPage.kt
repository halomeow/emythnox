/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.dream

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.dream.Dream
import dev.emyth.app.data.dream.DreamDriveBridge
import dev.emyth.app.data.dream.DreamEngine
import dev.emyth.app.data.dream.DreamLogStore
import dev.emyth.app.data.dream.DreamScheduler
import dev.emyth.app.data.dream.SleepState
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.rite.Colophon
import dev.emyth.app.ui.components.rite.GhostKeyContent
import dev.emyth.app.ui.components.rite.SolidKey
import dev.emyth.app.ui.components.rite.clickableNoRipple
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.pages.chat.AssistantBackground
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.data.xinchao.XinchaoClient
import dev.emyth.app.ui.theme.Rite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val ScriptFont = FontFamily(Font(R.font.great_vibes))
private val DREAM_TIME_FMT = DateTimeFormatter.ofPattern("MM.dd HH:mm")

/**
 * 梦乡。
 *
 * 这一页不是"设置页的延伸"，而是一间屋子：上面是一块拼贴的门楣（蕾丝、月亮、散落的花瓣），
 * 中间是它此刻睡没睡、睡了多久，底下是它做过的梦——每个梦只留得住一缕。
 *
 * 底部两个动作：让它去睡 / 把它叫起来；再往下是"梦一场"，不睡觉也能让它当场做一个给人看。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DreamPage() {
    val navController = LocalNavController.current
    val settingsStore: SettingsStore = koinInject()
    val xinchaoClient: XinchaoClient = koinInject()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val dreamSetting = settings.dreamSetting
    val sleepState = settings.sleepState

    var dreams by remember { mutableStateOf<List<Dream>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { dreams = DreamLogStore.getDreams(context) }

    // 睡着时让它自己数：每分钟醒一次，把"已睡 x 时 y 分"往前挪
    val nowMs by produceState(System.currentTimeMillis(), sleepState.asleep) {
        while (sleepState.asleep) {
            value = System.currentTimeMillis()
            delay(60_000L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AssistantBackground(setting = settings)

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "梦乡",
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 4.sp,
                            fontSize = 16.sp,
                        )
                    },
                    navigationIcon = { BackButton() },
                    actions = {
                        Text(
                            text = "规矩",
                            color = Rite.SilverDim,
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            modifier = Modifier
                                .padding(end = 18.dp)
                                .clickableNoRipple { navController.navigate(Screen.SettingDream) },
                        )
                    },
                    colors = CustomColors.topBarColors,
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .background(Color.Black.copy(alpha = 0.32f)),
            ) {
                DreamFrieze(asleep = sleepState.asleep)

                Column(modifier = Modifier.padding(horizontal = 22.dp)) {
                    Spacer(Modifier.height(18.dp))
                    Hairline()

                    // 状态：一行字，摆清楚"睡没睡、睡了多久"
                    Spacer(Modifier.height(16.dp))
                    SleepLine(dreamSetting = dreamSetting, sleepState = sleepState, nowMs = nowMs)

                    // 睡着时攒下的话
                    if (sleepState.asleep && sleepState.pendingMessages.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "手边攒着 ${sleepState.pendingMessages.size} 句话，等它醒",
                            color = Rite.SilverDim.copy(alpha = 0.75f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!sleepState.asleep) {
                            SolidKey(
                                text = "让它去睡",
                                enabled = !busy,
                                onClick = {
                                    scope.launch {
                                        settingsStore.update {
                                            it.copy(sleepState = SleepState(asleep = true, sleptAt = System.currentTimeMillis()))
                                        }
                                        DreamScheduler.cancel(context, 1001)
                                        DreamScheduler.scheduleDream(context, 30 * 60_000L)
                                        notice = "它睡了。半小时后开始做梦。"
                                    }
                                },
                            )
                        } else {
                            SolidKey(
                                text = "把它叫起来",
                                enabled = !busy,
                                onClick = {
                                    scope.launch {
                                        settingsStore.update {
                                            it.copy(sleepState = SleepState(asleep = false, pendingMessages = emptyList()))
                                        }
                                        DreamScheduler.cancel(context, 1001)
                                        DreamScheduler.cancel(context, 1002)
                                        notice = "已叫醒。攒着的话清掉了。"
                                    }
                                },
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        GhostKeyContent(
                            onClick = {
                                if (busy) return@GhostKeyContent
                                busy = true
                                scope.launch {
                                    val minutes = if (sleepState.asleep) {
                                        ((System.currentTimeMillis() - sleepState.sleptAt) / 60_000L).toInt().coerceAtLeast(30)
                                    } else 60
                                    val dream = DreamEngine(context).generateDream(minutes)
                                    if (dream != null) {
                                        DreamLogStore.addDream(context, dream)
                                        dreams = DreamLogStore.getDreams(context)
                                        if (dreamSetting.feedXinchao) {
                                            DreamDriveBridge.submit(dream, xinchaoClient)
                                        }
                                        notice = "它做了一个梦。"
                                    } else {
                                        notice = "没有做成——模型没应答。"
                                    }
                                    busy = false
                                }
                            },
                        ) { Text("当场梦一场", fontFamily = FontFamily.Serif, fontSize = 11.sp, letterSpacing = 1.6.sp) }
                    }

                    notice?.let { line ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = line,
                            color = Rite.SilverDim.copy(alpha = 0.62f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                        )
                    }

                    Spacer(Modifier.height(26.dp))
                    Hairline()
                    Spacer(Modifier.height(18.dp))

                    // 梦的清单
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "梦",
                            color = Rite.SilverDim,
                            fontSize = 9.sp,
                            letterSpacing = 3.sp,
                            fontFamily = FontFamily.Serif,
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier
                                .height(1.dp)
                                .weight(1f)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Rite.SilverLine.copy(alpha = 0.16f), Color.Transparent)
                                    )
                                )
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = String.format("%02d", dreams.size),
                            color = Rite.SilverDim.copy(alpha = 0.45f),
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                            fontFamily = FontFamily.Serif,
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    if (dreams.isEmpty()) {
                        EmptyDream()
                    } else {
                        dreams.forEachIndexed { index, dream ->
                            DreamEntry(dream = dream, index = index)
                        }
                        Spacer(Modifier.height(8.dp))
                        GhostKeyContent(onClick = {
                            if (confirmClear) {
                                DreamLogStore.clear(context)
                                dreams = emptyList()
                                confirmClear = false
                                notice = "梦都散了。"
                            } else {
                                confirmClear = true
                            }
                        }) {
                            Text(
                                text = if (confirmClear) "再点一次，全清" else "清空这些梦",
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                            )
                        }
                    }

                    Colophon(latin = "Emyth · 梦乡")
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/** 门楣：一块拼贴的静物。蕾丝、月亮、花瓣、星子各就各位，谁也不压谁的正中心。 */
@Composable
private fun DreamFrieze(asleep: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp),
    ) {
        // 纸蕾丝：整块斜切，压在右侧，露半边
        Image(
            painter = painterResource(R.drawable.rite_paper_lace),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(180.dp)
                .offset(x = 92.dp, y = (-18).dp)
                .rotate(7f)
                .alpha(0.20f),
        )
        // 撕裂的蕾丝边：横在底部，当"床头"的一条横线
        Image(
            painter = painterResource(R.drawable.rite_lace_torn),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 10.dp)
                .rotate(-2f)
                .alpha(0.34f),
        )
        // 银月：整块的焦点，偏左，靠上
        Image(
            painter = painterResource(R.drawable.rite_disc_moon_silver),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(if (asleep) 96.dp else 72.dp)
                .offset(x = 26.dp, y = 34.dp)
                .alpha(if (asleep) 0.92f else 0.55f)
                .clip(CircleShape),
        )
        // 星子：右上散开
        Image(
            painter = painterResource(R.drawable.rite_stars),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(84.dp)
                .align(Alignment.TopEnd)
                .offset(x = (-26).dp, y = 26.dp)
                .alpha(0.30f),
        )
        // 花瓣：左下角几片，像从梦里掉出来的
        Image(
            painter = painterResource(R.drawable.rite_petals),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(72.dp)
                .align(Alignment.BottomStart)
                .offset(x = 6.dp, y = (-26).dp)
                .rotate(-14f)
                .alpha(0.34f),
        )
        // 吊坠环：右中一枚小件，做重量
        Image(
            painter = painterResource(R.drawable.rite_jewels_loop),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(46.dp)
                .align(Alignment.CenterEnd)
                .offset(x = (-40).dp, y = 26.dp)
                .alpha(0.22f),
        )

        // 花体英文：压在月亮下方，只写一行
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 26.dp),
        ) {
            Text(
                text = if (asleep) "asleep, and dreaming" else "the room where it sleeps",
                color = Rite.Silver.copy(alpha = 0.42f),
                fontFamily = ScriptFont,
                fontSize = 21.sp,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (asleep) "睡着 · 梦正在长" else "醒着 · 梦还没开始",
                color = Rite.SilverDim.copy(alpha = 0.70f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
            )
        }
    }
}

/** 睡没睡、睡了多久、几点入梦、被吵醒的概率 */
@Composable
private fun SleepLine(
    dreamSetting: dev.emyth.app.data.dream.DreamSetting,
    sleepState: SleepState,
    nowMs: Long,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (sleepState.asleep) "睡着" else "醒着",
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            letterSpacing = 3.sp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = buildString {
                if (sleepState.asleep) {
                    val minutes = ((nowMs - sleepState.sleptAt) / 60_000L).toInt()
                    append("已睡 ")
                    append(formatSpan(minutes))
                } else {
                    append("入梦 ")
                    append(String.format("%02d:%02d", dreamSetting.sleepHour, dreamSetting.sleepMinute))
                    append("　·　醒的概率 ")
                    append(dreamSetting.wakeProbability)
                    append("%")
                }
            },
            color = Rite.SilverDim.copy(alpha = 0.72f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
    }
}

private fun formatSpan(minutes: Int): String {
    val m = abs(minutes)
    return if (m < 60) "$m 分" else "${m / 60} 时 ${m % 60} 分"
}

/** 一条梦：日期与时长打头，正文折起，梦痕单列一行斜体。 */
@Composable
private fun DreamEntry(dream: Dream, index: Int) {
    var expanded by remember(dream.id) { mutableStateOf(false) }
    val time = remember(dream.createdAt) {
        Instant.ofEpochMilli(dream.createdAt).atZone(ZoneId.systemDefault()).format(DREAM_TIME_FMT)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoRipple { expanded = !expanded }
            .padding(vertical = 15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = String.format("%02d", index + 1),
                color = Rite.SilverDim.copy(alpha = 0.34f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = time,
                color = Rite.SilverDim.copy(alpha = 0.72f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .height(1.dp)
                    .width(18.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.18f))
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "睡了 ${formatSpan(dream.sleepMinutes)}",
                color = Rite.SilverDim.copy(alpha = 0.50f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
            )
            if (dream.nightmare) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "惊醒",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .background(Rite.Silver.copy(alpha = 0.10f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = if (expanded) "收" else "展",
                color = Rite.SilverDim.copy(alpha = 0.42f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 1.6.sp,
            )
        }

        Spacer(Modifier.height(9.dp))
        Text(
            text = dream.content,
            color = Rite.Silver.copy(alpha = 0.90f),
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            lineHeight = 23.sp,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        if (dream.trail.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "梦痕",
                    color = Rite.SilverDim.copy(alpha = 0.46f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.5.sp,
                    letterSpacing = 2.4.sp,
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .height(1.dp)
                        .width(14.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.14f))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = dream.trail,
                    color = Rite.SilverDim.copy(alpha = 0.86f),
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    maxLines = if (expanded) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    HairlineAlpha()
}

/** 一条几乎看不见的银线，用来分梦。 */
@Composable
private fun HairlineAlpha() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.10f),
                        Rite.SilverLine.copy(alpha = 0.10f),
                        Color.Transparent,
                    )
                )
            )
    )
}

@Composable
private fun Hairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.40f),
                        Rite.SilverLine.copy(alpha = 0.40f),
                        Color.Transparent,
                    )
                )
            )
    )
}

/** 没有梦的时候：一枚小蕾丝垫在水下，一行字。 */
@Composable
private fun EmptyDream() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.rite_doily_small),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(78.dp)
                .alpha(0.16f),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "还没有梦",
            color = Rite.SilverDim.copy(alpha = 0.50f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.sp,
            letterSpacing = 2.6.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "它睡着半小时之后，才会开始做梦",
            color = Rite.SilverDim.copy(alpha = 0.34f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
    }
}

