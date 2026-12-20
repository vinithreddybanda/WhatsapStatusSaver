// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiTheme

/**
 * 按钮样式：MD3E 的四种，加上 iOS 26 的两种玻璃。
 * 样式说了算（和 iOS 26 一样）：[Filled] / [Tonal] / [Outlined] / [Text] 永远是纯色，主题开不开玻璃都不变。
 * 要玻璃就写玻璃样式：[ProminentGlass] / [Glass] 是 iOS 的 prominentGlass / glass。
 * 主题的控件没有玻璃（[ui.feice.mochi.theme.MochiMaterials.controlGlass] 为 null）时，[ProminentGlass] 按 [Filled] 画、[Glass] 按 [Tonal] 画
 */
public enum class MochiButtonStyle {
    Filled,
    Tonal,
    Outlined,
    Text,
    Glass,
    ProminentGlass,
    ;

    /** 是玻璃样式之一 */
    public val isGlass: Boolean get() = this == Glass || this == ProminentGlass

    /** 玻璃样式没有玻璃可画时退回的纯色样式；纯色样式就是自己 */
    public val solid: MochiButtonStyle get() = when (this) {
        ProminentGlass -> Filled
        Glass -> Tonal
        else -> this
    }
}

/**
 * 按钮配色。
 * @param pressedContainer 按下时叠在底色上的颜色（描边 / 文字按钮没有底色，靠它显出按压）
 * @param glow 按压高光的颜色（alpha 是最大亮度）
 */
@Immutable
public data class MochiButtonColors(
    val container: Color,
    val content: Color,
    val outline: Color,
    val pressedContainer: Color,
    val glow: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
)

/**
 * 按钮的手感。
 * @param pressScale 按下时放大到多少
 * @param follow 跟手偏移的上限（按下后手指在按钮里移动，按钮朝那边偏一点并略微拉长）
 * @param cancelSlop 手指拖出按钮多远后松手不算点击（iOS 的「拖出去取消」）
 */
@Immutable
public data class MochiButtonBehavior(
    val pressScale: Float = 1.08f,
    val follow: Dp = 4.dp,
    val cancelSlop: Dp = 48.dp,
    /** 按下放大时每边最多长出多少（宽按钮按比例放大会大得很明显、撑出卡片）；Unspecified = 不限 */
    val maxGrow: Dp = 6.dp,
    /**
     * 按钮组里和谁融在一起：同一个 fuseGroup 的按钮之间才连融球颈。null = 自动按「底色 + 文字颜色」判断，
     * 一样的才算同一种（「取消」和「删除」、色调和填充这种意思相反 / 样式不同的按钮不融）
     */
    val fuseGroup: Any? = null,
    /**
     * 设为 true 时，手指移过触摸阈值就取消点击。默认 false 时，父级未接管拖动就允许拖出再拖回。
     * 两种情况下父级都可以接管滚动，接管后按钮立即释放形变。
     */
    val yieldToScroll: Boolean = false,
)

/**
 * 按钮组里「按下的按钮和旁边的按钮融在一起」的参数。
 * @param fuseRadius 融球颈的最大半径，0 = 不融
 * @param reach 两个按钮间距小于它时才连上（按下放大后间距会变小）
 * @param attraction 旁边的按钮朝按下的那个最多靠过去多远
 */
@Immutable
public data class MochiButtonGroupBehavior(
    val fuseRadius: Dp = 20.dp,
    val reach: Dp = 20.dp,
    val attraction: Dp = 3.dp,
    /** true = 不管是不是同一种按钮都融在一起（旧行为）；默认只有同一种才融，不同种的邻居只往按下的那个靠一点 */
    val fuseAcrossKinds: Boolean = false,
)

/** 文字按钮、图标按钮和按钮组共用的尺寸、配色与交互参数。 */
public object MochiButtonDefaults {
    /** 文字按钮的内边距（默认水平 24dp，受限窄容器内对称让步至最低 12dp） */
    public val ContentPadding: PaddingValues = PaddingValues(
        horizontal = ButtonHorizontalPadding,
        vertical = ButtonVerticalPadding,
    )

