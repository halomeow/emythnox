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
import androidx.compose.material3.Icons
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icons.Icons.Default.ExpandLess
import androidx.compose.material3.icons.Icons.Default.ExpandMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.context.LocalSettings
import dev.emyth.app.ui.pages.chat.AssistantBackground
import dev.emyth.app.ui.components.rite.SolidKey
import dev.emyth.app.data.xinchao.XinchaoCabinNote
import dev.emyth.app.ui.pages.xinchao.XinchaoUiState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.SolidColor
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
    val setting = LocalSettings.current

    // 底和聊天页同源：全局壁纸 / 主题包壁纸 / 纯色，全跟设置走，
    // 不再写死一块黑底——否则一换壁纸这里就成了孤岛。
    Box(modifier = Modifier.fillMaxSize()) {
        AssistantBackground(setting = setting)

        Scaffold(
            containerColor = Color.Transparent,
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
                // 壁纸上直接排字会糊，垫一层极淡的暗色，
                // 只到能读清为止，不做卡片也不做渐变。
                .background(Color.Black.copy(alpha = 0.30f))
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

            Spacer(Modifier.height(22.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))
            TokenField(
                token = state.setting.token,
                onTokenChange = { t -> vm.updateSetting { it.copy(token = t) } },
                endpoint = state.setting.endpoint,
                onEndpointChange = { e -> vm.updateSetting { it.copy(endpoint = e) } },
                dashboardToken = state.setting.dashboardToken,
                onDashboardTokenChange = { d -> vm.updateSetting { it.copy(dashboardToken = d) } },
            )
            Spacer(Modifier.height(18.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            SayLine(onSay = { vm.say(it) })

            state.cabinNotice?.let { notice ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = notice,
                    color = Rite.SilverDim.copy(alpha = 0.70f),
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Serif,
                )
            }

            Spacer(Modifier.height(20.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))

            // 小屋：来信、自己写的信、账本。没有看板令牌就不显示正文，只给一句提示。
            Text(
                text = "小屋",
                color = Rite.SilverDim,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.height(12.dp))
            if (state.cabinLoading) {
                Text(
                    text = "正在读小屋…",
                    color = Rite.SilverDim.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Serif,
                )
            } else {
                val cabin = state.cabin
                if (cabin == null) {
                    Text(
                        text = "小屋读不到：看板令牌没填，或者心潮服务没开。在上面的「改」里把令牌填上。",
                        color = Rite.SilverDim.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        lineHeight = 19.sp,
                        fontFamily = FontFamily.Serif,
                    )
                } else {
                    // 小屋里的信分三种：对方（AI）写给你、已开锁的；
                    // 对方写给你、还上着锁的；你自己写过去的。
                    val unlocked = cabin.notes.filter { it.from == "ai" && !it.locked }
                    val locked = cabin.notes.filter { it.from == "ai" && it.locked }
                    val mine = cabin.notes.filter { it.from == "user" }
                    if (unlocked.isEmpty() && locked.isEmpty() && mine.isEmpty()) {
                        Text(
                            text = "小屋里还没有信。你先去跟她说点什么吧。",
                            color = Rite.SilverDim.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Serif,
                        )
                    }
                    if (locked.isNotEmpty()) {
                        Text(
                            text = "有 ${locked.size} 封上锁的信（最近 ${locked.first().createdAt.ifBlank { "—" }}），正文读不到。",
                            color = Rite.Silver.copy(alpha = 0.78f),
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Serif,
                        )
                        locked.forEach { note ->
                            Spacer(Modifier.height(6.dp))
                            SolidKey(
                                text = "开锁 ${note.id.take(8)}",
                                onClick = { vm.unlockNote(note.id) },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    if (unlocked.isNotEmpty()) {
                        Text(
                            text = "来信（已开锁）",
                            color = Rite.SilverDim,
                            fontSize = 9.sp,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Serif,
                        )
                        Spacer(Modifier.height(8.dp))
                        unlocked.forEach { note ->
                            CabinLetter(note = note, onLock = { vm.unlockNote(it, true) })
                        }
                    }
                    if (mine.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "你自己写过的信",
                            color = Rite.SilverDim,
                            fontSize = 9.sp,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Serif,
                        )
                        Spacer(Modifier.height(8.dp))
                        mine.forEach { note ->
                            CabinLetter(note = note, onLock = null, mine = true)
                        }
                    }
                    if (cabin.ledger.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Hairline()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "恋爱账本",
                            color = Rite.SilverDim,
                            fontSize = 9.sp,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Serif,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "支出 ${cabin.totals.expense}　收入 ${cabin.totals.income}　净额 ${cabin.totals.net}",
                            color = Rite.Silver.copy(alpha = 0.80f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Serif,
                        )
                        cabin.ledger.forEach { entry ->
                            Text(
                                text = "${entry.date.ifBlank { "—" }} ${entry.item}  ${entry.type} ${entry.amount}",
                                color = Rite.SilverDim.copy(alpha = 0.65f),
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Serif,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            DataFold(now = now)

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

// ---------------------------------------------------------------------------
// 数据折叠条
//
// 心潮递过来的不只是「此刻」那一句话：revision、情绪坐标、每一股驱力的
// 具体数值、最近一场梦的余韵，都在 state 里。页面正文不堆这些，
// 这里收成一行：默认只露 revision + 情绪 + 顶部三条驱力，
// 点一下展开看全列表和梦。用 RiteSeal 做展开箭头，无底盘无边框。
// ------------------------------------------------------------------------- */
@Composable
private fun DataFold(now: XinchaoNow) {
    var expanded by remember { mutableStateOf(false) }
    val topDrives = now.drives.take(3)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoRipple { expanded = !expanded },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "数据",
                color = Rite.SilverDim,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.width(10.dp))
            MoodLine(now = now, compact = true)
            Spacer(Modifier.weight(1f))
            topDrives.forEach { drive ->
                Text(
                    text = "${drive.name} ${drive.level}",
                    color = Rite.Silver.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Serif,
                )
                Spacer(Modifier.width(10.dp))
            }
            RiteSeal(
                imageVector = if (expanded) ExpandLess else ExpandMore,
                onClick = { expanded = !expanded },
                tint = Rite.SilverDim.copy(alpha = 0.55f),
            )
        }
        Hairline()
        if (expanded) {
            Spacer(Modifier.height(14.dp))
            now.drives.forEachIndexed { index, drive ->
                DriveRow(name = drive.name, level = drive.level, index = index)
            }
            Spacer(Modifier.height(14.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            Text(
                text = "情绪坐标",
                color = Rite.SilverDim,
                fontSize = 9.sp,
                letterSpacing = 3.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.height(8.dp))
            MoodLine(now = now, compact = false)
            if (now.dreamResidue.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Hairline()
                Spacer(Modifier.height(14.dp))
                DreamLine(residue = now.dreamResidue)
            }
        }
    }
}

/** 一行情绪：valence / arousal，可压缩到一字带过 */
@Composable
private fun MoodLine(now: XinchaoNow, compact: Boolean) {
    val v = now.mood.valence
    val a = now.mood.arousal
    val vWord = when {
        v >= 0.6 -> "愉"
        v >= 0.2 -> "平"
        v > -0.2 -> "淡"
        v > -0.6 -> "低"
        else -> " Sad"
    }
    val aWord = when {
        a >= 0.6 -> "高"
        a >= 0.3 -> "中"
        else -> "静"
    }
    if (compact) {
        Text(
            text = "$vWord$aWord",
            color = Rite.Silver.copy(alpha = 0.70f),
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            fontFamily = FontFamily.Serif,
        )
    } else {
        Text(
            text = buildString {
                append("valence ")
                append("%.2f".format(v))
                append("  ")
                append(vWord)
                append("   arousal ")
                append("%.2f".format(a))
                append("  ")
                append(aWord)
            },
            color = Rite.Silver.copy(alpha = 0.85f),
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 梦的余韵：一行斜体小字，像夹在账页里的便签 */
@Composable
private fun DreamLine(residue: String) {
    Text(
        text = "梦 · $residue",
        color = Rite.SilverBlue.copy(alpha = 0.78f),
        fontSize = 11.sp,
        lineHeight = 20.sp,
        fontFamily = FontFamily.Serif,
        fontStyle = androidx.compose.ui.text.font.FontStyleItalic,
        modifier = Modifier.fillMaxWidth(),
    )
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

/**
 * 令牌与地址。
 *
 * 不用 TextField：输入框在这种页面里太像表单。
 * 一条横线、一行字，输完就收起来。
 */
@Composable
private fun TokenField(
    token: String,
    onTokenChange: (String) -> Unit,
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    dashboardToken: String = "",
    onDashboardTokenChange: (String) -> Unit = {},
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(token) }
    var dashboardDraft by remember { mutableStateOf(dashboardToken) }
    var addrDraft by remember { mutableStateOf(endpoint) }

    if (!editing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (token.isBlank()) "未填令牌" else "已填令牌",
                color = Rite.SilverDim.copy(alpha = 0.60f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Serif,
            )
            Spacer(Modifier.width(12.dp))
            SolidKey(text = "改", onClick = { editing = true })
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            FieldLine(
                label = "地址",
                value = addrDraft,
                onValueChange = { addrDraft = it },
            )
            Spacer(Modifier.height(14.dp))
            FieldLine(
                label = "令牌",
                value = draft,
                onValueChange = { draft = it },
            )
            Spacer(Modifier.height(16.dp))
            FieldLine(
                label = "看板令牌（读小屋用）",
                value = dashboardDraft,
                onValueChange = { dashboardDraft = it },
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SolidKey(text = "存", onClick = {
                    onEndpointChange(addrDraft.trim())
                    onTokenChange(draft.trim())
                    onDashboardTokenChange(dashboardDraft.trim())
                    editing = false
                })
                Spacer(Modifier.width(14.dp))
                SolidKey(text = "收起", onClick = { editing = false })
            }
        }
    }
}

/** 一行无框输入：小标签 + 字 + 底线 */
@Composable
private fun FieldLine(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = Rite.SilverDim.copy(alpha = 0.55f),
            fontSize = 9.sp,
            letterSpacing = 2.sp,
            fontFamily = FontFamily.Serif,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Rite.Silver.copy(alpha = 0.90f),
                fontSize = 11.5.sp,
            ),
            cursorBrush = SolidColor(Rite.SilverDim),
            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        )
        Hairline()
    }
}

/** 一句话输入：说给她听，回车即送 */
@Composable
private fun SayLine(onSay: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Rite.Silver.copy(alpha = 0.90f),
                fontSize = 12.sp,
                fontFamily = FontFamily.Serif,
            ),
            cursorBrush = SolidColor(Rite.SilverDim),
            decorationBox = { inner ->
                Box {
                    if (text.isBlank()) {
                        Text(
                            text = "跟她说句话…",
                            color = Rite.SilverDim.copy(alpha = 0.35f),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Serif,
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        Spacer(Modifier.width(12.dp))
        SolidKey(text = "说", onClick = {
            if (text.isNotBlank()) {
                onSay(text)
                text = ""
            }
        })
    }
}

/** 一封信：左正文，右上锁/开锁按钮。 */
@Composable
private fun CabinLetter(
    note: XinchaoCabinNote,
    onLock: ((String) -> Unit)?,
    mine: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = note.createdAt.ifBlank { "—" },
            color = Rite.SilverDim.copy(alpha = 0.45f),
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            fontFamily = FontFamily.Serif,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = note.content,
            color = Rite.Silver.copy(alpha = 0.88f),
            fontSize = 12.sp,
            lineHeight = 21.sp,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.fillMaxWidth(),
        )
        if (onLock != null && !mine) {
            Spacer(Modifier.height(6.dp))
            SolidKey(
                text = if (note.locked) "开锁" else "重新锁上",
                onClick = { onLock(note.id) },
            )
        }
    }
}
