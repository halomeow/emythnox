/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.File01
import me.rerere.hugeicons.stroke.Share01
import dev.emyth.app.R
import dev.emyth.app.data.export.ExporterState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.components.rite.GhostKeyContent

private val SlabShape = RoundedCornerShape(1.dp)

/** 导出方式选择：两条银线账目，不做卡片阴影 */
@Composable
fun <T> ExportDialog(
    exporter: ExporterState<T>,
    title: String? = null,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Rite.Float,
        shape = SlabShape,
        title = {
            Text(
                text = title ?: stringResource(R.string.export_title),
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                letterSpacing = 1.8.sp,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportRow(
                    icon = HugeIcons.File01,
                    title = stringResource(R.string.export_to_file),
                    caption = stringResource(R.string.export_to_file_desc),
                ) {
                        exporter.exportToFile()
                        onDismiss()
                }
                ExportRow(
                    icon = HugeIcons.Share01,
                    title = stringResource(R.string.export_share),
                    caption = stringResource(R.string.export_share_desc),
                ) {
                        exporter.exportAndShare()
                        onDismiss()
                }
            }
        },
        confirmButton = {
            GhostKeyContent(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.export_cancel),
                    color = Rite.SilverDim,
                    fontFamily = FontFamily.Serif,
                )
            }
        },
    )
}

@Composable
private fun ExportRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    caption: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.75f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Rite.SilverBlue.copy(alpha = 0.85f),
        )
        Column {
            Text(
                text = title,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = caption,
                color = Rite.SilverDim.copy(alpha = 0.48f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
            )
            }
        }
}
