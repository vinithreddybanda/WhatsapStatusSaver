// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // 由宿主主题在局部提供控件实现。

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * 供宿主主题适配模块实现。配色和内边距为 null 时使用宿主默认值。
 * 按钮插槽内应将宿主的内容色和文字样式同步给 Mochi。
 */
public interface MochiHostControls {
    /** 用宿主按钮绘制 [content]，同一行的内容共享宿主的文字样式和前景色。 */
    @Composable
    public fun Button(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        style: MochiButtonStyle,
        colors: MochiButtonColors?,
        cornerRadius: Dp?,
        contentPadding: PaddingValues?,
        content: @Composable RowScope.() -> Unit,
    )

    /** 用宿主图标按钮绘制 [content]，未指定 [cornerRadius] 时沿用宿主形状。 */
    @Composable
    public fun IconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        style: MochiButtonStyle,
        colors: MochiButtonColors?,
        cornerRadius: Dp?,
        content: @Composable () -> Unit,
    )

    /** 将 [checked] 传给宿主开关，允许父级通过空的 [onCheckedChange] 接管点击。 */
    @Composable
    public fun Switch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
        colors: MochiSwitchColors?,
    )

    /** 将取值范围和离散步数传给宿主滑块，手势结束时通知 [onValueChangeFinished]。 */
    @Composable
    public fun Slider(
        value: Float,
        onValueChange: (Float) -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        onValueChangeFinished: (() -> Unit)?,
        colors: MochiSliderColors?,
    )
}

internal val LocalMochiHostControls = staticCompositionLocalOf<MochiHostControls?> { null }
