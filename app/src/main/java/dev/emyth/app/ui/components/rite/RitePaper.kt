/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.emyth.app.R
import kotlin.math.roundToInt

/**
 * 一张撕边纸。素材四角是手撕出来的，整张拉伸会把纸边横向扯细，
 * 所以按九宫格画：四角原样、四边单向拉、腹部平铺，
 * 这样任意宽高下纸边都还是那张纸本身的形状。
 */
@Composable
fun rememberPaperSheet(resId: Int = R.drawable.rite_paper_torn): ImageBitmap? {
    val resources = LocalContext.current.resources
    return remember(resId) {
        runCatching { BitmapFactory.decodeResource(resources, resId)?.asImageBitmap() }.getOrNull()
    }
}

fun DrawScope.drawPaperSheet(
    image: ImageBitmap,
    edgePx: Float,
    tint: Color? = null,
) {
    val sw = image.width
    val sh = image.height
    if (sw <= 8 || sh <= 8) return
    val srcEdge = minOf(58, sw / 3, sh / 3)
    val dstEdge = minOf(edgePx, size.width / 2f, size.height / 2f)
    if (dstEdge <= 0f) return

    val filter = tint?.let { ColorFilter.tint(it, BlendMode.Multiply) }
    val srcX = intArrayOf(0, srcEdge, sw - srcEdge)
    val srcW = intArrayOf(srcEdge, sw - 2 * srcEdge, srcEdge)
    val dstX = floatArrayOf(0f, dstEdge, size.width - dstEdge)
    val dstW = floatArrayOf(dstEdge, size.width - 2 * dstEdge, dstEdge)
    val srcY = intArrayOf(0, srcEdge, sh - srcEdge)
    val srcH = intArrayOf(srcEdge, sh - 2 * srcEdge, srcEdge)
    val dstY = floatArrayOf(0f, dstEdge, size.height - dstEdge)
    val dstH = floatArrayOf(dstEdge, size.height - 2 * dstEdge, dstEdge)

    for (row in 0..2) {
        val dh = dstH[row].roundToInt()
        if (dh <= 0) continue
        for (col in 0..2) {
            val dw = dstW[col].roundToInt()
            if (dw <= 0) continue
            drawImage(
                image = image,
                srcOffset = IntOffset(srcX[col], srcY[row]),
                srcSize = IntSize(srcW[col], srcH[row]),
                dstOffset = IntOffset(dstX[col].roundToInt(), dstY[row].roundToInt()),
                dstSize = IntSize(dw, dh),
                colorFilter = filter,
            )
        }
    }
}

/**
 * 把一张纸直接画在调用者自己的背景上。
 *
 * 用在弹窗、上拉窗口的内容列上：列有多高，纸就有多高，
 * 不需要额外的 Box 包一层，也不会把 layout 尺寸撑开。
 */
@Composable
fun Modifier.paperBackground(
    tint: Color = Color(0xFF141417),
    alpha: Float = 0.99f,
    edge: Dp = 26.dp,
): Modifier {
    val paper = rememberPaperSheet()
    val edgePx = with(LocalDensity.current) { edge.toPx() }
    return when (paper) {
        null -> this
        else -> this
            .alpha(alpha)
            .drawBehind {
                drawPaperSheet(image = paper, edgePx = edgePx, tint = tint)
            }
    }
}
