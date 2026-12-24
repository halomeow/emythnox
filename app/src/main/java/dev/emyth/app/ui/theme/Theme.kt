/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.serialization.Serializable
import dev.emyth.app.data.datastore.DisplayMaterialMode
import dev.emyth.app.data.repository.ThemePackRepository
import dev.emyth.app.ui.components.ui.toComposeColor
import dev.emyth.app.ui.hooks.rememberAmoledDarkMode
import dev.emyth.app.ui.hooks.rememberColorMode
import dev.emyth.app.ui.hooks.rememberUserSettingsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

private val ExtendLightColors = lightExtendColors()
private val ExtendDarkColors = darkExtendColors()
val LocalExtendColors = compositionLocalOf { ExtendLightColors }

val LocalDarkMode = compositionLocalOf { false }
val LocalMaterialMode = compositionLocalOf { DisplayMaterialMode.FLAT }

private val AMOLED_DARK_BACKGROUND = Color(0xFF000000)

/**
 * 圣仪形状：全套直角 1dp。
 *
 * 弹窗、底部抽屉、卡片、扩展面板全从这里取形，压掉 Material 默认的大圆角，
 * 各处不再各自写 RoundedCornerShape。
 */
private val RiteShape = RoundedCornerShape(1.dp)

private val RiteShapes = Shapes(
    extraSmall = RiteShape,
    small = RiteShape,
    medium = RiteShape,
    large = RiteShape,
    extraLarge = RiteShape,
)

@Serializable
enum class ColorMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Composable
fun RikkahubTheme(
    content: @Composable () -> Unit
) {
    val settings by rememberUserSettingsState()

    val colorMode by rememberColorMode()
    val darkTheme = when (colorMode) {
        ColorMode.SYSTEM -> isSystemInDarkTheme()
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }
    val amoledDarkMode by rememberAmoledDarkMode()

    val colorScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            val theme = findThemeById(settings.themeId, settings.customThemes)
                ?: findPresetTheme(settings.themeId)
            theme.getColorScheme(dark = darkTheme)
        }
    }
    // 圣仪：不管选了什么预设，底色/表面/描边/文字全部锁定成冷银，只留强调色
    val riteScheme = remember(colorScheme) { withRiteBase(colorScheme) }

    val colorSchemeConverted = remember(darkTheme, amoledDarkMode, colorScheme) {
        if (darkTheme && amoledDarkMode) {
            riteScheme.copy(
                background = AMOLED_DARK_BACKGROUND,
                surface = AMOLED_DARK_BACKGROUND,
            )
        } else {
            riteScheme
        }
    }
    val extendColors = if (darkTheme) ExtendDarkColors else ExtendLightColors

    // 主题包解析：命中 → 用 pack；没选或没命中 → null，全部走 DisplaySetting 原逻辑
    // 主题包解析：命中 → 用 pack；没选或没命中 → null，全部走 DisplaySetting 原逻辑。
    //
    // 回落内置包：播种是冷启动写一次，可能被启动期其它写入冲掉。
    // 如果只查 settings.themePacks，选中内置包（如「素笺」）时会查不到，
    // 皮肤段就整段失效——列表里看得见、点了不换皮。
    val packContext = LocalContext.current.applicationContext
    val resolvedPack = remember(
        settings.themePackId,
        settings.themePacks,
        packContext,
    ) {
        ThemePackRepository.resolve(packContext, settings.themePackId, settings.themePacks)
    }

    // 颜色自定义覆盖
    val finalColorScheme = remember(
        colorSchemeConverted,
        settings.displaySetting.primaryColor,
        settings.displaySetting.globalTextColor,
        settings.themeId,
        resolvedPack,
    ) {
        var scheme = colorSchemeConverted
        fun contrastOn(color: Color): Color =
            if (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue > 0.5f) Color.Black else Color.White
        settings.displaySetting.primaryColor?.let { pc ->
            val primaryColor = pc.toComposeColor()
            val luminance = 0.299f * primaryColor.red + 0.587f * primaryColor.green + 0.114f * primaryColor.blue
            val onPrimary = if (luminance > 0.5f) Color.Black else Color.White
            scheme = scheme.copy(
                primary = primaryColor,
                onPrimary = onPrimary,
            )
        }
        settings.displaySetting.globalTextColor?.let { gtc ->
            val textColor = gtc.toComposeColor()
            scheme = scheme.copy(
                onBackground = textColor,
                onSurface = textColor,
                onSurfaceVariant = textColor,
            )
        }
        // 主题包主色覆盖：优先级最高（压在预设主题 / 自定义主色之上）
        resolvedPack?.primary?.let { pc ->
            val c = pc.toComposeColor()
            scheme = scheme.copy(primary = c, onPrimary = contrastOn(c))
        }
        resolvedPack?.secondary?.let { sc ->
            val c = sc.toComposeColor()
            scheme = scheme.copy(secondary = c, onSecondary = contrastOn(c))
        }
        resolvedPack?.tertiary?.let { tc ->
            val c = tc.toComposeColor()
            scheme = scheme.copy(tertiary = c, onTertiary = contrastOn(c))
        }
        // 圣仪：不再做整体玻璃化，冷银底必须是不透明的实色
        scheme
    }

    val resolvedMaterialMode = when (settings.displaySetting.materialMode) {
        DisplayMaterialMode.FOLLOW_THEME -> {
            if (settings.themeId == "liquid_glass") DisplayMaterialMode.GLASS else DisplayMaterialMode.FLAT
        }
        else -> settings.displaySetting.materialMode
    }

    // 主题包解析：命中 → 用 pack.tokens；没选或没命中 → 全 null，取色链回落零变化
    val resolvedTokens = remember(resolvedPack) {
        resolvedPack?.tokens ?: DefaultThemeTokens
    }

    // 皮肤段：素材 / 动效 / 形状。老包没有这一段 → 空皮肤，行为零变化
    val resolvedSkin = remember(resolvedPack) {
        resolvedPack?.skin ?: ThemeSkin()
    }

    // 更新状态栏图标颜色
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkMode provides darkTheme,
        LocalMaterialMode provides resolvedMaterialMode,
        LocalExtendColors provides extendColors,
        LocalThemeTokens provides resolvedTokens,
        LocalThemeSkin provides resolvedSkin,
        LocalContentColor provides finalColorScheme.onSurface,
        LocalOverscrollFactory provides null
    ) {
        MaterialExpressiveTheme(
            colorScheme = finalColorScheme,
            typography = RiteTypography,
            shapes = RiteShapes,
            content = content,
            motionScheme = MotionScheme.expressive()
        )
    }
}

val MaterialTheme.extendColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendColors.current