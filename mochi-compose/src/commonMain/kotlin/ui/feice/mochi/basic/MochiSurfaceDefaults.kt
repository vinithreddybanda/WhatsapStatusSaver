// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import ui.feice.mochi.basic.parts.MinTouchTarget
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.theme.LocalContentColor
import ui.feice.mochi.theme.MochiTheme

/** [MochiSurface] 的形状、配色和可点击区域下限。 */
public object MochiSurfaceDefaults {
    /** 可点击容器的最小宽度和高度，受父布局约束。 */
    public val MinSize: Dp = MinTouchTarget

    /** 主题的大号连续圆角。 */
    @Composable
    @ReadOnlyComposable
    public fun shape(): Shape = MochiTheme.shapes.large

    /** 主题表面色。 */
    @Composable
    @ReadOnlyComposable
    public fun color(): Color = MochiTheme.colorScheme.surface

    /** 已知主题底色使用配对前景色，其他颜色继承父级的 [LocalContentColor]。 */
    @Composable
    @ReadOnlyComposable
    public fun contentColor(color: Color): Color = with(MochiTheme.colorScheme) {
        when (color) {
            primary -> onPrimary

            primaryContainer -> onPrimaryContainer

            secondary -> onSecondary

            secondaryContainer -> onSecondaryContainer

            tertiary -> onTertiary

            tertiaryContainer -> onTertiaryContainer

            error -> onError

            errorContainer -> onErrorContainer

            inverseSurface -> inverseOnSurface

            surfaceVariant -> onSurfaceVariant

            surface, surfaceBright, surfaceDim, surfaceContainerLowest, surfaceContainerLow,
            surfaceContainer, surfaceContainerHigh, surfaceContainerHighest,
            -> onSurface

            background -> onBackground

            else -> LocalContentColor.current
        }
    }
}

/** [MochiHorizontalDivider] 和 [MochiVerticalDivider] 共用的默认值。 */
public object MochiDividerDefaults {
    /** 一个物理像素。 */
    public val Thickness: Dp = Dp.Hairline

    /** 与当前外观的列表分隔线同色。 */
    @Composable
    public fun color(): Color = MochiListDefaults.colors().divider
}
