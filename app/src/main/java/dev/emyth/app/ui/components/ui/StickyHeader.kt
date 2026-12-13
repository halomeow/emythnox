/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

/**
 * 吸顶小标：一小段银线 + 银灰衬线小字，用在分组列表的分节处。
 */
@Composable
fun StickyHeader(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        ProvideTextStyle(
            TextStyle(
                color = Rite.SilverDim.copy(alpha = 0.7f),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
            )
        ) {
            Row(
                modifier = Modifier.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(0.9.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.45f))
                )
                Spacer(Modifier.width(8.dp))
            content()
        }
    }
}
}