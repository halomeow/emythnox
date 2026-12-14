/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import dev.emyth.app.ui.components.rite.RiteGlyph
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.emyth.app.R
import dev.emyth.app.ui.theme.Rite

/* ---------------------------------------------------------------------------
 * 银件
 *
 * 全站不再直接 `RiteGlyph(HugeIcons.X)`。
 *
 * 矢量图标本身是纯色平涂，放在这套冷银底上读起来像网页里的黑色小图标——
 * 这是「看起来很现代」最直接的证据。这里把它当成一片被压出来的银：
 * 上缘受光、中段回亮、下缘沉进石头，用一条竖向渐变（SrcIn 裁切）走完。
 *
 * 于是同一个图标在深底上有了「浮雕」的读法，不需要给每个图标画素材，
 * 也不会出现一批风格不一的贴图。
 * ------------------------------------------------------------------------- */

/**
 * 银件图标。
 *
 * 参数顺序与 Material3 的 `Icon` 一致，所以调用点只换函数名。
 * 若调用方显式给了 tint（危险色、局部强调），渐变围着这个色做起伏，
 * 不再一律换成银——危险操作得看得出是危险。
 */
/**
 * 矢量名 → 素材。
 *
 * 全站还有几十处 `RiteGlyph(HugeIcons.X)`。一个一个文件改造不现实，
 * 而且改造完仍然是一批极简矢量小图标，和这套蚀刻素材不是一路。
 * 所以在 RiteGlyph 内部加一层查表：命中就画素材，没命中就退回原来的银件。
 *
 * 只映射「有明确物件语义」的图标。方向箭头、加减号这类符号类不映射——
 * 它们在 14~16dp 上本来就不需要图案，换成素材反而糊成一团。
 */
private val RiteGlyphRelics: Map<String, Int> = mapOf(
    // 打开/查看
    "Search01" to R.drawable.rite_key_old_silver,
    "AiSearch02" to R.drawable.rite_key_old_silver,
    "GlobalSearch" to R.drawable.rite_key_old_silver,
    "Menu01" to R.drawable.rite_key_old_silver,
    "Menu02" to R.drawable.rite_key_old_silver,
    "Menu03" to R.drawable.rite_key_old_silver,
    "LeftToRightListBullet" to R.drawable.rite_chain_h_silver,
    "Settings01" to R.drawable.rite_gem_flower_silver,
    "Settings02" to R.drawable.rite_gem_flower_silver,
    "Settings03" to R.drawable.rite_gem_flower_silver,
    // 声音
    "Voice" to R.drawable.rite_wing_cluster_silver,
    "MusicNote01" to R.drawable.rite_disc_moon_silver,
    "MusicNote03" to R.drawable.rite_disc_moon_silver,
    "PlayCircle" to R.drawable.rite_ring_oval_silver,
    "PauseCircle" to R.drawable.rite_ring_oval_silver,
    "VolumeHigh" to R.drawable.rite_wing_cluster_silver,
    // 书写
    "PencilEdit01" to R.drawable.rite_nib_silver,
    "PencilEdit02" to R.drawable.rite_nib_silver,
    "MessageAdd01" to R.drawable.rite_quill_silver,
    "MessageAdd02" to R.drawable.rite_quill_silver,
    "QuoteUp" to R.drawable.rite_quill_silver,
    // 思考
    "Idea" to R.drawable.rite_candle_silver,
    "Idea01" to R.drawable.rite_candle_silver,
    "Brain02" to R.drawable.rite_gem_flower_silver,
    "Sparkles" to R.drawable.rite_sparkles_silver,
    "Zap" to R.drawable.rite_sparkles_silver,
    // 收纳
    "Package" to R.drawable.rite_box_swirl_silver,
    "Package01" to R.drawable.rite_box_swirl_silver,
    "Folder01" to R.drawable.rite_frame_case_silver,
    "Folder02" to R.drawable.rite_frame_case_silver,
    "FolderAdd" to R.drawable.rite_frame_case_silver,
    "File01" to R.drawable.rite_key_old_silver,
    "File02" to R.drawable.rite_key_old_silver,
    "Files02" to R.drawable.rite_key_old_silver,
    "Archive" to R.drawable.rite_box_swirl_silver,
    // 标记
    "Pin" to R.drawable.rite_ring_beads_silver,
    "PinOff" to R.drawable.rite_ring_oval_silver,
    "Favourite" to R.drawable.rite_heart_black_silver,
    "Bookmark01" to R.drawable.rite_heart_black_silver,
    "Delete01" to R.drawable.rite_crossbones_silver,
    "Cancel01" to R.drawable.rite_crossbones_silver,
    "Cancel02" to R.drawable.rite_crossbones_silver,
    // 流转
    "Refresh01" to R.drawable.rite_swirl_line_silver,
    "Refresh03" to R.drawable.rite_swirl_line_silver,
    "TransactionHistory" to R.drawable.rite_swirl_line_silver,
    "Forward01" to R.drawable.rite_ribbon_arms_silver,
    "Forward02" to R.drawable.rite_ribbon_arms_silver,
    // 媒体
    "Image01" to R.drawable.rite_frame_lace_sq_silver,
    "Image02" to R.drawable.rite_frame_lace_sq_silver,
    "Image03" to R.drawable.rite_frame_lace_sq_silver,
    "Camera01" to R.drawable.rite_frame_gem_oval_silver,
    "Camera02" to R.drawable.rite_frame_gem_oval_silver,
    "Video01" to R.drawable.rite_frame_baroque_silver,
    "Copy01" to R.drawable.rite_tag_blank_silver,
    "Copy02" to R.drawable.rite_tag_blank_silver,
    "Share01" to R.drawable.rite_ribbon_arms_silver,
    "UserAccount" to R.drawable.rite_frame_gem_oval_silver,
    "UserCircle" to R.drawable.rite_frame_gem_oval_silver,
)

