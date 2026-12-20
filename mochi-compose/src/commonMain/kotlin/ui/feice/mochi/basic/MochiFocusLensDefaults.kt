// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * 光学散焦放大镜与焦点镜头的配色配置。
 *
 * @property lensBackgroundColor 镜头内部衬底色，避免半透明子内容透出后方散焦层
 * @property innerRimColor 镜头内圈菲涅尔高光色
 * @property outerRimColor 镜头外圈轮廓分隔色
 * @property scrimColor 模糊激活时外圈叠加的轻微氛围遮罩色
 * @property fallbackScrimColor 背景模糊不可用时的外圈压暗色
 */
@Immutable
public data class MochiFocusLensColors(
    public val lensBackgroundColor: Color,
    public val innerRimColor: Color,
    public val outerRimColor: Color,
    public val scrimColor: Color,
    public val fallbackScrimColor: Color,
)

/** 光学散焦放大镜与焦点镜头默认参数。 */
public object MochiFocusLensDefaults {
    /** 默认镜头视窗尺寸。 */
    public val LensSize: DpSize = DpSize(136.dp, 136.dp)

    /** 默认镜头圆角半径（半边长即为正圆）。 */
    public val CornerRadius: Dp = 68.dp

    /** 镜头内部放大倍率。 */
    public const val Magnification: Float = 1.65f

    /** 镜头外圈散焦模糊半径。 */
    public val BackdropBlur: Dp = 10.dp

    /** 按住激活模式下镜头中心相对指尖向上的避让距离。 */
    public val FingerOffset: Dp = 52.dp

    /** 解析当前主题下的焦点镜头配色。 */
    @Composable
    public fun colors(
        lensBackgroundColor: Color = MochiDefaults.groupedContainer(),
        innerRimColor: Color = Color.White.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.42f else 0.85f),
        outerRimColor: Color = if (MochiTheme.colorScheme.isDark) {
            Color.White.copy(alpha = 0.18f)
        } else {
            Color.Black.copy(alpha = 0.12f)
        },
        scrimColor: Color = if (MochiTheme.colorScheme.isDark) {
            Color.Black.copy(alpha = 0.24f)
        } else {
            MochiTheme.colorScheme.surface.copy(alpha = 0.12f)
        },
        fallbackScrimColor: Color = if (MochiTheme.colorScheme.isDark) {
            Color.Black.copy(alpha = 0.50f)
        } else {
            Color.Black.copy(alpha = 0.28f)
        },
    ): MochiFocusLensColors = remember(lensBackgroundColor, innerRimColor, outerRimColor, scrimColor, fallbackScrimColor) {
        MochiFocusLensColors(lensBackgroundColor, innerRimColor, outerRimColor, scrimColor, fallbackScrimColor)
    }
}
