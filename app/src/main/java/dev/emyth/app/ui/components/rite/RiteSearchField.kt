/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

/**
 * 圣仪搜索栏：一条底线 + 一枚银件，不是方框。
 *
 * 之前搜索框用的是 Material 的 OutlinedTextField，四边闭合、
 * 底下还垫一块 Surface，整页看着像一张 Excel 表。
 *
 * 这里改成：图标 + 文字 + 底下那一道极细银线。
 * 银线用横向渐变，两端淡出，像铅笔在纸上划出来的一道。
 */
@Composable
fun RiteSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Search,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(7.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = Rite.SilverDim.copy(alpha = 0.36f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        letterSpacing = 0.6.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = LocalTextStyle.current.merge(
                        TextStyle(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            letterSpacing = 0.6.sp,
                        )
                    ),
                    cursorBrush = SolidColor(Rite.SilverBlue.copy(alpha = 0.75f)),
                    keyboardOptions = keyboardOptions.copy(imeAction = imeAction),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(1.dp)),
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(7.dp))
                trailing()
            }
        }
        Spacer(Modifier.height(6.dp))
        // 底线：两端淡出，中间亮一点
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = 0.34f),
                            Rite.SilverLine.copy(alpha = 0.34f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}
