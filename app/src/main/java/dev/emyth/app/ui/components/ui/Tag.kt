/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.emyth.app.ui.components.rite.riteEdgeLine
import dev.emyth.app.ui.theme.extendColors
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

private val TagShape = RoundedCornerShape(1.dp)

enum class TagType {
    DEFAULT,
    SUCCESS,
    ERROR,
    WARNING,
    INFO
}

@Composable
fun Tag(
    modifier: Modifier = Modifier,
    type: TagType = TagType.DEFAULT,
    onClick: (() -> Unit)? = null,
    children: @Composable RowScope.() -> Unit
) {
    // 圣仪：标签不铺底、不描边。
    //
    // 之前给每枚标签垫了一块 accent.copy(alpha=0.08f) 的底，
    // 于是一行模型名下面挂着七八个浅灰小方块，
    // 整页看起来像一张贴满便签的表格，而不是一行注记。
    //
    // 现在标签只靠字色区分：内容多一点就暖一点，危险才用红。
    val accent = when (type) {
        TagType.SUCCESS -> Rite.SilverBlue
        TagType.ERROR -> Rite.Error
        TagType.WARNING -> Rite.SilverLine
        TagType.INFO -> Rite.SilverBlue
        else -> Rite.SilverDim
    }
    ProvideTextStyle(
        MaterialTheme.typography.labelSmall.copy(
            color = accent.copy(alpha = 0.72f),
            fontFamily = FontFamily.Serif,
            letterSpacing = 0.8.sp,
        )
    ) {
        Row(
            modifier = modifier
                .clip(TagShape)
                .let {
                    if (onClick != null) {
                        it.clickable { onClick() }
                    } else {
                        it
                    }
                }
                .padding(horizontal = 1.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            children()
        }
    }
}

@Composable
@Preview(showBackground = true)
private fun TagPreview() {
    Column(
        modifier = Modifier.padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Tag(type = TagType.SUCCESS) {
            Text("测试")
        }
        Tag(type = TagType.ERROR) {
            Text("测试")
        }
        Tag(type = TagType.WARNING) {
            Text("测试")
        }
        Tag(type = TagType.INFO) {
            Text("测试")
        }
        Tag(type = TagType.DEFAULT) {
            Text("测试")
        }
    }
}
