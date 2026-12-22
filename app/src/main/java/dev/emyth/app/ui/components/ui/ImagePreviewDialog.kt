/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import coil3.compose.rememberAsyncImagePainter
import com.dokar.sonner.ToastType
import com.jvziyaoyao.scale.image.pager.ImagePager
import com.jvziyaoyao.scale.zoomable.pager.rememberZoomablePagerState
import dev.emyth.app.ui.components.rite.riteEdgeLine
import dev.emyth.app.ui.components.rite.RiteGlyph
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Download01
import dev.emyth.app.data.files.FilesManager
import dev.emyth.app.ui.context.LocalToaster
import org.koin.compose.koinInject
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

@Composable
fun ImagePreviewDialog(
    images: List<String>,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val filesManager: FilesManager = koinInject()
    val state = rememberZoomablePagerState { images.size }
    val toaster = LocalToaster.current
    val lifecycleOwner = LocalLifecycleOwner.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box {
            ImagePager(
                modifier = Modifier.fillMaxSize(),
                pagerState = state,
                imageLoader = { index ->
                    // 生图相册传进来的是裸绝对路径（/data/...），Coil 不认没 scheme 的串；
                    // 聊天里是 file:// 开头，所以那边能显示。这里统一补齐。
                    val raw = images[index]
                    val model = when {
                        raw.isBlank() -> raw
                        raw.startsWith("file:") || raw.startsWith("content:") || raw.startsWith("http") -> raw
                        raw.startsWith("/") -> "file://$raw"
                        else -> raw
                    }
                    val painter = rememberAsyncImagePainter(model)
                    return@ImagePager Pair(painter, painter.intrinsicSize)
                },
            )

            // 底部银件：一枚下载钤 + 页码，呼吸式明暗
            val breathe by rememberInfiniteTransition(label = "imageFooter").animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(2800), RepeatMode.Reverse),
                label = "imageFooterAlpha"
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(1f)
                    .padding(bottom = 34.dp)
                    .graphicsLayer { alpha = breathe }
                    .background(Rite.Ink.copy(alpha = 0.72f), RoundedCornerShape(1.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clickable {
                        lifecycleOwner.lifecycleScope.launch {
                            runCatching {
                                toaster.show("正在保存")
                                val imgUrl = images[state.currentPage]
                                filesManager.saveMessageImage(context, imgUrl)
                                toaster.show(message = "已保存图片", type = ToastType.Success)
                            }.onFailure {
                                it.printStackTrace()
                                toaster.show(
                                    message = it.toString(),
                                    type = ToastType.Error
                                )
                            }
                        }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    RiteGlyph(
                        HugeIcons.Download01,
                        null,
                        tint = Rite.Silver,
                        modifier = Modifier.size(16.dp)
                    )
                    }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.35f))
                )
                Text(
                    text = "${state.currentPage + 1} / ${images.size}",
                    color = Rite.SilverDim,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.5.sp
                )
                }
            }
        }
    }
