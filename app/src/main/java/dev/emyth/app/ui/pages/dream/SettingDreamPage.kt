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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.R
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.dream.DreamScheduler
import dev.emyth.app.data.dream.SleepState
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.rite.GhostKeyContent
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.ui.CardGroup
import dev.emyth.app.ui.pages.chat.AssistantBackground
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import androidx.compose.ui.platform.LocalContext

/**
 * 梦乡的规矩。
 *
 * 这一页只放"节奏"：几点算夜里、等你多久才问自己困不困、几种话能把它叫醒。
 * 排版沿用设置页的石板行，页顶押一条蕾丝，别让整页像后台表单。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingDreamPage() {
    val settingsStore: SettingsStore = koinInject()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
    val dream = settings.dreamSetting

    fun apply(transform: (dev.emyth.app.data.dream.DreamSetting) -> dev.emyth.app.data.dream.DreamSetting) {
        scope.launch {
            settingsStore.update { it.copy(dreamSetting = transform(it.dreamSetting)) }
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
                            text = "梦乡 · 规矩",
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 2.5.sp,
                            fontSize = 14.sp,
                        )
                    },
                    navigationIcon = { BackButton() },
                    colors = CustomColors.topBarColors,
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Color.Black.copy(alpha = 0.30f)),
                contentPadding = PaddingValues(bottom = 40.dp),
            ) {
                item {
                    // 页顶一条蕾丝，横着压住，当成这一页的"眉"
                    Box(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                        Image(
                            painter = painterResource(R.drawable.rite_lace_band),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .alpha(0.20f),
                        )
                        Text(
                            text = "夜里的事，由它自己决定",
                            color = Rite.SilverDim.copy(alpha = 0.55f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            letterSpacing = 3.sp,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 22.dp, bottom = 6.dp),
                        )
                    }
                }

                item {
                    CardGroup(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        item(
                            headlineContent = { Text("开启梦乡") },
                            supportingContent = { Text("到点它会问自己困不困；睡着后不回复、攒着话，半小时后开始做梦") },
                            trailingContent = {
                                Switch(
                                    checked = dream.enabled,
                                    onCheckedChange = { on ->
                                        apply { it.copy(enabled = on) }
                                        scope.launch {
                                            if (on) {
                                                DreamScheduler.scheduleSleepCheck(context, dream.sleepHour, dream.sleepMinute)
                                            } else {
                                                settingsStore.update {
                                                    it.copy(sleepState = SleepState())
                                                }
                                                DreamScheduler.cancel(context, 1001)
                                                DreamScheduler.cancel(context, 1002)
                                            }
                                        }
                                    },
                                    colors = RiteCtl.switch(),
                                )
                            }
                        )
                    }
                }

                item { SectionLabel("入梦") }

                item {
                    CardGroup(modifier = Modifier.padding(horizontal = 16.dp)) {
                        item(
                            headlineContent = { Text("入睡时间") },
                            supportingContent = { Text("过了这个点，且你 30 分钟没说话，它才来问自己") },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Stepper(
                                        text = String.format("%02d", dream.sleepHour),
                                        onMinus = { apply { it.copy(sleepHour = (it.sleepHour - 1 + 24) % 24) } },
                                        onPlus = { apply { it.copy(sleepHour = (it.sleepHour + 1) % 24) } },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = ":",
                                        color = Rite.SilverDim.copy(alpha = 0.55f),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 12.sp,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Stepper(
                                        text = String.format("%02d", dream.sleepMinute),
                                        onMinus = { apply { it.copy(sleepMinute = (it.sleepMinute - 5 + 60) % 60) } },
                                        onPlus = { apply { it.copy(sleepMinute = (it.sleepMinute + 5) % 60) } },
                                    )
                                }
                            }
                        )
                        item(
                            headlineContent = { Text("安静等待") },
                            supportingContent = { Text("${dream.idleMinutes} 分钟没你的动静才开口问自己") },
                            trailingContent = {
                                Stepper(
                                    text = "${dream.idleMinutes} 分",
                                    onMinus = { apply { it.copy(idleMinutes = (it.idleMinutes - 5).coerceAtLeast(5)) } },
                                    onPlus = { apply { it.copy(idleMinutes = (it.idleMinutes + 5).coerceAtMost(180)) } },
                                )
                            }
                        )
                        item(
                            headlineContent = { Text("被吵醒的概率") },
                            supportingContent = { Text("普通一句话把它弄醒的机会；紧急词不看这个") },
                            trailingContent = {
                                Stepper(
                                    text = "${dream.wakeProbability}%",
                                    onMinus = { apply { it.copy(wakeProbability = (it.wakeProbability - 5).coerceAtLeast(0)) } },
                                    onPlus = { apply { it.copy(wakeProbability = (it.wakeProbability + 5).coerceAtMost(100)) } },
                                )
                            }
                        )
                    }
                }

                item {
                    CardGroup(modifier = Modifier.padding(horizontal = 16.dp)) {
                        item(
                            headlineContent = { Text("梦痕喂给心潮") },
                            supportingContent = { Text("醒来的那一缕按情绪上报 /v1/drive-memory：噩梦记怕，梦里有它就记想念") },
                            trailingContent = {
                                Switch(
                                    checked = dream.feedXinchao,
                                    onCheckedChange = { on -> apply { it.copy(feedXinchao = on) } },
                                    colors = RiteCtl.switch(),
                                )
                            }
                        )
                    }
                }

                item { SectionLabel("例外") }

                item {
                    CardGroup(modifier = Modifier.padding(horizontal = 16.dp)) {
                        item(
                            headlineContent = { Text("紧急关键词") },
                            supportingContent = { Text("命中任何一个一定把它叫醒。用中文逗号或换行分开") },
                        )
                        item(
                            headlineContent = {
                                OutlinedTextField(
                                    value = dream.emergencyKeywords.joinToString("，"),
                                    onValueChange = { raw ->
                                        apply {
                                            it.copy(
                                                emergencyKeywords = raw
                                                    .split("，", ",", "\n", " ")
                                                    .map { it.trim() }
                                                    .filter { it.isNotEmpty() }
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = RiteCtl.outlined(),
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 12.sp,
                                    ),
                                    minLines = 2,
                                    maxLines = 4,
                                )
                            }
                        )
                    }
                }

                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                    ) {
                        Text(
                            text = "梦的做法：把最近十几条记忆和三篇日记拆碎，按睡眠时长决定长短；" +
                                "醒来只留下二十字以内的一缕梦痕。噩梦会把它惊醒，那一夜不再做梦。",
                            color = Rite.SilverDim.copy(alpha = 0.45f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.5.sp,
                            lineHeight = 17.sp,
                            letterSpacing = 0.8.sp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GhostKeyContent(onClick = {
                                scope.launch {
                                    settingsStore.update {
                                        it.copy(sleepState = SleepState(asleep = false, pendingMessages = emptyList()))
                                    }
                                    DreamScheduler.cancel(context, 1001)
                                    DreamScheduler.cancel(context, 1002)
                                }
                            }) { Text("现在把它叫醒", fontFamily = FontFamily.Serif, fontSize = 10.sp, letterSpacing = 1.4.sp) }
                        }
                    }
                }
            }
        }
    }
}

/** 设置页的小节标题：极小的字 + 字距，跟在石板之间当气口。 */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Rite.SilverDim.copy(alpha = 0.62f),
        fontFamily = FontFamily.Serif,
        fontSize = 9.sp,
        letterSpacing = 3.sp,
        modifier = Modifier.padding(start = 22.dp, top = 14.dp, bottom = 4.dp),
    )
}

/** 加减数值的小件：一根银线键，中间是数。 */
@Composable
private fun Stepper(text: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        GhostKey(text = "－", onClick = onMinus, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp))
        Text(
            text = text,
            color = Rite.Silver.copy(alpha = 0.92f),
            fontFamily = FontFamily.Serif,
            fontSize = 12.sp,
            letterSpacing = 1.sp,
        )
        GhostKey(text = "＋", onClick = onPlus, contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp))
    }
}
