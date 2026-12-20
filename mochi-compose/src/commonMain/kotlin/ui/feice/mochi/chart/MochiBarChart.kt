// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.chart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.shape.drawG2RoundRect
import ui.feice.mochi.utils.lerp

/**
 * 单系列柱状图（Swift Charts `BarMark`）。
 *
 * 柱体自由端采用 G2 连续曲率圆角（正值圆顶部两角、负值圆底部两角，基线侧保持平齐；窄柱体自动收敛为半圆头），
 * 首次进入组合时自 `0` 基线弹簧生长，数据更新时从当前显示高度连续过渡，长按或横向拖动可激活规则线与数值气泡。
 *
 * @param points 按横轴顺序排列的数据点
 * @param modifier 修饰符；未指定固定高度时默认高 [MochiChartDefaults.Height]
 * @param color 柱体颜色，[Color.Unspecified] 时取 [MochiChartColors.palette] 首色（单个点可通过 [MochiChartPoint.color] 单独覆盖）
 * @param cornerRadius 柱体自由端的 G2 连续圆角半径
 * @param yTickCount 纵轴期望网格线数量（实际按 1 / 2 / 5 × 10ⁿ 自动取整）
 * @param xLabelStride 横轴标签步长；`0` 表示按标签宽度自动稀疏化
 * @param valueFormatter 选择气泡与无障碍朗读的数值格式化函数
 * @param axisValueFormatter 纵轴刻度标签格式化函数，默认同 [valueFormatter]
 * @param colors 图表配色
 * @param behavior 选择手势、进场动画与触感配置
 * @param onSelectionChange 选中数据点下标变化回调（松手取消时传 `null`）
 */
@Composable
public fun MochiBarChart(
    points: ImmutableList<MochiChartPoint>,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    cornerRadius: Dp = MochiChartDefaults.BarCornerRadius,
    yTickCount: Int = MochiChartDefaults.YTickCount,
    xLabelStride: Int = 0,
    valueFormatter: (Float) -> String = MochiChartDefaults.ValueFormatter,
    axisValueFormatter: (Float) -> String = valueFormatter,
    colors: MochiChartColors = MochiChartDefaults.colors(),
    behavior: MochiChartBehavior = MochiChartDefaults.behavior(),
    onSelectionChange: ((Int?) -> Unit)? = null,
) {
    val wrapped = remember(points, color) {
        persistentListOf(MochiChartSeries(name = "", points = points, color = color))
    }
    MochiBarChart(
        series = wrapped,
        modifier = modifier,
        arrangement = MochiBarArrangement.Grouped,
        cornerRadius = cornerRadius,
        yTickCount = yTickCount,
        xLabelStride = xLabelStride,
        valueFormatter = valueFormatter,
        axisValueFormatter = axisValueFormatter,
        colors = colors,
        behavior = behavior,
        onSelectionChange = onSelectionChange,
    )
}

/**
 * 多系列柱状图，支持同一类别下并排（[MochiBarArrangement.Grouped]）或堆叠（[MochiBarArrangement.Stacked]）。
 *
 * 多个系列按下标对齐，横轴类别标签取自首个系列。堆叠模式下正值自基线向上累加、负值向下累加，仅最外侧一段带 G2 连续圆角；
 * 在并排与堆叠之间切换时，各段柱体的水平槽位与纵向起止位置同步弹簧过渡。
 *
 * @param series 数据系列列表
 * @param modifier 修饰符；未指定固定高度时默认高 [MochiChartDefaults.Height]
 * @param arrangement 多系列排列方式：并排或堆叠
 * @param cornerRadius 柱体自由端的 G2 连续圆角半径
 * @param yTickCount 纵轴期望网格线数量（实际按 1 / 2 / 5 × 10ⁿ 自动取整）
 * @param xLabelStride 横轴标签步长；`0` 表示按标签宽度自动稀疏化
 * @param valueFormatter 选择气泡与无障碍朗读的数值格式化函数
 * @param axisValueFormatter 纵轴刻度标签格式化函数，默认同 [valueFormatter]
 * @param colors 图表配色
 * @param behavior 选择手势、进场动画与触感配置
 * @param onSelectionChange 选中数据点下标变化回调（松手取消时传 `null`）
 */