    /** 按钮高度 */
    public val Height: Dp = 48.dp

    /** 顶栏按钮（返回、文字按钮、图标按钮）的高度：44dp，和 iOS 的导航栏按钮一样 */
    public val BarItemSize: Dp = 44.dp

    /** 顶栏左右的边距：按钮外边和下面卡片的外边对齐 */
    public val BarHorizontalPadding: Dp = 16.dp

    /** 顶栏文字按钮的内边距 */
    public val BarContentPadding: PaddingValues = PaddingValues(horizontal = 16.dp)

    /** 顶栏按钮的配色：浅灰底 + 正文色（返回、文字、图标按钮共用，摆在一起才协调） */
    @Composable
    public fun barColors(): MochiButtonColors {
        val cs = MochiTheme.colorScheme
        return remember(cs) {
            // 和分组样式的卡片同色（浅色下是白的）：浮在灰底上看得清，像 iOS 26 顶栏的圆按钮
            // 毛玻璃、渐变模糊、半透明渐隐顶栏上也是不透明的实色，不透出身后的内容
            val container = if (cs.isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest
            MochiButtonColors(
                container = container,
                content = cs.onSurface,
                outline = Color.Transparent,
                pressedContainer = Color.Transparent,
                glow = Color.White.copy(alpha = if (cs.isDark) 0.16f else 0.3f),
                // 禁用时底色不变、只把图标文字变淡（iOS 栏按钮的做法）：和同一排可用的按钮、搜索框还是同一种底
                disabledContainer = container,
                disabledContent = cs.onSurface.copy(alpha = 0.38f),
            )
        }
    }

    /** 紧凑辅助纯图标按钮尺寸（36dp，外部点击热区仍自动外扩至至少 44dp） */
    public val IconSizeSmall: Dp = 36.dp

    /** 常规纯图标按钮默认尺寸（48dp） */
    public val IconSize: Dp = 48.dp

    /** 悬浮主操作圆形按钮（[MochiFloatingActionButton]）默认尺寸（56dp） */
    public val FloatingActionSize: Dp = 56.dp

    /** 页面单一主操作大圆纯图标按钮尺寸（64dp） */
    public val IconSizeLarge: Dp = 64.dp

    /** 全屏媒体、录音或快门舞台主操作超大圆按钮尺寸（72dp） */
    public val IconSizeHero: Dp = 72.dp

    /** 与 [IconSizeSmall] 匹配的推荐内部图标尺寸（18dp） */
    public val IconGlyphSmall: Dp = 18.dp

    /** 与 [IconSize] 匹配的推荐内部图标尺寸（22dp） */
    public val IconGlyphMedium: Dp = 22.dp

    /** 与 [FloatingActionSize] 匹配的推荐内部图标尺寸（24dp） */
    public val IconGlyphFloating: Dp = 24.dp

    /** 与 [IconSizeLarge] 匹配的推荐内部图标尺寸（28dp） */
    public val IconGlyphLarge: Dp = 28.dp

    /** 与 [IconSizeHero] 匹配的推荐内部图标尺寸（32dp） */
    public val IconGlyphHero: Dp = 32.dp

    /** 按 [style] 和当前主题选取配色。玻璃面板中的色调按钮会降低底色不透明度。 */
    @Composable
    public fun colors(style: MochiButtonStyle = MochiButtonStyle.Filled): MochiButtonColors {
        val cs = MochiTheme.colorScheme
        val glowA = if (cs.isDark) 0.16f else 0.3f
        // 玻璃面板里的色调按钮底色半透明，透出面板的玻璃（实色块压在玻璃上很突兀）
        val sheetGlass = ui.feice.mochi.theme.LocalMochiSheetGlass.current
        return remember(style, cs, sheetGlass) {
            when (style) {
                MochiButtonStyle.Filled, MochiButtonStyle.ProminentGlass -> MochiButtonColors(
                    container = cs.primary,
                    content = cs.onPrimary,
                    outline = Color.Transparent,
                    pressedContainer = Color.Transparent,
                    glow = Color.White.copy(alpha = if (cs.isDark) 0.22f else 0.24f),
                    disabledContainer = cs.onSurface.copy(alpha = 0.12f),
                    disabledContent = cs.onSurface.copy(alpha = 0.38f),
                )

                MochiButtonStyle.Tonal, MochiButtonStyle.Glass -> MochiButtonColors(
                    container = if (sheetGlass) cs.secondaryContainer.copy(alpha = SheetGlassContainerAlpha) else cs.secondaryContainer,
                    content = cs.onSecondaryContainer,
                    outline = Color.Transparent,
                    pressedContainer = Color.Transparent,
                    glow = Color.White.copy(alpha = glowA),
                    disabledContainer = cs.onSurface.copy(alpha = 0.12f),
                    disabledContent = cs.onSurface.copy(alpha = 0.38f),
                )

                MochiButtonStyle.Outlined -> MochiButtonColors(
                    container = Color.Transparent,
                    content = cs.primary,
                    outline = cs.outlineVariant,
                    pressedContainer = cs.primary.copy(alpha = 0.10f),
                    glow = cs.primary.copy(alpha = 0.18f),
                    disabledContainer = Color.Transparent,
                    disabledContent = cs.onSurface.copy(alpha = 0.38f),
                )

                MochiButtonStyle.Text -> MochiButtonColors(
                    container = Color.Transparent,
                    content = cs.primary,
                    outline = Color.Transparent,
                    pressedContainer = cs.primary.copy(alpha = 0.10f),
                    glow = cs.primary.copy(alpha = 0.18f),
                    disabledContainer = Color.Transparent,
                    disabledContent = cs.onSurface.copy(alpha = 0.38f),
                )
            }
        }
    }

    /** 设置按压形变、拖出取消范围和按钮分组。可滚动容器内可开启 [yieldToScroll]。 */
    public fun behavior(
        pressScale: Float = 1.08f,
        follow: Dp = 4.dp,
        cancelSlop: Dp = 48.dp,
        maxGrow: Dp = 6.dp,
        fuseGroup: Any? = null,
        yieldToScroll: Boolean = false,
    ): MochiButtonBehavior = MochiButtonBehavior(pressScale, follow, cancelSlop, maxGrow, fuseGroup, yieldToScroll)

    /**
     * 大圆主操作按钮的按压手感预设：放宽 [maxGrow] 上限（8dp）与 [follow] 跟手位移（5dp），
     * 保持 56–72dp 正圆按压膨胀与跟手拉伸比例自然。
     */
    public fun heroBehavior(
        pressScale: Float = 1.08f,
        follow: Dp = 5.dp,
        cancelSlop: Dp = 56.dp,
        maxGrow: Dp = 8.dp,
        fuseGroup: Any? = null,
        yieldToScroll: Boolean = false,
    ): MochiButtonBehavior = MochiButtonBehavior(pressScale, follow, cancelSlop, maxGrow, fuseGroup, yieldToScroll)

    /** 设置相邻按钮的融合距离和吸引幅度，默认仅在同组内融合。 */
    public fun groupBehavior(
        fuseRadius: Dp = 20.dp,
        reach: Dp = 20.dp,
        attraction: Dp = 3.dp,
        fuseAcrossKinds: Boolean = false,
    ): MochiButtonGroupBehavior = MochiButtonGroupBehavior(fuseRadius, reach, attraction, fuseAcrossKinds)
}

/** 玻璃面板里色调按钮、卡片底色的不透明度 */
internal const val SheetGlassContainerAlpha: Float = 0.5f

/** 文字按钮默认水平内边距、窄容器对称让步下限与垂直内边距 */
internal val ButtonHorizontalPadding: Dp = 24.dp
internal val ButtonMinHorizontalPadding: Dp = 12.dp
internal val ButtonVerticalPadding: Dp = 12.dp

/** 按钮内单行文字默认最小字号缩放比例 */
internal const val ButtonTextMinFontScale: Float = 0.80f
