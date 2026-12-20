// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.chart

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList

/**
 * 图表里的一个数据点：横轴类别 [label] + 数值 [value]。
 *
 * @param label 类别名，横轴标签、选择气泡和无障碍描述都用它
 * @param value 数值；NaN 按 0 处理
 * @param color 只给这一个点换颜色（柱状图的某根柱子、环形图的某个扇区），[Color.Unspecified] = 跟系列或调色板
 */
@Immutable
public data class MochiChartPoint(val label: String, val value: Float, val color: Color = Color.Unspecified)

/**
 * 一个数据系列。多个系列按下标对齐（第 i 个点属于同一个类别），横轴标签取第一个系列的。
 *
 * @param name 系列名，多系列时显示在选择气泡里，也会读给无障碍服务
 * @param color 系列颜色，[Color.Unspecified] = 按顺序取 [MochiChartColors.palette]
 */
@Immutable
public data class MochiChartSeries(val name: String, val points: ImmutableList<MochiChartPoint>, val color: Color = Color.Unspecified)

/** 多个系列的柱子怎么摆（对应 Swift Charts 的 `position(by:)` 与默认堆叠） */
public enum class MochiBarArrangement {
    /** 同一类别的柱子并排 */
    Grouped,

    /** 同一类别的柱子从基线往上叠成一根，只有最上面一段带圆角 */
    Stacked,
}
