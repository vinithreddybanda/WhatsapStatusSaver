// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package ui.feice.mochi.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 窗口或局部容器可用宽度的分档，见 [MochiDefaults.widthClass]。 */
public enum class MochiWidthClass {
    /** 不足 600dp。 */
    Compact,

    /** 从 600dp 到不足 840dp。 */
    Medium,

    /** 至少 840dp。 */
    Expanded,
}

/** 标题骨架的正文宽度上限。传 [Dp.Infinity] 使用全部可用宽度。 */
public val LocalMochiContentMaxWidth: ProvidableCompositionLocal<Dp> = compositionLocalOf { MochiDefaults.ContentMaxWidth }

@Composable
internal fun horizontalSafeInsets(): WindowInsets =
    WindowInsets.safeDrawing.union(WindowInsets.mandatorySystemGestures).only(WindowInsetsSides.Horizontal)

@Composable
internal fun safeWindowWidth(): Dp {
    val insets = horizontalSafeInsets()
    val direction = LocalLayoutDirection.current
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) {
        (width - insets.getLeft(this, direction) - insets.getRight(this, direction)).coerceAtLeast(0).toDp()
    }
}

@Composable
internal fun compactWindowHeight(): Boolean {
    val height = LocalWindowInfo.current.containerSize.height
    return height > 0 && with(LocalDensity.current) { height.toDp() < 480.dp }
}
