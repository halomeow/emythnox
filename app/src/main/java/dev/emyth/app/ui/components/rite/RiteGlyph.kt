/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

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
import dev.emyth.app.ui.theme.LocalThemeSkin
import dev.emyth.app.ui.theme.drawableByName

/* ---------------------------------------------------------------------------
 * 银件
 *
 * 全站不再直接 `RiteGlyph(HugeIcons.X)`。
 *
 * 矢量图标本身是纯色平涂，放在这套冷银底上读起来像网页里的黑色小图标——
 * 这是「看起来很现代」最直接的证据。这里把它当成一片被压出来的银：
 * 上缘受光、中段回亮、下缘沉进石头，用一条竖向渐变（SrcIn 裁切）走完。
 * ------------------------------------------------------------------------- */

/**
 * 矢量名 → 素材。
 *
 * 只放「线条纤细、缩到 16dp 还能看出形状」的东西：笔尖、钥匙、羽毛、
 * 细链、花枝、小饰件。整块边框、相框、蕾丝垫这类大块面在这里缩成
 * 16dp 只会变成一坨金属疙瘩，所以不列进来，继续走银件矢量。
 */
private val RiteGlyphRelics: Map<String, Int> = mapOf(
    // 书写 / 记录
    "PencilEdit01" to R.drawable.rite_nib_silver,
    "PencilEdit02" to R.drawable.rite_nib_silver,
    "Edit01" to R.drawable.rite_nib_silver,
    "MessageAdd01" to R.drawable.rite_quill_silver,
    "MessageAdd02" to R.drawable.rite_quill_silver,
    "Message01" to R.drawable.rite_quill_silver,
    "Message02" to R.drawable.rite_quill_silver,
    "MessageMultiple01" to R.drawable.rite_quill_silver,
    "Notebook01" to R.drawable.rite_quill_silver,
    "Clipboard" to R.drawable.rite_tag_blank_silver,
    "TextSelection" to R.drawable.rite_nib_silver,
    "Copy01" to R.drawable.rite_tag_blank_silver,
    "Copy02" to R.drawable.rite_tag_blank_silver,
    // 开启 / 查看
    "Search01" to R.drawable.rite_key_old_silver,
    "AiSearch02" to R.drawable.rite_key_old_silver,
    "GlobalSearch" to R.drawable.rite_key_old_silver,
    "Menu01" to R.drawable.rite_key_old_silver,
    "Menu02" to R.drawable.rite_key_old_silver,
    "Menu03" to R.drawable.rite_key_old_silver,
    "Link01" to R.drawable.rite_chain_h_silver,
    "Connect" to R.drawable.rite_chain_h_silver,
    "LeftToRightListBullet" to R.drawable.rite_chain_h_silver,
    // 声音
    "Voice" to R.drawable.rite_wing_cluster_silver,
    "VolumeHigh" to R.drawable.rite_wing_cluster_silver,
    "Mic01" to R.drawable.rite_wing_cluster_silver,
    "CallIncoming01" to R.drawable.rite_wing_cluster_silver,
    "MusicNote03" to R.drawable.rite_disc_moon_silver,
    "PlayCircle" to R.drawable.rite_disc_moon_silver,
    "PauseCircle" to R.drawable.rite_disc_moon_silver,
    // 思考 / 灵光
    "Idea" to R.drawable.rite_candle_silver,
    "Idea01" to R.drawable.rite_candle_silver,
    "Sparkles" to R.drawable.rite_sparkles_silver,
    "Zap" to R.drawable.rite_sparkles_silver,
    "AiMagic" to R.drawable.rite_sparkles_silver,
    "Stars" to R.drawable.rite_sparkles_silver,
    // 流转
    "Refresh01" to R.drawable.rite_swirl_line_silver,
    "Refresh03" to R.drawable.rite_swirl_line_silver,
    "Refresh" to R.drawable.rite_swirl_line_silver,
    "TransactionHistory" to R.drawable.rite_swirl_line_silver,
    "Forward01" to R.drawable.rite_ribbon_arms_silver,
    "Forward02" to R.drawable.rite_ribbon_arms_silver,
    "Share01" to R.drawable.rite_ribbon_arms_silver,
    "Share03" to R.drawable.rite_ribbon_arms_silver,
    "Share04" to R.drawable.rite_ribbon_arms_silver,
    // 标记 / 收藏
    "Favourite" to R.drawable.rite_heart_black_silver,
    "FavouriteCircle" to R.drawable.rite_heart_black_silver,
    "Bookmark01" to R.drawable.rite_heart_black_silver,
    "InLove" to R.drawable.rite_heart_black_silver,
    "Book01" to R.drawable.rite_quill_silver,
    "Book03" to R.drawable.rite_quill_silver,
    "BookOpen01" to R.drawable.rite_quill_silver,
    "Bookshelf01" to R.drawable.rite_chain_h_silver,
    // 收纳
    "Folder01" to R.drawable.rite_chain_diag_silver,
    "Folder02" to R.drawable.rite_chain_diag_silver,
    "FolderAdd" to R.drawable.rite_chain_diag_silver,
    "File01" to R.drawable.rite_key_old_silver,
    "File02" to R.drawable.rite_key_old_silver,
    "Files02" to R.drawable.rite_key_old_silver,
    "FileScript" to R.drawable.rite_key_old_silver,
    "FileZip" to R.drawable.rite_key_old_silver,
    "FileImport" to R.drawable.rite_key_old_silver,
    // 危险 / 清除
    "Delete01" to R.drawable.rite_crossbones_silver,
    "Delete02" to R.drawable.rite_crossbones_silver,
    "Cancel01" to R.drawable.rite_crossbones_silver,
    "Cancel02" to R.drawable.rite_crossbones_silver,
    "Eraser" to R.drawable.rite_crossbones_silver,
    "X" to R.drawable.rite_crossbones_silver,
    "Add01" to R.drawable.rite_ring_beads_silver,
    "PlusSign" to R.drawable.rite_ring_beads_silver,
    // 设置 / 主题
    "Settings01" to R.drawable.rite_gem_flower_silver,
    "Settings02" to R.drawable.rite_gem_flower_silver,
    "Settings03" to R.drawable.rite_gem_flower_silver,
    "Tools" to R.drawable.rite_gem_flower_silver,
    "Wrench01" to R.drawable.rite_gem_flower_silver,
    "Colors" to R.drawable.rite_gem_flower_silver,
    "Puzzle" to R.drawable.rite_box_swirl_silver,
    "Package" to R.drawable.rite_box_swirl_silver,
    "Package01" to R.drawable.rite_box_swirl_silver,
    // 交通 / 安全
    "SecurityCheck" to R.drawable.rite_laurel_silver,
    "Shield02" to R.drawable.rite_laurel_silver,
    "Alert01" to R.drawable.rite_candle_silver,
    "AlertCircle" to R.drawable.rite_candle_silver,
    // 设备 / 网络
    "SmartPhone01" to R.drawable.rite_ring_oval_silver,
    "ComputerTerminal01" to R.drawable.rite_ring_oval_silver,
    "Cpu" to R.drawable.rite_ring_oval_silver,
    "Earth" to R.drawable.rite_disc_moon_silver,
    "McpServer" to R.drawable.rite_ring_oval_silver,
    "ServerStack01" to R.drawable.rite_ring_oval_silver,
    "Database02" to R.drawable.rite_ring_oval_silver,
    // 媒体
    "Image01" to R.drawable.rite_frame_gem_oval_silver,
    "Image02" to R.drawable.rite_frame_gem_oval_silver,
    "Image03" to R.drawable.rite_frame_gem_oval_silver,
    "ImageUpload" to R.drawable.rite_frame_gem_oval_silver,
    "Camera01" to R.drawable.rite_frame_gem_oval_silver,
    "Camera02" to R.drawable.rite_frame_gem_oval_silver,
    "Video01" to R.drawable.rite_frame_baroque_silver,
    "Upload02" to R.drawable.rite_ribbon_arms_silver,
    "Download01" to R.drawable.rite_ribbon_arms_silver,
    "FloppyDisk" to R.drawable.rite_ribbon_arms_silver,
    // 其它
    "WavingHand01" to R.drawable.rite_sprig_silver,
    "Clapping01" to R.drawable.rite_sprig_silver,
    "LookTop" to R.drawable.rite_candle_silver,
    "Sun01" to R.drawable.rite_disc_moon_silver,
    "Megaphone01" to R.drawable.rite_wing_cluster_silver,
    "Rocket01" to R.drawable.rite_swirl_line_silver,
    "Pulse01" to R.drawable.rite_swirl_line_silver,
    "ChartColumn" to R.drawable.rite_chain_h_silver,
    "LanguageCircle" to R.drawable.rite_disc_moon_silver,
    "Bug01" to R.drawable.rite_crossbones_silver,
    "CursorPointer01" to R.drawable.rite_key_old_silver,
    "View" to R.drawable.rite_frame_gem_oval_silver,
    "WebDesign01" to R.drawable.rite_frame_gem_oval_silver,
    "Github" to R.drawable.rite_laurel_silver,
    "GitFork" to R.drawable.rite_chain_diag_silver,
    "Code" to R.drawable.rite_chain_h_silver,
    "Icon1stBracket" to R.drawable.rite_chain_h_silver,
    // 补全：此前遗漏的物件类图标
    "AlarmClock" to R.drawable.rite_candle_silver,
    "Clock02" to R.drawable.rite_candle_silver,
    "Time02" to R.drawable.rite_candle_silver,
    "Watch01" to R.drawable.rite_ring_oval_silver,
    "AppStore" to R.drawable.rite_box_swirl_silver,
    "Book02" to R.drawable.rite_quill_silver,
    "Book04" to R.drawable.rite_quill_silver,
    "QuillWrite01" to R.drawable.rite_quill_silver,
    "Brain01" to R.drawable.rite_gem_flower_silver,
    "Brain02" to R.drawable.rite_gem_flower_silver,
    "BubbleChatQuestion" to R.drawable.rite_quill_silver,
    "CheckList" to R.drawable.rite_chain_h_silver,
    "CheckmarkCircle01" to R.drawable.rite_ring_oval_silver,
    "Tick01" to R.drawable.rite_ring_oval_silver,
    "DatabaseRestore" to R.drawable.rite_box_swirl_silver,
    "Download04" to R.drawable.rite_ribbon_arms_silver,
    "FileAdd" to R.drawable.rite_key_old_silver,
    "FileDownload" to R.drawable.rite_key_old_silver,
    "FileEdit" to R.drawable.rite_nib_silver,
    "FileView" to R.drawable.rite_key_old_silver,
    "FingerPrint" to R.drawable.rite_ring_beads_silver,
    "Flashlight" to R.drawable.rite_candle_silver,
    "HardDrive" to R.drawable.rite_box_swirl_silver,
    "Location01" to R.drawable.rite_ring_oval_silver,
    "Lock" to R.drawable.rite_key_old_silver,
    "MagicWand01" to R.drawable.rite_sparkles_silver,
    "MessageBlocked" to R.drawable.rite_crossbones_silver,
    "MicOff01" to R.drawable.rite_wing_cluster_silver,
    "MoneyBag02" to R.drawable.rite_tag_blank_silver,
    "MusicNote01" to R.drawable.rite_disc_moon_silver,
    "Notification02" to R.drawable.rite_candle_silver,
    "Pin" to R.drawable.rite_ring_beads_silver,
    "PinOff" to R.drawable.rite_ring_oval_silver,
    "Play" to R.drawable.rite_disc_moon_silver,
    "Pause" to R.drawable.rite_disc_moon_silver,
    "Stop" to R.drawable.rite_crossbones_silver,
    "StopCircle" to R.drawable.rite_crossbones_silver,
    "Next" to R.drawable.rite_ribbon_arms_silver,
    "Previous" to R.drawable.rite_ribbon_arms_silver,
    "Shuffle" to R.drawable.rite_swirl_line_silver,
    "Repeat" to R.drawable.rite_swirl_line_silver,
    "RepeatOne01" to R.drawable.rite_swirl_line_silver,
    "Reload" to R.drawable.rite_swirl_line_silver,
    "Scan" to R.drawable.rite_frame_gem_oval_silver,
    "Setting07" to R.drawable.rite_gem_flower_silver,
    "Share05" to R.drawable.rite_ribbon_arms_silver,
    "Share08" to R.drawable.rite_ribbon_arms_silver,
    "SmartphoneWifi" to R.drawable.rite_ring_oval_silver,
    "Speaker01" to R.drawable.rite_wing_cluster_silver,
    "VolumeOff" to R.drawable.rite_wing_cluster_silver,
    "Sun02" to R.drawable.rite_disc_moon_silver,
    "Translate" to R.drawable.rite_disc_moon_silver,
    "ViewOff" to R.drawable.rite_frame_gem_oval_silver,
    "Eye" to R.drawable.rite_frame_gem_oval_silver,
    "Zip02" to R.drawable.rite_box_swirl_silver,
    "Edit03" to R.drawable.rite_nib_silver,
    "BatteryFull" to R.drawable.rite_ring_oval_silver,
    "MoreVertical" to R.drawable.rite_ring_beads_silver,
    "DragDropHorizontal" to R.drawable.rite_chain_h_silver,
    "Text" to R.drawable.rite_nib_silver,
)

