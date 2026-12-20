// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * 手写控件的状态色。禁用时保留控件的选中语义，颜色统一取禁用色。
 * [pressedOverlay] 是覆盖在普通或选中底色上的半透明颜色。
 */
@Immutable
public data class MochiControlColors(
    /** 常态底色。 */
    public val container: Color,
    /** 常态文字和图标颜色。 */
    public val content: Color,
    /** 选中底色。 */
    public val selectedContainer: Color,
    /** 选中文字和图标颜色。 */
    public val selectedContent: Color,
    /** 禁用底色。 */
    public val disabledContainer: Color,
    /** 禁用文字和图标颜色。 */
    public val disabledContent: Color,
    /** 按压时覆盖在底色上的颜色。 */
    public val pressedOverlay: Color,
) {
    /** 手绘时传入 [pressed]。由 mochiPressIndication 画按压层时保留默认值。 */
    public fun containerColor(enabled: Boolean = true, selected: Boolean = false, pressed: Boolean = false): Color {
        if (!enabled) return disabledContainer
        val base = if (selected) selectedContainer else container
        return if (pressed) pressedOverlay.compositeOver(base) else base
    }

    /** 返回与底色配对的文字和图标颜色。 */
    public fun contentColor(enabled: Boolean = true, selected: Boolean = false): Color = when {
        !enabled -> disabledContent
        selected -> selectedContent
        else -> content
    }
}

/** 手写控件可共用的主题默认值。 */
public object MochiControlDefaults {
    /** 默认使用分组容器底色，选中时使用主色容器。 */
    @Composable
    public fun colors(
        container: Color = MochiDefaults.groupedContainer(),
        content: Color = MochiTheme.colorScheme.onSurface,
        selectedContainer: Color = MochiTheme.colorScheme.primaryContainer,
        selectedContent: Color = MochiTheme.colorScheme.onPrimaryContainer,
        disabledContainer: Color = MochiTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        disabledContent: Color = MochiTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        pressedOverlay: Color = MochiTheme.colorScheme.onSurface.copy(alpha = 0.10f),
    ): MochiControlColors = remember(
        container,
        content,
        selectedContainer,
        selectedContent,
        disabledContainer,
        disabledContent,
        pressedOverlay,
    ) {
        MochiControlColors(container, content, selectedContainer, selectedContent, disabledContainer, disabledContent, pressedOverlay)
    }
}
