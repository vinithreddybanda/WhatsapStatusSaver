// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable

/**
 * 读取系统动态色，默认跟随系统明暗。Android 12 和 13 使用系统色阶，Android 14 起直接读取颜色角色。
 * Android 11 及以下、桌面端或缺少系统色时返回 Mochi 默认配色。
 * [pureBlackDark] 为 true 时在深色下将画布与最深背景切换为纯黑，容器与浮层保留色调层级。
 * 需要自选取色算法或对比度时，改用 [ThemeController] 的 Monet 模式。
 */
@Composable
public fun dynamicMochiColorScheme(dark: Boolean = isSystemInDarkTheme(), pureBlackDark: Boolean = false): MochiColorScheme =
    (platformDynamicColors(dark) ?: if (dark) darkColorScheme() else lightColorScheme())
        .withPureBlackDark(pureBlackDark)

@Deprecated("Binary compatibility bridge", level = DeprecationLevel.HIDDEN)
@Composable
public fun dynamicMochiColorScheme(dark: Boolean = isSystemInDarkTheme()): MochiColorScheme =
    dynamicMochiColorScheme(dark = dark, pureBlackDark = false)

@Composable
internal expect fun platformDynamicColors(dark: Boolean): MochiColorScheme?
