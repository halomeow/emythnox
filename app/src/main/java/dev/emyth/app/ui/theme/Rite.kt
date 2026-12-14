/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 圣仪色板：黑、灰、白、银、银蓝。
 *
 * 全 App 的底色、容器、描边、文字都从这一层出。任何页面要拿"银"就从这里拿，
 * 不再各自硬编码，避免同一套配色在不同页面偏差。
 */
object Rite {
    /** 最深底：全屏背景 */
    val Void = Color(0xFF050506)

    /** 主底：页面底 */
    val Ink = Color(0xFF0A0A0B)

    /** 抬一档的表面：列表、输入容器 */
    val Slate = Color(0xFF101011)

    /** 再抬一档：卡片、面板 */
    val Panel = Color(0xFF151517)

    /** 浮起：弹窗、对话框 */
    val Float = Color(0xFF1A1A1D)

    /** 银白：主文字、强调图标 */
    val Silver = Color(0xFFF2F2F4)

    /** 暗银：次要文字 */
    val SilverDim = Color(0xFF9C9DA2)

    /** 银线：分割线、描边 */
    val SilverLine = Color(0xFFD4D5DA)

    /** 锡：主色、状态、微光（中性银，不含蓝） */
    val SilverBlue = Color(0xFFABB0B8)

    /** 极暗的灰，用于径向光晕 */
    val SilverBlueDeep = Color(0xFF242528)

    /** 描边灰：极细边界 */
    val Outline = Color(0xFF2B2B2F)

    /** 错误色：压掉饱和度，避免整屏偏红 */
    /**
     * 危险/报错色。48 处调用点直接写 Rite.Error，所以这里留一个可覆盖的入口：
     * 设置里选了自定义色就覆盖它，没选就退回默认的暗红。
     */
    var errorOverride: Color? = null

    val Error: Color
        get() = errorOverride ?: Color(0xFFB4645F)

    /** 错误底色：暗红石板，替代 Material 的亮红 errorContainer */
    val ErrorWash = Color(0xFF2A1416)

    /** 纸：羊皮/衬纸底色，比 Panel 暖一档极淡 */
    val Parchment = Color(0xFF17171A)

    /** 蚀刻线的暗档：画在深底上的细刻痕 */
    val Etch = Color(0xFF3A3A3F)
}

/**
 * 全屏冷银配色。表面对齐 Rite 色板，主色留给用户/主题包覆盖。
 */
private fun riteBaseScheme() = darkColorScheme(
    primary = Rite.SilverBlue,
    onPrimary = Rite.Ink,
    primaryContainer = Color(0xFF232326),
    onPrimaryContainer = Rite.Silver,
    inversePrimary = Rite.SilverDim,
    secondary = Rite.SilverDim,
    onSecondary = Rite.Ink,
    secondaryContainer = Color(0xFF1D1D20),
    onSecondaryContainer = Rite.Silver,
    tertiary = Rite.SilverLine,
    onTertiary = Rite.Ink,
    tertiaryContainer = Color(0xFF18181B),
    onTertiaryContainer = Rite.SilverDim,
    background = Rite.Void,
    onBackground = Rite.Silver,
    surface = Rite.Ink,
    onSurface = Rite.Silver,
    surfaceVariant = Rite.Slate,
    onSurfaceVariant = Rite.SilverDim,
    surfaceTint = Rite.SilverBlue,
    inverseSurface = Rite.Silver,
    inverseOnSurface = Rite.Ink,
    error = Rite.Error,
    onError = Rite.Silver,
    errorContainer = Color(0xFF26161A),
    onErrorContainer = Color(0xFFD8C0C2),
    outline = Rite.Outline,
    outlineVariant = Color(0xFF232326),
    scrim = Color(0xFF000000),
    surfaceBright = Rite.Float,
    surfaceDim = Rite.Ink,
    surfaceContainerLowest = Rite.Void,
    surfaceContainerLow = Rite.Ink,
    surfaceContainer = Rite.Slate,
    surfaceContainerHigh = Rite.Panel,
    surfaceContainerHighest = Rite.Float,
)

/**
 * 把任意配色方案压回圣仪底色：
 * 背景/表面/描边/文字全部锁定成冷银，只保留调用方给的强调色（primary/secondary/tertiary）。
 */
fun withRiteBase(scheme: androidx.compose.material3.ColorScheme) =
    riteBaseScheme().copy(
        primary = scheme.primary,
        onPrimary = riteBaseScheme().onPrimary,
        secondary = scheme.secondary,
        tertiary = scheme.tertiary,
    )

/** 圣仪本体配色（不叠加用户主色时用这个） */
val RiteScheme = riteBaseScheme()

/**
 * 全局衬线字体：所有文字默认 FontFamily.Serif，字号整体收一档。
 *
 * 只改 Typography，不改任何页面的 Text 调用点——MaterialTheme.typography 是唯一来源，
 * 于是全 App 的正文、标题、按钮、列表项同时换成衬线体。
 */
val RiteTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Serif, fontSize = 46.sp, lineHeight = 54.sp),
        displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Serif, fontSize = 38.sp, lineHeight = 46.sp),
        displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Serif, fontSize = 32.sp, lineHeight = 40.sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Serif, fontSize = 28.sp, lineHeight = 36.sp),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 32.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif, fontSize = 21.sp, lineHeight = 28.sp),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontSize = 19.sp, lineHeight = 26.sp),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Serif, fontSize = 15.sp, lineHeight = 23.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.Serif, fontSize = 13.5.sp, lineHeight = 21.sp),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.Serif, fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Serif, fontSize = 12.5.sp),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Serif, fontSize = 11.5.sp),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Serif, fontSize = 10.5.sp),
    )
}

