/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.backup.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.emyth.app.R
import kotlin.system.exitProcess
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RitePanelShape
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun BackupDialog() {
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                text = stringResource(R.string.backup_page_restart_app),
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                letterSpacing = 2.5.sp,
            )
        },
        text = { Text(stringResource(R.string.backup_page_restart_desc)) },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(1.dp),
                onClick = {
                    exitProcess(0)
                }
            ) {
                Text(stringResource(R.string.backup_page_restart_app))
            }
        },
        shape = RitePanelShape,
        containerColor = Rite.Panel,
    )
}
