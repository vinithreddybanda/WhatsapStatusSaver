// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // LocalMochiSheetGlass：面板告诉页面底色要透明，主题级

package ui.feice.mochi.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 各组件共用的几个数值，统一在这里，免得每个组件各写一个差不多的数 */
public object MochiDefaults {
    /** 可用宽度达到 600dp 时，标签骨架默认改用侧栏。 */
    public val MediumWidth: Dp = 600.dp

    /** 可用宽度达到 840dp 时，列表和详情默认并排。 */
    public val ExpandedWidth: Dp = 840.dp

    /** 标题骨架的正文宽度上限，包含两侧页边距。可用 [LocalMochiContentMaxWidth] 覆盖。 */
    public val ContentMaxWidth: Dp = 640.dp

    /** 按容器扣除安全区后的 [width] 分档。 */
    public fun widthClass(width: Dp): MochiWidthClass = when {
        width >= ExpandedWidth -> MochiWidthClass.Expanded
        width >= MediumWidth -> MochiWidthClass.Medium
        else -> MochiWidthClass.Compact
    }

    /** 窗口扣除左右安全区后的宽度。嵌套布局可将自己的可用宽度传给 [widthClass]。 */
    @Composable
    public fun availableWidth(): Dp = safeWindowWidth()

    /** 当前窗口的可用宽度分档。 */
    @Composable
    public fun widthClass(): MochiWidthClass = widthClass(availableWidth())

    /** 窗口高度不足 480dp 时收起大标题。软键盘的弹出不会单独触发折叠。 */
    @Composable
    public fun isCompactHeight(): Boolean = compactWindowHeight()

    /** 页面正文左右对齐基准线（16dp，与顶栏按钮外缘及列表卡片外缘共线） */
    public val PageHorizontalPadding: Dp = 16.dp

    /** 页面相邻区块之间的标准纵向间距（28dp） */
    public val SectionSpacing: Dp = 28.dp

    /** 无卡片主操作舞台与周边区块的宽松呼吸间距（36dp） */
    public val StageSpacing: Dp = 36.dp

    /** Switch/slider knob color; the default Mochi appearance keeps its white knob. */
    @Composable
    @ReadOnlyComposable
    public fun controlThumb(): Color = LocalMochiControlPalette.current?.thumb ?: Color.White

    /** A thin slider track needs a separate knob color from a full-height switch track. */
    @Composable
    @ReadOnlyComposable
    public fun sliderThumb(): Color = LocalMochiControlPalette.current?.sliderThumb ?: Color.White

    /** Switch/slider inactive track, optionally supplied by an appearance preset. */
    @Composable
    @ReadOnlyComposable
    public fun controlTrack(): Color = LocalMochiControlPalette.current?.inactiveTrack?.takeIf { it != Color.Unspecified } ?: fill()

    /** Switch on-track: the primary color unless an appearance preset supplies its own. */
    @Composable
    @ReadOnlyComposable
    public fun switchTrack(): Color =
        LocalMochiControlPalette.current?.switchTrack?.takeIf { it != Color.Unspecified } ?: MochiTheme.colorScheme.primary

    /** 栏、菜单与回应条共用的选中指示底色，统一读取主题 [MochiColorScheme.secondaryContainer]。 */
    @Composable
    @ReadOnlyComposable
    public fun selectedIndicator(): Color = MochiTheme.colorScheme.secondaryContainer

    /**
     * 栏、菜单与回应条共用的选中项前景色：优先读取控件色板 [MochiControlPalette.tabSelected]（如 Nothing 红色指示），
     * 否则在玻璃表面上使用 [MochiColorScheme.primary]，纯色表面上使用 [MochiColorScheme.onSecondaryContainer]。
     */
    @Composable
    @ReadOnlyComposable
    public fun selectedContent(glass: Boolean = false): Color = LocalMochiControlPalette.current?.tabSelected?.takeIf { it.isSpecified }
        ?: MochiTheme.colorScheme.run { if (glass) primary else onSecondaryContainer }

