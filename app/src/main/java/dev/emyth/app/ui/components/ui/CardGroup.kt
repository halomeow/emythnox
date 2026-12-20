/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import dev.emyth.app.ui.theme.CustomColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.components.rite.RiteSealMark

// 神圣优雅版：放弃 20dp 的大圆角卡片，收成一块几乎直角的石板，
// 行与行之间不再靠圆角分隔，而是一条极淡的银线。
private val CardGroupCorner = 1.dp
private val CardGroupItemSpacing = 0.dp
private val CardGroupInnerCorner = 0.dp

data class CardGroupItem(
    val onClick: (() -> Unit)?,
    val modifier: Modifier,
    val overlineContent: (@Composable () -> Unit)?,
    val headlineContent: @Composable () -> Unit,
    val supportingContent: (@Composable () -> Unit)?,
    val leadingContent: (@Composable () -> Unit)?,
    val trailingContent: (@Composable () -> Unit)?,
    val colors: ListItemColors?,
)

class CardGroupScope {
    internal val items = mutableListOf<CardGroupItem>()

    fun item(
        onClick: (() -> Unit)? = null,
        modifier: Modifier = Modifier,
        overlineContent: (@Composable () -> Unit)? = null,
        supportingContent: (@Composable () -> Unit)? = null,
        leadingContent: (@Composable () -> Unit)? = null,
        trailingContent: (@Composable () -> Unit)? = null,
        colors: ListItemColors? = null,
        headlineContent: @Composable () -> Unit,
    ) {
        items.add(
            CardGroupItem(
                onClick = onClick,
                modifier = modifier,
                overlineContent = overlineContent,
                headlineContent = headlineContent,
                supportingContent = supportingContent,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                colors = colors,
            )
        )
    }
}

@Composable
private fun CardGroupListItem(
    item: CardGroupItem,
    count: Int,
    index: Int,
) {
    val isFirst = index == 0
    val isLast = index == count - 1

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // 圆角固定，不再随按下变化；反馈改成左侧那道银线的明暗
    val topCorner = if (count == 1) CardGroupCorner else if (isFirst) CardGroupCorner else CardGroupInnerCorner
    val bottomCorner = if (count == 1) CardGroupCorner else if (isLast) CardGroupCorner else CardGroupInnerCorner
    val railAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 0.22f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "card-group-rail",
    )

    ListItem(
        headlineContent = item.headlineContent,
        modifier = item.modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    topStart = topCorner,
                    topEnd = topCorner,
                    bottomStart = bottomCorner,
                    bottomEnd = bottomCorner,
                )
            )
            .drawBehind {
                // 左缘一道竖向银线：所有设置行共用的记号
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Rite.SilverLine.copy(alpha = railAlpha * 0.35f),
                            Rite.SilverLine.copy(alpha = railAlpha),
                            Rite.SilverLine.copy(alpha = railAlpha * 0.35f),
                        )
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.12f),
                    size = androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height * 0.76f),
                )
            }
            .then(
                if (item.onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = item.onClick,
                    )
                } else Modifier
            ),
        overlineContent = item.overlineContent,
        supportingContent = item.supportingContent,
        leadingContent = item.leadingContent,
        trailingContent = item.trailingContent,
        colors = item.colors ?: CustomColors.listItemColors,
    )
}

/**
 * 一组设置行。
 *
 * seal：分区标题旁的一枚墨章（黑墨落在浅纸上）。全站 30 多处 CardGroup 共用这一个组件，
 * 所以只要给分区传一枚 seal，整页就多了一个记号，而不用逐行去改。
 */
@Composable
fun CardGroup(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    seal: Int? = null,
    content: @Composable CardGroupScope.() -> Unit,
) {
    val scope = CardGroupScope()
    scope.content()

    Column(modifier = modifier) {
        if (title != null) {
            CompositionLocalProvider(
                LocalContentColor provides Rite.SilverDim.copy(alpha = 0.72f)
            ) {
                ProvideTextStyle(
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 2.4.sp,
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 9.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        if (seal != null) {
                            // 有墨章：黑墨落在浅纸上，是这一节唯一的亮斑
                            RiteSealMark(drawable = seal, size = 19.dp)
                            Spacer(modifier = Modifier.width(9.dp))
                        } else {
                            // 标题前：一小段银线 + 一枚菱形，像陈列柜的铜牌
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(1.dp)
                                    .background(
                                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            listOf(
                                                Rite.SilverLine.copy(alpha = 0.52f),
                                                Rite.SilverLine.copy(alpha = 0.08f),
                                            )
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Box(
                                modifier = Modifier
                                    .size(3.4.dp)
                                    .rotate(45f)
                                    .background(Rite.SilverLine.copy(alpha = 0.60f))
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                        }
                        title()
                    }
                }
            }
        }
        val count = scope.items.size
        scope.items.fastForEachIndexed { index, item ->
            CardGroupListItem(item = item, count = count, index = index)
            if (index != count - 1) {
                // 行间一条几乎看不见的银线，比留白更像一页账册
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .padding(start = 16.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Rite.SilverLine.copy(alpha = 0.14f),
                                    Rite.SilverLine.copy(alpha = 0.04f),
                                )
                            )
                        )
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CardGroupPreview() {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Card Group")
                },
                colors = CustomColors.topBarColors,
            )
        },
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            CardGroup(
                modifier = Modifier.padding(horizontal = 16.dp),
                title = { Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.5.sp,
                    fontSize = 14.sp,
                    text = "About"
                ) },
            ) {
                item(
                    headlineContent = { Text("第一项") },
                )
                item(
                    headlineContent = { Text("第二项") },
                    supportingContent = { Text("支持文本") },
                )
                item(
                    onClick = {},
                    headlineContent = { Text("第三项") },
                    trailingContent = { Text("→") },
                )
            }
        }
    }
}
