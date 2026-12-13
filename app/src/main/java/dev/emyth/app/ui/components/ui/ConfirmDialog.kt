/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.components.rite.GhostKeyContent

private val SlabShape = RoundedCornerShape(1.dp)

/**
 * 全站确认框：直角石板 + 银字衬线 + 银色按钮。
 *
 * 这是 App 里出现频率最高的一个弹窗，所有二改页面都从这里过，所以形状和字色都锁在这一层。
 */
@Composable
fun RikkaConfirmDialog(
    show: Boolean,
    title: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    text: @Composable () -> Unit,
) {
    if (!show) {
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Rite.Float,
        shape = SlabShape,
        title = {
            Text(
                text = title,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                letterSpacing = 1.8.sp,
            )
        },
        text = text,
        confirmButton = {
            GhostKeyContent(onClick = onConfirm) {
                Text(
                    text = confirmText,
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.4.sp,
                )
            }
        },
        dismissButton = {
            GhostKeyContent(onClick = onDismiss) {
                Text(
                                text = dismissText,
                                color = Rite.SilverDim,
                                fontFamily = FontFamily.Serif,
                )
            }
        },
    )
}
