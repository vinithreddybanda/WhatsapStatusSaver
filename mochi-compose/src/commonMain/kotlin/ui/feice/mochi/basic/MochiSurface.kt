// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.shape.LocalMochiPreviewOnly
import ui.feice.mochi.shape.mochiFocusRing
import ui.feice.mochi.theme.LocalContentColor
import ui.feice.mochi.theme.MochiDefaults

/**
 * 用 [shape] 裁切底色和内容，向子树提供 [contentColor]。不添加内边距、玻璃或阴影。
 * 传入 [onClick] 后整块区域作为按钮响应点击，[enabled] 只控制这项操作。
 * 未传入 [onClick] 时子控件各自处理交互。
 */
@Composable
public fun MochiSurface(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MochiSurfaceDefaults.shape(),
    color: Color = MochiSurfaceDefaults.color(),
    contentColor: Color = MochiSurfaceDefaults.contentColor(color),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val surface = modifier
        .then(if (onClick != null && !enabled) Modifier.alpha(MochiDefaults.DisabledAlpha) else Modifier)
        .clip(shape)
        .background(color)
    val previewOnly = LocalMochiPreviewOnly.current
    val target = if (onClick == null) {
        surface
    } else {
        surface
            .mochiFocusRing(shape)
            .clickable(
                interactionSource = null,
                indication = mochiPressIndication(),
                enabled = enabled && !previewOnly,
                role = Role.Button,
                onClick = onClick,
            )
            .sizeIn(minWidth = MochiSurfaceDefaults.MinSize, minHeight = MochiSurfaceDefaults.MinSize)
    }
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(target, content = content)
    }
}

/** 水平分隔线。默认占满可用宽度，[Dp.Hairline] 对应一个物理像素。 */
@Composable
public fun MochiHorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = MochiDividerDefaults.Thickness,
    color: Color = MochiDividerDefaults.color(),
) {
    Spacer(modifier.fillMaxWidth().height(dividerSize(thickness)).background(color))
}

/** 垂直分隔线。父布局需要给出有限的高度，[Dp.Hairline] 对应一个物理像素。 */
@Composable
public fun MochiVerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = MochiDividerDefaults.Thickness,
    color: Color = MochiDividerDefaults.color(),
) {
    Spacer(modifier.fillMaxHeight().width(dividerSize(thickness)).background(color))
}

@Composable
private fun dividerSize(thickness: Dp): Dp {
    val pixel = with(LocalDensity.current) { 1.toDp() }
    return if (thickness.value.isFinite()) thickness.coerceAtLeast(pixel) else pixel
}
