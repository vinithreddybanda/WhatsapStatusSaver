// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.mask

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp

/**
 * 按 smoothstep 走的渐变：两端的斜率都是 0，起点和终点接得上纯色和透明，
 * 看不到线性渐变在开始、结束处那两条「折线」。库里所有「纯色 → 透明」的渐隐（滚动边缘、底栏、渐变遮罩）都用它。
 *
 * GPU 渐变在色标之间是线性插值，所以这里把 S 曲线拆成 [MochiSmoothGradient.Stops] 段色标逼近。
 */
public object MochiSmoothGradient {
    /** 拆成多少段色标：16 段时每段的折角已经看不出来 */
    public const val Stops: Int = 16

    /** S 曲线：0..1 → 0..1，两端斜率为 0 */
    public fun smoothstep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /** 从 [from] 到 [to] 的色标（位置 0..1）；对全透明端点自动对齐对端 RGB，防止向透明黑插值发灰 */
    public fun stops(from: Color, to: Color, count: Int = Stops): Array<Pair<Float, Color>> {
        val ef = if (from.alpha == 0f && to.alpha > 0f) to.copy(alpha = 0f) else from
        val et = if (to.alpha == 0f && from.alpha > 0f) from.copy(alpha = 0f) else to
        return Array(count + 1) { i ->
            val t = i / count.toFloat()
            t to lerp(ef, et, smoothstep(t))
        }
    }

    /** 竖直方向：[startY] 处是 [from]，[endY] 处是 [to] */
    public fun vertical(from: Color, to: Color, startY: Float, endY: Float): Brush =
        smoothLinearGradient(from, to, Offset(0f, startY), Offset(0f, endY))

    /** 水平方向：[startX] 处是 [from]，[endX] 处是 [to] */
    public fun horizontal(from: Color, to: Color, startX: Float, endX: Float): Brush =
        smoothLinearGradient(from, to, Offset(startX, 0f), Offset(endX, 0f))
}

internal val DefaultSmoothPositions = FloatArray(MochiSmoothGradient.Stops + 1) { it / MochiSmoothGradient.Stops.toFloat() }
internal val DefaultSmoothWeights = FloatArray(MochiSmoothGradient.Stops + 1) { MochiSmoothGradient.smoothstep(DefaultSmoothPositions[it]) }

private const val MaskStops = 8
private val MaskSmoothPositions = FloatArray(MaskStops) { it / (MaskStops - 1).toFloat() }
private val MaskSolidToClearColors = IntArray(MaskStops) { i ->
    val a = ((1f - MochiSmoothGradient.smoothstep(MaskSmoothPositions[i])) * 255f + 0.5f).toInt().coerceIn(0, 255)
    a shl 24
}
private val MaskClearToSolidColors = IntArray(MaskStops) { i ->
    val a = (MochiSmoothGradient.smoothstep(MaskSmoothPositions[i]) * 255f + 0.5f).toInt().coerceIn(0, 255)
    a shl 24
}

/**
 * 仅用于 `DstOut` / `DstIn` 透明度遮罩的 8-stop sRGB 平滑渐变：
 * 只依赖 Alpha 通道，免除无谓的 17-stop `LinearExtendedSrgb` 广色域转换与每条边色标数组分配。
 */
internal fun smoothAlphaMaskGradient(vertical: Boolean, solidFirst: Boolean, from: Float, to: Float): Brush {
    val colors = if (solidFirst) MaskSolidToClearColors else MaskClearToSolidColors
    val end = if (to == from) from + 1f else to
    val x0 = if (vertical) 0f else from
    val y0 = if (vertical) from else 0f
    val x1 = if (vertical) 0f else end
    val y1 = if (vertical) end else 0f
    return Brush.linearGradient(colors.map { Color(it) }, Offset(x0, y0), Offset(x1, y1))
}

internal expect fun Color.gradientStopColor(): Color

internal expect fun smoothLinearGradient(from: Color, to: Color, start: Offset, end: Offset): Brush

internal expect fun colorManagedGradient(stops: Array<Pair<Float, Color>>, start: Offset, end: Offset): Brush