/** 取 HugeIcons 生成的名字末段（形如 "Stroke.Search01" → "Search01"）。 */
private fun relicFor(imageVector: ImageVector): Int? {
    val raw = imageVector.name
    if (raw.isBlank()) return null
    val tail = raw.substringAfterLast('.').substringAfterLast('/').substringAfterLast(':')
    return RiteGlyphRelics[tail]
}

/**
 * 按当前主题包查这张图标该用哪张素材。
 *
 * 查表顺序：主题包 skin.glyphs（矢量名 -> drawable 名） → 内置映射。
 * 主题包没写就沿用内置，行为与之前完全一致。
 */
@Composable
private fun skinRelicFor(imageVector: ImageVector): Int? {
    val raw = imageVector.name
    if (raw.isBlank()) return null
    val tail = raw.substringAfterLast('.').substringAfterLast('/').substringAfterLast(':')
    val override = LocalThemeSkin.current.glyphs[tail] ?: return relicFor(imageVector)
    // 资源名由主题包 JSON 提供，反查 R.drawable 的整数 id；写错就回落内置
    return drawableByName(override) ?: relicFor(imageVector)
}

@Composable
fun RiteGlyph(
    imageVector: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = 24.dp,
) {
    val relic = skinRelicFor(imageVector)
    if (relic != null) {
        // 素材件：原样使用，不叠加渐变，也不接受调用点的 tint。
        //
        // 之前给素材套了「上亮下暗」的银渐变、又让 tint 参与上色，
        // 结果每枚素材都被二次染色：原本的灰度被抹平、轮廓发灰发脏。
        // 素材本身已经是银的，任何再上色都只会把它弄难看。
        Box(
            modifier = modifier
                .size(size)
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(relic),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.matchParentSize(),
            )
        }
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