    /** 禁用状态的透明度（文字、图标、控件统一用它） */
    public const val DisabledAlpha: Float = 0.4f

    /** 弹出层（对话框、长按预览、底部面板）后面压暗背景的颜色：浅色 30%，深色 50% */
    @Composable
    @ReadOnlyComposable
    public fun scrim(): Color = Color.Black.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.5f else 0.3f)

    /**
     * 分组样式（inset grouped）的页面画布底色：浅色是一层浅灰配白卡片；
     * 深色默认取 MD3 画布色 [MochiColorScheme.background]（开启纯黑深色时为 `#000000`），卡片与浮层逐档变亮。
     */
    @Composable
    @ReadOnlyComposable
    public fun groupedBackground(): Color = MochiTheme.colorScheme.run {
        if (LocalMochiSheetGlass.current) {
            Color.Transparent
        } else if (LocalMochiElevated.current) {
            if (isDark) surfaceContainerLow else surfaceContainer
        } else {
            if (isDark) background else surfaceContainer
        }
    }

    /**
     * 底部面板的底色：浮起一层的分组底色（iOS 面板里的 systemGroupedBackground，elevated），上面的白 / 亮一档卡片才分得出来。
     * 在玻璃面板里面读是透明的（[groupedBackground] 也是）：底色由面板自己画（半屏是玻璃，拉到全屏变成这个颜色），
     * 页面照常用它当底色就行，不用按玻璃开关分支
     */
    @Composable
    @ReadOnlyComposable
    public fun sheetBackground(): Color = MochiTheme.colorScheme.run {
        if (LocalMochiSheetGlass.current) {
            Color.Transparent
        } else if (isDark) {
            surfaceContainerLow
        } else {
            surfaceContainer
        }
    }

    /**
     * 控件底槽的填充色（iOS 的 system fill）：关着的开关、滑块没走到的那段、分段选择器的底槽。
     * 用半透明的前景色，所以放在白卡片上、灰底上都看得清（实色的 surfaceContainerHighest 在白卡片上几乎看不见）。
     * 外观预设可以用 [MochiControlPalette.fill] 换成自己的（iOS 外观用系统的 tertiarySystemFill）
     */
    @Composable
    @ReadOnlyComposable
    public fun fill(): Color = LocalMochiControlPalette.current?.fill?.takeIf { it != Color.Unspecified }
        ?: MochiTheme.colorScheme.onSurface.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.24f else 0.12f)

    /** 分组样式里卡片的底色（和 [groupedBackground] 配对） */
    @Composable
    @ReadOnlyComposable
    public fun groupedContainer(): Color = MochiTheme.colorScheme.run {
        if (LocalMochiSheetGlass.current) {
            // 玻璃面板里卡片半透明，透出面板的玻璃
            (if (isDark) surfaceContainerHigh else surfaceContainerLowest).copy(alpha = if (isDark) 0.45f else 0.55f)
        } else if (isDark) {
            if (LocalMochiElevated.current) surfaceContainerHigh else surfaceContainer
        } else {
            surfaceContainerLowest
        }
    }
}

/**
 * 这一层是不是浮起的表面（iOS 的 userInterfaceLevel = elevated）。[ui.feice.mochi.basic.MochiSheet] 里面是 true：
 * 深色下面板本身亮一档，[MochiDefaults.groupedBackground] / [MochiDefaults.groupedContainer] 跟着换成 elevated 那一套，
 * 卡片仍然比面板亮一档，不会和面板融成一片
 */
public val LocalMochiElevated: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/** 在玻璃面板里面（[ui.feice.mochi.basic.MochiSheet]）：页面底色读出来是透明的，见 [MochiDefaults.sheetBackground] */
internal val LocalMochiSheetGlass: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }
