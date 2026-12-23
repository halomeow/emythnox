/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE
 */

package dev.emyth.app.ui.pages.xinchao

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.rite.SolidKey
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.Rite
import org.koin.androidx.compose.koinViewModel

/**
 * 心潮。
 *
 * 把它看成一本「心情手账」：左半边是照着驱力写的清单，右半边是它此刻递过来的一句话。
 * 页面本身不算驱力，只负责把心潮给的东西摊开，所以关掉它也不影响 App 其它地方。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XinchaoPage() {
    val vm: XinchaoVM = koinViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val now = state.now

    Scaffold(
        containerColor = Rite.Void,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "心潮",
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = { BackButton() },
                actions = {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 14.dp).size(14.dp),
                            strokeWidth = 1.4.dp,
                            color = Rite.SilverDim,
                        )
                    }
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
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            Hairline()
            Spacer(Modifier.height(18.dp))

            if (!state.setting.enabled) {
                IdleGuide(
                    onEnable = { vm.updateSetting { it.copy(enabled = true) } }
                )
                Spacer(Modifier.height(28.dp))
            }

            // 此刻：一段斜体手写话，像夹在账页里的便签
            Text(
                text = "此刻",
                color = Rite.SilverDim,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = now.text.ifBlank {
                    if (now.available) "（它还没递过来什么）" else "心潮没有应答"
                },
                color = Rite.Silver.copy(alpha = if (now.text.isBlank() && !now.available) 0.35f else 0.88f),
                fontSize = 13.sp,
                lineHeight = 23.sp,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(26.dp))
            Hairline()
            Spacer(Modifier.height(20.dp))

            // 驱力清单：名字一行，右边是涨/平/落，不画格
            Text(
                text = "驱力",
                color = Rite.SilverDim,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.height(12.dp))
            if (now.drives.isEmpty()) {
                Text(
                    text = "暂未读到驱力",
                    color = Rite.SilverDim.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Serif,
                )
            } else {
                now.drives.forEachIndexed { index, drive ->
                    DriveRow(name = drive.name, level = drive.level, index = index)
                }
            }

            Spacer(Modifier.height(26.dp))
            Hairline()
            Spacer(Modifier.height(18.dp))

            // 底部两个动作：刷新 / 结算
            Row(verticalAlignment = Alignment.CenterVertically) {
                SolidKey(text = "刷新", onClick = { vm.refresh() })
                Spacer(Modifier.width(14.dp))
                SolidKey(text = "结算一回", onClick = { vm.settle() })
            }
            state.notice?.let { notice ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = notice,
                    color = Rite.SilverDim,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Serif,
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = buildString {
                    append("revision ")
                    append(now.revision)
                    if (now.consciousness.isNotBlank()) {
                        append("　·　")
                        append(if (now.consciousness == "awake") "醒着" else "睡着")
                    }
                },
                color = Rite.SilverDim.copy(alpha = 0.45f),
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** 一条驱力：左边名字带序号，右边一字判语 */
@Composable
private fun DriveRow(name: String, level: String, index: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = (index + 1).toString().padStart(2, '0'),
            color = Rite.SilverDim.copy(alpha = 0.40f),
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = name,
            color = Rite.Silver.copy(alpha = 0.90f),
            fontSize = 12.5.sp,
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = level.ifBlank { "平" },
            color = when (level) {
                "涨" -> Rite.Silver
                "落" -> Rite.SilverBlue
                else -> Rite.SilverDim.copy(alpha = 0.65f)
            },
            fontSize = 11.sp,
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Serif,
        )
    }
}

/** 未开启时的引导：只说一步，不摆卡片 */
@Composable
private fun IdleGuide(onEnable: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "心潮还没接上。它在你手机本地跑着，是这个 App 之外的一个小服务。",
            color = Rite.SilverDim.copy(alpha = 0.75f),
            fontSize = 11.5.sp,
            lineHeight = 20.sp,
            fontFamily = FontFamily.Serif,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "打开开关后，它会把自己的状态递过来：驱力、情绪、梦的余韵。",
            color = Rite.SilverDim.copy(alpha = 0.75f),
            fontSize = 11.5.sp,
            lineHeight = 20.sp,
            fontFamily = FontFamily.Serif,
        )
        Spacer(Modifier.height(14.dp))
        SolidKey(text = "接上", onClick = onEnable)
    }
}

/** 一根极细的银线，只做分隔，不当边框 */
@Composable
private fun Hairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.22f),
                        Rite.SilverLine.copy(alpha = 0.22f),
                        Color.Transparent,
                    )
                )
            )
    )
}