/** 便捷：轻字重银字，用于说明、占位、次级标签 */
/* ---------------------------------------------------------------------------
 * 控件取色
 *
 * Material 的每个控件都自带一套默认色（蓝紫容器、大圆角、蓝描边）。全站的
 * 文本域、开关、按钮、芯片、分段、滑杆统一从这里取色：底透明、描边压到极淡、
 * 选中态用银不用蓝。调用点只多一个 colors 实参，语法不变。
 * ------------------------------------------------------------------------- */

object RiteCtl {

    /** 填充式文本域：无指示线，极淡底 */
    @Composable
    fun field() = TextFieldDefaults.colors(
        focusedContainerColor = Rite.Slate.copy(alpha = 0.55f),
        unfocusedContainerColor = Rite.Slate.copy(alpha = 0.38f),
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        focusedTextColor = Rite.Silver,
        unfocusedTextColor = Rite.Silver.copy(alpha = 0.86f),
        focusedPlaceholderColor = Rite.SilverDim.copy(alpha = 0.34f),
        unfocusedPlaceholderColor = Rite.SilverDim.copy(alpha = 0.30f),
        focusedLabelColor = Rite.SilverDim,
        unfocusedLabelColor = Rite.SilverDim.copy(alpha = 0.52f),
        cursorColor = Rite.SilverLine,
        errorCursorColor = Rite.Error,
    )

    /** 描边式文本域：去掉四边框，只留极淡底与光标 */
    @Composable
    fun outlined() = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedBorderColor = Rite.SilverLine.copy(alpha = 0.18f),
        unfocusedBorderColor = Rite.Outline.copy(alpha = 0.55f),
        disabledBorderColor = Color.Transparent,
        focusedTextColor = Rite.Silver,
        unfocusedTextColor = Rite.Silver.copy(alpha = 0.88f),
        focusedPlaceholderColor = Rite.SilverDim.copy(alpha = 0.32f),
        unfocusedPlaceholderColor = Rite.SilverDim.copy(alpha = 0.28f),
        focusedLabelColor = Rite.SilverDim,
        unfocusedLabelColor = Rite.SilverDim.copy(alpha = 0.50f),
        cursorColor = Rite.SilverLine,
    )

    /** 开关：闭合是空心银线，打开是实心银条 */
    @Composable
    fun switch() = SwitchDefaults.colors(
        checkedThumbColor = Rite.Void,
        checkedTrackColor = Rite.Silver,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Rite.SilverDim.copy(alpha = 0.78f),
        uncheckedTrackColor = Color.Transparent,
        uncheckedBorderColor = Rite.Outline,
        disabledCheckedThumbColor = Rite.SilverDim,
        disabledCheckedTrackColor = Rite.Etch,
        disabledUncheckedThumbColor = Rite.Etch,
        disabledUncheckedTrackColor = Color.Transparent,
        disabledUncheckedBorderColor = Rite.Outline,
    )

    @Composable
    fun checkbox() = CheckboxDefaults.colors(
        checkedColor = Rite.Silver,
        checkmarkColor = Rite.Void,
        uncheckedColor = Rite.Outline,
        disabledCheckedColor = Rite.Etch,
        disabledUncheckedColor = Rite.Outline,
    )

    /** 芯片：直角银线标签，选中只是提亮 */
    /** 单选：同 checkbox，选中是实心银点压黑心 */
    @Composable
    fun radio() = androidx.compose.material3.RadioButtonDefaults.colors(
        selectedColor = Rite.Silver,
        unselectedColor = Rite.Outline,
        disabledSelectedColor = Rite.Etch,
        disabledUnselectedColor = Rite.Outline,
    )

    @Composable
    fun chip() = FilterChipDefaults.filterChipColors(
        containerColor = Color.Transparent,
        labelColor = Rite.SilverDim.copy(alpha = 0.72f),
        selectedContainerColor = Rite.Silver.copy(alpha = 0.10f),
        selectedLabelColor = Rite.Silver,
        iconColor = Rite.SilverDim.copy(alpha = 0.60f),
        selectedLeadingIconColor = Rite.Silver,
    )

    @Composable
    fun segmented() = SegmentedButtonDefaults.colors(
        activeContainerColor = Rite.Silver.copy(alpha = 0.10f),
        activeContentColor = Rite.Silver,
        activeBorderColor = Rite.SilverLine.copy(alpha = 0.38f),
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = Rite.SilverDim.copy(alpha = 0.66f),
        inactiveBorderColor = Rite.Outline,
    )

    @Composable
    fun slider() = SliderDefaults.colors(
        thumbColor = Rite.Silver,
        activeTrackColor = Rite.SilverLine.copy(alpha = 0.62f),
        inactiveTrackColor = Rite.Outline,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
    )
}

/* ---------------------------------------------------------------------------
 * 浮层形状与遮罩
 *
 * 所有弹窗/抽屉都从这两个常量取形：直角 1dp，四边不描边（描边交给内容层），
 * 遮罩压到 0.78 的墨色，让底下的页面退成一幅被灯照着的画。
 * ------------------------------------------------------------------------- */

val RitePanelShape = RoundedCornerShape(1.dp)
val RiteSheetShape = RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp)
val RiteScrim = Color(0xC7060607)

val RiteCaptionStyle = androidx.compose.ui.text.TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    letterSpacing = 2.sp,
    color = Rite.SilverDim,
)

/** 便捷：银线渐变，用作竖向/横向分隔线 */
@Composable
@ReadOnlyComposable
fun silverVerticalBrush(alpha: Float = 0.35f) = androidx.compose.ui.graphics.Brush.verticalGradient(
    listOf(Color.Transparent, Rite.SilverLine.copy(alpha = alpha), Color.Transparent)
)
