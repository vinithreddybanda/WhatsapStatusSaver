// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.effect.glass.MochiBackdrop
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

/**
 * 数字键盘（[MochiKeypad]）的配色。
 *
 * 按键底色在按下的瞬间换成 [pressedContainer]，松手后按 [MochiKeypadDefaults.ReleaseFadeMillis] 慢慢淡回 [container]。
 * 用了活力（[MochiKeypadVibrancy]）时底色取自背后，[container] 不再使用，[pressedContainer] 叠在活力底色上。
 */
@Immutable
public data class MochiKeypadColors(
    /** 按键圆底 */
    val container: Color,
    /** 按下时的圆底（不是叠加层，按下时整个圆换成这个颜色） */
    val pressedContainer: Color,
    /** 数字 */
    val content: Color,
    /** 数字下面的字母小字（ABC、DEF…）和 0 下面的「+」 */
    val secondaryContent: Color,
)

/**
 * 按键圆底改用活力（iOS 锁屏键盘的做法）：圆的形状里填背后 [backdrop] 的内容，先模糊 [blur]、再过 [matrix]，
 * 所以压在壁纸上时按键带着壁纸的颜色、同时被提亮。画法见 [ui.feice.mochi.effect.glass.MochiVibrant]，
 * 10 个数字键共用一个图层。
 *
 * [matrix] 是 4×5 色矩阵（行主序 20 个数，第 5 列是 0..1 的偏移），可以直接用 mochi-ios 的
 * `IosVibrancy.fill(level, isDark)`。键盘不能放在 [backdrop] 的来源里面（会取样到自己）。
 */
@Stable
public data class MochiKeypadVibrancy(val backdrop: MochiBackdrop, val matrix: List<Float>, val blur: Dp = 0.dp)

/** [MochiKeypad] 的尺寸、动效时长与配色默认值。 */
public object MochiKeypadDefaults {
    /** 按键直径：iOS 锁屏与电话键盘约 78pt（近似） */
    public val KeySize: Dp = 78.dp

    /** 同一行按键之间的空隙（近似） */
    public val HorizontalSpacing: Dp = 26.dp

    /** 上下两行按键之间的空隙（近似） */
    public val VerticalSpacing: Dp = 16.dp

    /** 可用宽度不够时按键跟着缩小，但不小于它（可点区域不低于 44dp 的同时留出余量）；字号不缩 */
    public val MinKeySize: Dp = 56.dp

    /** 松手后底色淡回去的时长：按下是立即变亮，松手慢慢退（iOS 键盘的手感，近似值） */
    public const val ReleaseFadeMillis: Int = 420

    /** 数字下方的字母，下标是数字；1 和 0 没有字母（0 可以显示「+」） */
    public val Letters: ImmutableList<String> = persistentListOf(
        "",
        "",
        "ABC",
        "DEF",
        "GHI",
        "JKL",
        "MNO",
        "PQRS",
        "TUV",
        "WXYZ",
    )

    /**
     * 放在主题底色上的配色（iOS 电话键盘）：浅色是浅灰圆、按下变深一些；深色是深灰圆、按下变亮。
     * 圆底用半透明的前景色（和 [MochiDefaults.fill] 同一层次），白卡片、灰底页面上都看得清。
     */
    @Composable
    public fun colors(
        container: Color = MochiDefaults.fill(),
        pressedContainer: Color = MochiTheme.colorScheme.onSurface.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.45f else 0.28f),
        content: Color = MochiTheme.colorScheme.onSurface,
        secondaryContent: Color = MochiTheme.colorScheme.onSurface,
    ): MochiKeypadColors = remember(container, pressedContainer, content, secondaryContent) {
        MochiKeypadColors(container, pressedContainer, content, secondaryContent)
    }

    /**
     * 放在壁纸、照片或深色色块上的配色（iOS 锁屏键盘）：半透明白圆、白字，按下时圆几乎变成实白。
     * 背后有可取样的内容时，再配 [MochiKeypadVibrancy] 让圆底带上背后的颜色。
     */
    @Composable
    public fun wallpaperColors(
        container: Color = Color.White.copy(alpha = 0.2f),
        pressedContainer: Color = Color.White.copy(alpha = 0.62f),
        content: Color = Color.White,
        secondaryContent: Color = Color.White,
    ): MochiKeypadColors = remember(container, pressedContainer, content, secondaryContent) {
        MochiKeypadColors(container, pressedContainer, content, secondaryContent)
    }
}