@Composable
public fun MochiBarChart(
    series: ImmutableList<MochiChartSeries>,
    modifier: Modifier = Modifier,
    arrangement: MochiBarArrangement = MochiBarArrangement.Grouped,
    cornerRadius: Dp = MochiChartDefaults.BarCornerRadius,
    yTickCount: Int = MochiChartDefaults.YTickCount,
    xLabelStride: Int = 0,
    valueFormatter: (Float) -> String = MochiChartDefaults.ValueFormatter,
    axisValueFormatter: (Float) -> String = valueFormatter,
    colors: MochiChartColors = MochiChartDefaults.colors(),
    behavior: MochiChartBehavior = MochiChartDefaults.behavior(),
    onSelectionChange: ((Int?) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val axisStyle = MochiChartDefaults.axisLabelStyle()
    val stacked = arrangement == MochiBarArrangement.Stacked && series.size > 1
    val snapshot = remember(series, stacked, yTickCount, axisValueFormatter, measurer, axisStyle) {
        chartSnapshot(
            series = series,
            stacked = stacked,
            includeZero = true,
            tickCount = yTickCount.coerceAtLeast(2),
            axisFormatter = axisValueFormatter,
            measurer = measurer,
            style = axisStyle,
        )
    }
    val scratchPath = remember { Path() }

    CartesianChartFrame(
        snapshot = snapshot,
        growFromZero = true,
        modifier = modifier,
        colors = colors,
        behavior = behavior,
        valueFormatter = valueFormatter,
        xLabelStride = xLabelStride,
        onSelectionChange = onSelectionChange,
    ) { frame ->
        val palette = frame.palette ?: return@CartesianChartFrame
        val radiusPx = cornerRadius.toPx().coerceAtLeast(0f)
        val maxBarW = MaxBarWidth.toPx()
        val groupGapPx = GroupInnerGap.toPx()

        val out = frame.transition.outgoing
        val outValues = frame.transition.outgoingValues
        if (out != null && outValues != null && frame.outAlpha > 0.003f) {
            drawBarSet(
                scratch = scratchPath,
                snapshot = out,
                geo = frame.outGeometry,
                palette = palette,
                stackMix = frame.transition.outgoingStackMix.coerceIn(0f, 1f),
                radiusPx = radiusPx,
                maxBarW = maxBarW,
                groupGapPx = groupGapPx,
                baseAlpha = frame.outAlpha,
                startSeries = frame.transition.outgoingStartSeries,
                perSeriesAlpha = false,
                applySelection = false,
                frame = frame,
                values = outValues,
            )
        }

        val target = frame.transition.target
        if (target.count > 0 && target.values.isNotEmpty() && frame.inAlpha > 0.003f) {
            drawBarSet(
                scratch = scratchPath,
                snapshot = target,
                geo = frame.geometry,
                palette = palette,
                stackMix = if (target.values.size > 1) frame.transition.stackMix(frame.g).coerceIn(0f, 1f) else 0f,
                radiusPx = radiusPx,
                maxBarW = maxBarW,
                groupGapPx = groupGapPx,
                baseAlpha = frame.inAlpha,
                startSeries = 0,
                perSeriesAlpha = true,
                applySelection = true,
                frame = frame,
                values = null,
            )
        }
    }
}

private fun DrawScope.drawBarSet(
    scratch: Path,
    snapshot: ChartSnapshot,
    geo: CartesianGeometry,
    palette: ImmutableList<Color>,
    stackMix: Float,
    radiusPx: Float,
    maxBarW: Float,
    groupGapPx: Float,
    baseAlpha: Float,
    startSeries: Int,
    perSeriesAlpha: Boolean,
    applySelection: Boolean,
    frame: CartesianFrame,
    values: Array<FloatArray>?,
) {
    val seriesCount = snapshot.values.size
    val count = snapshot.count
    if (seriesCount == 0 || count == 0) return

    val band = geo.band
    val singleW = (band * SingleWidthRatio).coerceIn(MinBarPx, maxBarW)
    val groupSpan = if (seriesCount == 1) {
        singleW
    } else {
        (band * GroupWidthRatio).coerceIn(MinBarPx * seriesCount, maxBarW * seriesCount)
    }
    val innerGap = if (seriesCount <= 1) 0f else min(groupGapPx, groupSpan * 0.12f / (seriesCount - 1))
    val groupedW = if (seriesCount <= 1) singleW else ((groupSpan - innerGap * (seriesCount - 1)) / seriesCount).coerceAtLeast(1.5f)
    val baseY = geo.y(0f).coerceIn(geo.top, geo.bottom)
    val g = frame.g

    for (i in 0 until count) {
        val alpha = (if (applySelection) baseAlpha * frame.selectionAlpha(i) else baseAlpha).coerceIn(0f, 1f)
        if (alpha <= 0.003f) continue

        val cx = geo.centerX(i)
        var lastPosSeries = -1
        var lastNegSeries = -1
        if (stackMix > 0.001f) {
            for (s in 0 until seriesCount) {
                val v = if (values != null) values[s][i] else frame.transition.value(s, i, g)
                if (v > ValueEps) lastPosSeries = s
                if (v < -ValueEps) lastNegSeries = s
            }
        }

        var posAcc = 0f
        var negAcc = 0f
        val groupStart = cx - groupSpan * 0.5f

        for (s in 0 until seriesCount) {
            val v = if (values != null) values[s][i] else frame.transition.value(s, i, g)
            if (abs(v) <= ValueEps) continue
            if (s < startSeries) {
                if (stackMix > 0.001f) {
                    if (v >= 0f) posAcc += v else negAcc += v
                }
                continue
            }
            val seriesAlpha = if (perSeriesAlpha) frame.transition.seriesAlpha(s, frame.p) else 1f
            val barAlpha = (alpha * seriesAlpha).coerceIn(0f, 1f)
            if (barAlpha <= 0.003f) {
                if (stackMix > 0.001f) {
                    if (v >= 0f) posAcc += v else negAcc += v
                }
                continue
            }

            val slotIndex = if (geo.rtl) seriesCount - 1 - s else s
            val gLeft = groupStart + slotIndex * (groupedW + innerGap)
            val gRight = gLeft + groupedW
            val gTop: Float
            val gBottom: Float
            if (v >= 0f) {
                gTop = geo.y(v)
                gBottom = baseY
            } else {
                gTop = baseY
                gBottom = geo.y(v)
            }

            val left: Float
            val right: Float
            val top: Float
            val bottom: Float
            val roundOuter: Float

            if (stackMix <= 0.001f) {
                left = gLeft
                right = gRight
                top = gTop
                bottom = gBottom
                roundOuter = radiusPx
            } else {
                val sLeft = cx - singleW * 0.5f
                val sRight = cx + singleW * 0.5f
                val sTop: Float
                val sBottom: Float
                val isOuter: Boolean
                if (v >= 0f) {
                    val nextPos = posAcc + v
                    sTop = geo.y(nextPos)
                    sBottom = geo.y(posAcc)
                    posAcc = nextPos
                    isOuter = s == lastPosSeries
                } else {
                    val nextNeg = negAcc + v
                    sTop = geo.y(negAcc)
                    sBottom = geo.y(nextNeg)
                    negAcc = nextNeg
                    isOuter = s == lastNegSeries
                }
                val sCorner = if (isOuter) radiusPx else 0f
                if (stackMix >= 0.999f) {
                    left = sLeft
                    right = sRight
                    top = sTop
                    bottom = sBottom
                    roundOuter = sCorner
                } else {
                    left = lerp(gLeft, sLeft, stackMix)
                    right = lerp(gRight, sRight, stackMix)
                    top = lerp(gTop, sTop, stackMix)
                    bottom = lerp(gBottom, sBottom, stackMix)
                    roundOuter = lerp(radiusPx, sCorner, stackMix)
                }
            }

            val clampedTop = max(geo.top, min(top, bottom))
            val clampedBottom = min(geo.bottom, max(top, bottom))
            if (clampedBottom - clampedTop < 0.5f || right - left < 0.5f) continue

            val rect = Rect(left, clampedTop, right, clampedBottom)
            val color = snapshot.color(s, i, palette)
            if (v >= 0f) {
                drawG2RoundRect(
                    scratch = scratch,
                    rect = rect,
                    topLeft = roundOuter,
                    topRight = roundOuter,
                    bottomRight = 0f,
                    bottomLeft = 0f,
                    color = color,
                    alpha = barAlpha,
                )
            } else {
                drawG2RoundRect(
                    scratch = scratch,
                    rect = rect,
                    topLeft = 0f,
                    topRight = 0f,
                    bottomRight = roundOuter,
                    bottomLeft = roundOuter,
                    color = color,
                    alpha = barAlpha,
                )
            }
        }
    }
}

/** 单根或堆叠柱占类别带的比例 */
private const val SingleWidthRatio = 0.62f

/** 并排多系列整组占类别带的比例 */
private const val GroupWidthRatio = 0.76f

/** 最小像素宽度，保证密集月份视图每根柱仍清晰可辨 */
private const val MinBarPx = 3f

private const val ValueEps = 1e-4f

/** 宽屏或少量类别时的单柱宽度上限 */
private val MaxBarWidth = 30.dp

/** 并排同组相邻柱间距上限 */
private val GroupInnerGap = 2.dp
