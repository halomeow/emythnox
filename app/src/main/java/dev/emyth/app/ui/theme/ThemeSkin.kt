/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.serialization.Serializable

/**
 * 主题包的「皮肤」段：换一整套外观，交互与功能一点不动。
 *
 * 现有 ThemePack 只管颜色（primary / secondary / tertiary / tokens），
 * 换主题等于换色。但一套皮肤还包括：图标用哪张素材、卡片用哪种相框、
 * 呼吸多快、要不要扫光、分割线是银线还是花边、圆角是 1dp 还是 12dp。
 *
 * 这些都写进 skin 段，主题包就能整套装扮，而不只是换色。
 *
 * 兼容性：所有字段都有默认值，老主题包不带 skin 时行为与现在逐像素一致。
 */
@Serializable
data class ThemeSkin(
    /**
     * 图标覆盖：HugeIcons 矢量名 → drawable 资源名（不含扩展名）。
     *
     * 例："Search01" -> "ink_search"。查表优先于内置映射，
     * 所以换主题时整套图标会一起换，调用点一行都不用改。
     */
    val glyphs: Map<String, String> = emptyMap(),

    /** 结构性素材槽位。 */
    val frames: ThemeFrames = ThemeFrames(),

    /** 动效参数。 */
    val motion: ThemeMotion = ThemeMotion(),

    /** 形状语法。 */
    val shape: ThemeShape = ThemeShape(),
)

/**
 * 结构性素材槽位。
 *
 * 值是 drawable 资源名（不含扩展名），例如 "rite_frame_ornate"。
 * 留 null 表示沿用当前内置选择。
 */
@Serializable
data class ThemeFrames(
    /** 墨章垫纸（黑墨件下那张浅纸）。 */
    val sealPaper: String? = null,
    /** 分区标题旁的墨章。 */
    val sectionSeal: String? = null,
    /** 空态记号。 */
    val emptySeal: String? = null,
    /** 收藏卡片的相框。 */
    val favoriteFrame: String? = null,
    /** 分区之间的花边分隔。 */
    val divider: String? = null,
    /** 加载 / 思考中的呼吸记号。 */
    val thinking: String? = null,
    /** 音乐盒唱片的盘缘刻度环。 */
    val discEdge: String? = null,
    /** 通话页的银盘。 */
    val voiceDisc: String? = null,
    /** 空态中央的那件东西。 */
    val emptyMark: String? = null,
    /** 主页的吊牌。 */
    val homeCharm: String? = null,
    /** 收藏册贴纸底下的题签纸。 */
    val labelPaper: String? = null,
)

/**
 * 动效参数。
 *
 * 全部为可空：null 表示沿用内置节奏。
 */
@Serializable
data class ThemeMotion(
    /** 呼吸记号的明暗周期（毫秒），内置 5200。 */
    val breathPeriodMs: Int? = null,
    /** 呼吸幅度，内置 0.10。 */
    val breathSwing: Float? = null,
    /** 3D 倾斜：是否开启。 */
    val tiltEnabled: Boolean? = null,
    /** 3D 倾斜角度（度），内置 8。 */
    val tiltDegrees: Float? = null,
    /** 视差强度 0..1，内置 0（关）。前景层相对底层的位移比例。 */
    val parallax: Float? = null,
)

/**
 * 形状语法。
 */
@Serializable
data class ThemeShape(
    /** 圆角（dp），内置 1（近乎直角）。 */
    val cornerRadiusDp: Float? = null,
    /** 发丝线粗细（dp），内置 0.8。 */
    val hairlineWidthDp: Float? = null,
    /** 分割方式：line（银线）/ lace（花边）/ beads（珠点），内置 line。 */
    val dividerStyle: String? = null,
)

/**
 * 当前生效的皮肤（主题包 skin 段）。
 *
 * 没选主题包 / 主题包不带 skin 时是空皮肤，所有取值都回落内置。
 */
val LocalThemeSkin = compositionLocalOf { ThemeSkin() }

/**
 * 按 drawable 资源名取一张图。
 *
 * 主题包用字符串指定素材（方便 JSON 里写），组件用名字查。
 * 名字写错、图不存在就返回 null，调用点回落内置素材，不崩。
 */
fun drawableByName(name: String?): Int? {
    if (name.isNullOrBlank()) return null
    val clean = name.substringAfterLast('/')
    drawableIdCache[clean]?.let { return it }
    val id = runCatching {
        val res = Class.forName("dev.emyth.app.R\$drawable")
        res.getField(clean).getInt(null)
    }.getOrNull() ?: return null
    drawableIdCache[clean] = id
    return id
}

/** drawable 名 -> id 的缓存。主题包 JSON 里的资源名只在装载时查一次。 */
private val drawableIdCache = HashMap<String, Int>()

/**
 * 取一件结构性素材：主题包指定了就用主题包的，没写用调用点的默认值。
 *
 * 槽位名固定几个：sealPaper / sectionSeal / emptySeal / favoriteFrame / divider / thinking
 */
@Composable
fun themeFrame(slot: String, default: Int): Int {
    val frames = LocalThemeSkin.current.frames
    val name = when (slot) {
        "sealPaper" -> frames.sealPaper
        "sectionSeal" -> frames.sectionSeal
        "emptySeal" -> frames.emptySeal
        "favoriteFrame" -> frames.favoriteFrame
        "divider" -> frames.divider
        "thinking" -> frames.thinking
        else -> null
    }
    return drawableByName(name) ?: default
}

/**
 * 取一件「通用」素材：主题包指定了就用主题包的，没写用调用点的默认值。
 *
 * 与 themeFrame 同源，但槽位名不固定——给那些不属于固定语法层、
 * 只是「这一页想用哪张图」的地方用（例如收藏册题签的底纸）。
 */
@Composable
fun themeArt(slot: String, default: Int): Int {
    val skin = LocalThemeSkin.current
    val name = when (slot) {
        "discEdge" -> skin.frames.discEdge
        "voiceDisc" -> skin.frames.voiceDisc
        "emptyMark" -> skin.frames.emptyMark
        "homeCharm" -> skin.frames.homeCharm
        "labelPaper" -> skin.frames.labelPaper
        else -> null
    }
    return drawableByName(name) ?: default
}
