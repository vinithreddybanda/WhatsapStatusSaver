// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * [MochiCardStack] 的卡片表面、后层叠边、分组标题行及按压高光配色。
 *
 * @property containerColor 顶层卡片及展开态各卡片的实色表面底色。
 * @property contentColor 卡片内容的默认前景色。
 * @property backContainerColor 折叠态最深可见后层卡片的表面底色，中间后层在 [containerColor] 与该色之间按层深平滑插值。
 * @property headerTitleColor 展开态顶部分组标题文字颜色。
 * @property collapseContainerColor 展开态顶部右侧「收起」胶囊按钮的背景色。
 * @property collapseContentColor 展开态顶部右侧「收起」胶囊按钮的文字颜色。
 * @property glowColor 按压卡片时的指尖柔光颜色（alpha 表示峰值强度）。
 */
@Immutable
public class MochiCardStackColors(
    public val containerColor: Color,
    public val contentColor: Color,
    public val backContainerColor: Color,
    public val headerTitleColor: Color,
    public val collapseContainerColor: Color,
    public val collapseContentColor: Color,
    public val glowColor: Color,
) {
    /** 复制一份配色并按需替换指定颜色角色。 */
    public fun copy(
        containerColor: Color = this.containerColor,
        contentColor: Color = this.contentColor,
        backContainerColor: Color = this.backContainerColor,
        headerTitleColor: Color = this.headerTitleColor,
        collapseContainerColor: Color = this.collapseContainerColor,
        collapseContentColor: Color = this.collapseContentColor,
        glowColor: Color = this.glowColor,
    ): MochiCardStackColors = MochiCardStackColors(
        containerColor = containerColor,
        contentColor = contentColor,
        backContainerColor = backContainerColor,
        headerTitleColor = headerTitleColor,
        collapseContainerColor = collapseContainerColor,
        collapseContentColor = collapseContentColor,
        glowColor = glowColor,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MochiCardStackColors) return false
        return containerColor == other.containerColor &&
            contentColor == other.contentColor &&
            backContainerColor == other.backContainerColor &&
            headerTitleColor == other.headerTitleColor &&
            collapseContainerColor == other.collapseContainerColor &&
            collapseContentColor == other.collapseContentColor &&
            glowColor == other.glowColor
    }

    override fun hashCode(): Int {
        var result = containerColor.hashCode()
        result = 31 * result + contentColor.hashCode()
        result = 31 * result + backContainerColor.hashCode()
        result = 31 * result + headerTitleColor.hashCode()
        result = 31 * result + collapseContainerColor.hashCode()
        result = 31 * result + collapseContentColor.hashCode()
        result = 31 * result + glowColor.hashCode()
        return result
    }
}

/**
 * [MochiCardStack] 的几何常量、交互阈值与默认配色工厂。
 *
 * 折叠态叠层缩放、不透明度递减与底部露边数值为对齐 iOS 26 锁屏及通知中心堆叠视觉比例的近似值。
 */
public object MochiCardStackDefaults {
    /** 折叠态下顶卡后方最多露出的后层卡片数量（连同顶卡共 3 层可见，更深层隐藏于末层位置且不透明度为 0）。 */
    public const val MaxVisibleBackCards: Int = 2

    /** 折叠态每往后一层卡片的等比缩小步长（近似值：顶卡 `1.0f`、第 1 后层 `0.95f`、第 2 后层 `0.90f`）。 */
    public const val ScaleStep: Float = 0.05f

    /** 折叠态每往后一层可见卡片的不透明度递减步长（默认 `0f`：可见后层保持不透明，仅通过 [MochiCardStackColors.backContainerColor] 表达层深，避免常驻离屏缓冲）。 */
    public const val BackAlphaStep: Float = 0f

    /** 折叠态每层可见后卡在上一层底边下方露出的叠边高度（近似 iOS 26 通知堆叠的 `8–10dp` 露边）。 */
    public val PeekOffset: Dp = 9.dp

    /** 展开态下相邻两张卡片之间的垂直间距。 */
    public val CardSpacing: Dp = 10.dp

    /** 展开态下顶部分组标题行与首张卡片之间的垂直间距。 */
    public val HeaderSpacing: Dp = 10.dp

    /** 卡片表面的默认 G2 连续曲率圆角半径（与分组列表卡片 `26.dp` 一致）。 */
    public val CornerRadius: Dp = 26.dp

    /** 展开态默认「收起」胶囊按钮的视觉高度（触摸热区自动保持不少于 `44.dp`）。 */
    public val CollapseButtonHeight: Dp = 32.dp

    /** 展开态默认「收起」胶囊按钮的内容内边距。 */
    public val CollapseButtonPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 4.dp)

    /** 横向拖动触发卡片或整组移除的位移占宽度比例阈值。 */
    public const val DismissThresholdFraction: Float = 0.36f

    /** 横向快甩触发移除的释放速度阈值（每秒距离）。 */
    public val DismissVelocityThreshold: Dp = 480.dp

    /** 按压卡片时的下沉缩放比例。 */
    public const val PressScale: Float = 0.97f

    /** 按压卡片时的跟手偏移上限。 */
    public val PressFollow: Dp = 3.dp

    /** 创建适配当前主题深浅色与分组表面的 [MochiCardStackColors]。 */
    @Composable
    public fun colors(
        containerColor: Color = MochiDefaults.groupedContainer(),
        contentColor: Color = MochiTheme.colorScheme.onSurface,
        backContainerColor: Color = defaultBackContainerColor(containerColor, MochiTheme.colorScheme.isDark),
        headerTitleColor: Color = MochiTheme.colorScheme.onSurface,
        collapseContainerColor: Color = MochiDefaults.fill(),
        collapseContentColor: Color = MochiTheme.colorScheme.onSurface,
        glowColor: Color = Color.White.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.18f else 0.28f),
    ): MochiCardStackColors = remember(
        containerColor,
        contentColor,
        backContainerColor,
        headerTitleColor,
        collapseContainerColor,
        collapseContentColor,
        glowColor,
    ) {
        MochiCardStackColors(
            containerColor = containerColor,
            contentColor = contentColor,
            backContainerColor = backContainerColor,
            headerTitleColor = headerTitleColor,
            collapseContainerColor = collapseContainerColor,
            collapseContentColor = collapseContentColor,
            glowColor = glowColor,
        )
    }
}

private fun defaultBackContainerColor(container: Color, isDark: Boolean): Color {
    if (container.alpha <= 0.01f) return container
    val scrimAlpha = if (isDark) 0.34f else 0.08f
    return Color.Black.copy(alpha = scrimAlpha * container.alpha).compositeOver(container)
}
