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
import androidx.compose.ui.res.stringResource
import dev.emyth.app.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.components.rite.GhostKeyContent

private val SlabShape = RoundedCornerShape(1.dp)

/** 风险确认：与确认框同形，只有确认键用压暗的红 */
@Composable
fun RiskConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(R.string.risk_confirm_understood),
    dismissText: String = stringResource(R.string.risk_confirm_cancel),
) {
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
                letterSpacing = 1.6.sp,
            )
        },
        text = {
            Text(
                text = message,
                color = Rite.SilverDim,
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            GhostKeyContent(onClick = onConfirm) {
                Text(
                    text = confirmText,
                    color = Rite.Error,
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
