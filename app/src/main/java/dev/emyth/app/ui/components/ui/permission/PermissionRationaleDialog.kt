/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui.permission

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AlertCircle
import dev.emyth.app.R
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

private val SlabShape = RoundedCornerShape(2.dp)

/**
 * 权限请求说明：一页银线契书。
 *
 * 上方一线垂银与一枚呼吸的警示，中部逐条列出要的东西，底部两枚直角银键。
 */
@Composable
internal fun PermissionRationaleDialog(
    permissions: List<PermissionInfo>,
    permanentlyDeniedPermissions: List<PermissionInfo>,
    onProceed: () -> Unit,
    onCancel: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onCancel,
    ) {
        val transition = rememberInfiniteTransition(label = "permission")
        val breath by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3200), RepeatMode.Reverse),
            label = "permission-breath",
        )
        val hasPermanentlyDenied = permanentlyDeniedPermissions.isNotEmpty()

        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(SlabShape)
                .background(Rite.Float)
                .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.22f)),
        ) {
            // 顶缘一线银
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Rite.SilverLine.copy(alpha = 0.5f),
                                Color.Transparent,
            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.45f))
                            )
                        )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Icon(
                    imageVector = HugeIcons.AlertCircle,
                    contentDescription = null,
                    modifier = Modifier
                        .size(22.dp),
                    tint = Rite.SilverBlue.copy(alpha = 0.35f + breath * 0.5f),
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.permission_diaog_title),
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (hasPermanentlyDenied) {
                        stringResource(R.string.permission_desc_goto_setting)
                    } else {
                        stringResource(R.string.permission_desc_require_permission)
                    },
                    color = Rite.SilverDim.copy(alpha = 0.6f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(permissions) { permissionInfo ->
                        PermissionItem(
                            permissionInfo = permissionInfo,
                            isPermanentlyDenied = permanentlyDeniedPermissions.contains(permissionInfo),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    SilverKey(
                        text = stringResource(R.string.cancel),
                            onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    )
                    SilverKey(
                        text = if (hasPermanentlyDenied) {
                            stringResource(R.string.permission_go_to_settings)
                } else {
                            stringResource(R.string.confirm)
                        },
                            onClick = onProceed,
                        emphasized = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** 直角银键 */
@Composable
private fun SilverKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(SlabShape)
            .background(if (emphasized) Rite.SilverBlueDeep.copy(alpha = 0.5f) else Color.Transparent)
            .border(
                0.8.dp,
                Rite.SilverLine.copy(alpha = if (emphasized) 0.55f else 0.22f),
                SlabShape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (emphasized) Rite.Silver else Rite.SilverDim.copy(alpha = 0.8f),
            fontFamily = FontFamily.Serif,
            fontSize = 12.sp,
            letterSpacing = 1.6.sp,
        )
    }
}

/**
 * 单个权限项：一条账目，左缘竖银线，右端钤印
 */
@Composable
private fun PermissionItem(
    permissionInfo: PermissionInfo,
    modifier: Modifier = Modifier,
    isPermanentlyDenied: Boolean = false,
) {
    Row(
        modifier = modifier
            .clip(SlabShape)
            .background(Rite.Panel.copy(alpha = 0.6f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.10f)),
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(46.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = if (isPermanentlyDenied) 0.20f else 0.4f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    ProvideTextStyle(
                        value = androidx.compose.ui.text.TextStyle(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            letterSpacing = 0.8.sp,
                        )
            ) {
                        permissionInfo.displayName()
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (permissionInfo.required) {
                        RiteSeal(
                                text = stringResource(R.string.permission_required),
                            color = Rite.SilverBlue,
                            )
                        }
                    if (isPermanentlyDenied) {
                        RiteSeal(
                                text = stringResource(R.string.permission_permanently_denied),
                            color = Rite.Error,
                            )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            ProvideTextStyle(
                value = androidx.compose.ui.text.TextStyle(
                    color = Rite.SilverDim.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    lineHeight = 16.sp,
                )
            ) {
                permissionInfo.usage()
            }
        }
    }
}

/** 小钤：极暗底 + 同色描边 + 同色字 */
@Composable
private fun RiteSeal(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(SlabShape)
            .background(color.copy(alpha = 0.10f))
            .riteEdgeLine(color.copy(alpha = 0.45f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = FontFamily.Serif,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
        )
    }
}