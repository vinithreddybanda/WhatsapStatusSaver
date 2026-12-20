// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package ui.feice.mochi.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import ui.feice.mochi.basic.LocalMochiHostControls
import ui.feice.mochi.basic.MochiHostControls
import ui.feice.mochi.effect.glow.mochiPressIndication

/**
 * 组件库主题：MD3 Expressive 的配色 / 字阶 / 形状 / 动效。
 * 深色模式默认采用 MD3 表面色调层级；[pureBlackDark]（默认跟随 `controller.pureBlackDark`）为 true 时将深色画布与分组背景切换为纯黑。
 */
@Composable
public fun MochiTheme(
    controller: ThemeController = remember { ThemeController() },
    textStyles: MochiTextStyles = defaultTextStyles(),
    shapes: MochiShapes = defaultShapes(),
    motionScheme: MochiMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    pureBlackDark: Boolean = controller.pureBlackDark,
    materials: MochiMaterials = LocalMochiMaterials.current,
    shadows: MochiShadows = LocalMochiShadows.current,
    content: @Composable () -> Unit,
) {
    MochiTheme(
        colors = animateMochiColorScheme(controller.currentColorScheme().withPureBlackDark(pureBlackDark)),
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        systemBarAppearance = systemBarAppearance,
        pureBlackDark = false,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

@Deprecated("Binary compatibility bridge", level = DeprecationLevel.HIDDEN)
@Composable
public fun MochiTheme(
    controller: ThemeController = remember { ThemeController() },
    textStyles: MochiTextStyles = defaultTextStyles(),
    shapes: MochiShapes = defaultShapes(),
    motionScheme: MochiMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    materials: MochiMaterials = LocalMochiMaterials.current,
    shadows: MochiShadows = LocalMochiShadows.current,
    content: @Composable () -> Unit,
) {
    MochiTheme(
        controller = controller,
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        systemBarAppearance = systemBarAppearance,
        pureBlackDark = controller.pureBlackDark,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

/** 配色平滑过渡。 */
@Composable
public fun animateMochiColorScheme(target: MochiColorScheme, animate: Boolean = true): MochiColorScheme {
    val state = remember { SchemeTransition(target) }
    LaunchedEffect(target, animate) {
        if (target == state.to && (!animate || !state.progress.isRunning)) return@LaunchedEffect
        if (!animate) {
            state.from = target
            state.to = target
            state.progress.snapTo(1f)
            return@LaunchedEffect
        }
        state.from = state.current()
        state.to = target
        state.progress.snapTo(0f)
        state.progress.animateTo(1f, tween(ColorTransitionMillis, easing = FastOutSlowInEasing))
    }
    return if (animate) state.current() else target
}

@Stable
private class SchemeTransition(initial: MochiColorScheme) {
    var from by mutableStateOf(initial)
    var to by mutableStateOf(initial)
    val progress = Animatable(1f)
    private val interpolator = ColorSchemeInterpolator()

    fun current(): MochiColorScheme = interpolator.at(from, to, progress.value)
}

private const val ColorTransitionMillis = 420

/** 直接传入配色的 [MochiTheme] 重载；[pureBlackDark] 为 true 时在深色下将画布与分组背景切换为纯黑，容器与浮层保留层级。 */
@Composable
public fun MochiTheme(
    colors: MochiColorScheme,
    textStyles: MochiTextStyles = defaultTextStyles(),
    shapes: MochiShapes = defaultShapes(),
    motionScheme: MochiMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    pureBlackDark: Boolean = false,
    materials: MochiMaterials = LocalMochiMaterials.current,
    shadows: MochiShadows = LocalMochiShadows.current,
    content: @Composable () -> Unit,
) {
    val resolvedColors = if (pureBlackDark) colors.withPureBlackDark(true) else colors
    MochiWideGamutWindowEffect()
    MochiGraphicsWindowEffect()
    if (systemBarAppearance) MochiSystemBarsEffect(resolvedColors.isDark)
    MochiHostTheme(
        colors = resolvedColors,
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

@Deprecated("Binary compatibility bridge", level = DeprecationLevel.HIDDEN)
@Composable
public fun MochiTheme(
    colors: MochiColorScheme,
    textStyles: MochiTextStyles = defaultTextStyles(),
    shapes: MochiShapes = defaultShapes(),
    motionScheme: MochiMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    materials: MochiMaterials = LocalMochiMaterials.current,
    shadows: MochiShadows = LocalMochiShadows.current,
    content: @Composable () -> Unit,
) {
    MochiTheme(
        colors = colors,
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        systemBarAppearance = systemBarAppearance,
        pureBlackDark = false,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

/**
 * 给已有宿主的一段内容提供 Mochi 主题。窗口、系统栏、导航和滚动由宿主管理。
 * 外观模块可传入 [controls] 复用宿主控件，插槽文字默认继承 [contentColor] 和 [textStyle]。
 */
@Composable
public fun MochiHostTheme(
    colors: MochiColorScheme,
    textStyles: MochiTextStyles,
    shapes: MochiShapes,
    motionScheme: MochiMotionScheme = defaultMotionScheme(),
    materials: MochiMaterials = MochiMaterials(scrollEdge = null),
    shadows: MochiShadows = MochiShadows.None,
    controls: MochiHostControls? = null,
    contentColor: Color = colors.onSurface,
    textStyle: TextStyle = textStyles.bodyLarge,
    content: @Composable () -> Unit,
) {
    MochiRendererEffect()
    // 宿主接管控件时沿用宿主自己的按压反馈，只有 Mochi 控件才换成 Mochi 的。
    val defaultIndication = if (controls == null) {
        mochiPressIndication(
            shape = shapes.small,
            overlay = colors.onSurface.copy(alpha = if (colors.isDark) 0.10f else 0.07f),
        )
    } else {
        LocalIndication.current
    }
    CompositionLocalProvider(
        LocalMochiHostControls provides controls,
        LocalMochiColorScheme provides colors,
        LocalMochiTextStyles provides textStyles,
        LocalMochiShapes provides shapes,
        LocalMochiMotionScheme provides motionScheme,
        LocalMochiMaterials provides materials,
        LocalMochiShadows provides shadows,
        LocalIndication provides defaultIndication,
        LocalContentColor provides contentColor,
        LocalTextStyle provides textStyle,
        content = content,
    )
}

/** 读取当前主题令牌。 */
public object MochiTheme {
    /** 当前主题的语义色板，随明暗模式和主题色变化。 */
    public val colorScheme: MochiColorScheme
        @Composable @ReadOnlyComposable
        get() = LocalMochiColorScheme.current

    /** 当前主题的文字样式，包含各级标题、正文和辅助文字。 */
    public val textStyles: MochiTextStyles
        @Composable @ReadOnlyComposable
        get() = LocalMochiTextStyles.current

    /** 当前主题的圆角形状，按容器尺寸分档。 */
    public val shapes: MochiShapes
        @Composable @ReadOnlyComposable
        get() = LocalMochiShapes.current

    /** 当前主题的空间动画、显影动画和菜单动效。 */
    public val motionScheme: MochiMotionScheme
        @Composable @ReadOnlyComposable
        get() = LocalMochiMotionScheme.current

    /** 当前子树的浮层材质和滚动边缘设置，可由 [MochiMaterialsScope] 局部覆盖。 */
    public val materials: MochiMaterials
        @Composable @ReadOnlyComposable
        get() = LocalMochiMaterials.current

    /** 当前主题用于不同浮起高度的阴影参数。 */
    public val shadows: MochiShadows
        @Composable @ReadOnlyComposable
        get() = LocalMochiShadows.current
}

private val DefaultLightColorScheme by lazy(LazyThreadSafetyMode.PUBLICATION) { lightColorScheme() }

internal val LocalMochiColorScheme = compositionLocalOf { DefaultLightColorScheme }
internal val LocalMochiTextStyles = staticCompositionLocalOf { defaultTextStyles() }
internal val LocalMochiShapes = staticCompositionLocalOf { defaultShapes() }
internal val LocalMochiMotionScheme = staticCompositionLocalOf { defaultMotionScheme() }

/** 子树内文字和图标共享的默认前景色。 */
public val LocalContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Black }

/** 子树内文字默认继承的样式。 */
public val LocalTextStyle: ProvidableCompositionLocal<TextStyle> = compositionLocalOf { TextStyle.Default }
