// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/**
 * 屏幕四个物理圆角的半径（px）。转场时沿用这些半径生成 G2 连续曲率轮廓；不是用普通圆弧剪切。整屏静止时不额外处理轮廓。
 * 系统不提供（API 31 以下、屏幕本身是直角）时是 0，和屏幕一致。
 */
@Immutable
public data class MochiScreenCorners(val topLeft: Float, val topRight: Float, val bottomRight: Float, val bottomLeft: Float) {
    /** 提供没有圆角时的屏幕几何。 */
    public companion object {
        /** 直角屏幕 */
        public val None: MochiScreenCorners = MochiScreenCorners(0f, 0f, 0f, 0f)
    }
}

/**
 * 读取当前屏幕的物理圆角（API 31+ 的 `WindowInsets.getRoundedCorner`），旋转屏幕后重新读取。
 * 窗口还没挂上时先返回 [MochiScreenCorners.None]，挂上后的第一帧更新。
 */
@Composable
public fun rememberMochiScreenCorners(): MochiScreenCorners = rememberPlatformScreenCorners()