/** 取 HugeIcons 生成的名字末段（形如 "Stroke.Search01" → "Search01"）。 */
private fun relicFor(imageVector: ImageVector): Int? {
    val raw = imageVector.name
    if (raw.isBlank()) return null
    val tail = raw.substringAfterLast('.').substringAfterLast('/').substringAfterLast(':')
    return RiteGlyphRelics[tail]
}

@Composable
fun RiteGlyph(
    imageVector: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = 24.dp,
) {
    val relic = relicFor(imageVector)
    if (relic != null) {
        RiteMotif(
            drawable = relic,
            size = size,
            modifier = modifier,
            alpha = 0.90f,
            tint = if (tint == Color.Unspecified) Rite.SilverDim else tint,
        )
        return
    }
    val base = if (tint == Color.Unspecified) Rite.SilverDim else tint
    val peak = lerp(base, Rite.Silver, 0.60f)
    val shade = lerp(base, Rite.Void, 0.42f)
    Box(
        modifier
            // 调用方给的 size 优先：外层的 size() 会把内层的值压回自己的约束
            .size(size)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                // 一片压进石头的银：受光面在上、沉影在下
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to peak,
                        0.42f to base,
                        0.76f to base,
                        1f to shade,
                    ),
                    blendMode = BlendMode.SrcIn,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.matchParentSize(),
        )
    }
}

/**
 * 素材件：把一张蚀刻素材压成银，用作按钮上的记号。
 *
 * 素材本身可能是暗调照片或浅刻线，直接贴上来会花。这里统一用同一套
 * 竖向银渐变走 SrcIn，素材就只剩「轮廓与刻痕」——像把铜版压进银箔。
 *
 * [silver] 关掉时保留原色，用于花朵、烛火这类需要一点暖意的位置。
 */
@Composable
fun RiteMotif(
    drawable: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    alpha: Float = 0.92f,
    silver: Boolean = true,
    tint: Color = Rite.SilverDim,
    rotate: Float = 0f,
) {
    Box(
        modifier
            .size(size)
            .graphicsLayer(
                alpha = alpha,
                rotationZ = rotate,
                compositingStrategy = CompositingStrategy.Offscreen,
            )
            .drawWithContent {
                if (!silver) return@drawWithContent
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to lerp(tint, Rite.Silver, 0.55f),
                        0.52f to tint,
                        1f to lerp(tint, Rite.Void, 0.45f),
                    ),
                    blendMode = BlendMode.SrcIn,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(drawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize(),
        )
    }
}