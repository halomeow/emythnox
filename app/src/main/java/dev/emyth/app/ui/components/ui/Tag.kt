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
    // 圣仪：不再用饱和底色，改用极暗底 + 细银线，靠字色区分类型
    val accent = when (type) {
        TagType.SUCCESS -> Rite.SilverBlue
        TagType.ERROR -> Rite.Error
        TagType.WARNING -> Rite.SilverLine
        TagType.INFO -> Rite.SilverBlue
        else -> Rite.SilverDim
    }
    val background = when (type) {
        TagType.ERROR -> Rite.Error.copy(alpha = 0.10f)
        else -> accent.copy(alpha = 0.08f)
    }
    ProvideTextStyle(
        MaterialTheme.typography.labelSmall.copy(
            color = accent.copy(alpha = 0.92f),
            fontFamily = FontFamily.Serif,
            letterSpacing = 0.8.sp,
        )
    ) {
        Row(
            modifier = modifier
                .clip(TagShape)
                .background(background)
                .riteEdgeLine(accent.copy(alpha = 0.22f))
                .let {
                    if (onClick != null) {
                        it.clickable { onClick() }
                    } else {
                        it
                    }
                }
                .padding(horizontal = 6.dp, vertical = 1.5.dp),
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
