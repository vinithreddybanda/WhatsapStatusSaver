// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.scroll

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import ui.feice.mochi.anim.isReduceMotion

/**
 * 仿 SwiftUI `scrollTransition`：按列表项在视口里的位置算出相位，交给 [transition] 设置图层（缩放、透明度、位移、旋转）。
 *
 * 相位 phase 的含义（和 SwiftUI 的 `.visible` 阈值一致）：
 * - `0`：整项都在可见范围内（identity），不做任何变换
 * - `-1 … 0`：正越过开头一侧的边缘（竖向是上边，横向是开头那边，RTL 下是右边），数值是被挡出去的比例
 * - `0 … 1`：正越过末尾一侧的边缘
 *
 * 挂在 Lazy 列表项的**最外层**（`item { }` 里的第一个可组合项），它的直接父级就是列表视口。
 * 位置在布局阶段（放置时）算，图层参数在同一帧更新，滚动时不重组；Lazy 列表每滚一帧都会重新放置可见项，
 * 所以只支持 LazyColumn / LazyRow / Lazy 网格 / Pager，`Column + verticalScroll` 不会逐帧更新。
 *
 * ```kotlin
 * LazyRow { items(cards) { card ->
 *     Card(Modifier.mochiScrollTransition(Orientation.Horizontal, transition = MochiScrollTransitions.carousel())) { … }
 * } }
 * ```
 *
 * @param orientation 列表的滚动方向
 * @param insets 可见范围的内缩（例如列表上方盖着顶栏时传顶栏高度），越过内缩后的边缘才开始变换
 * @param transition 按相位设置图层；每次调用前图层参数已重置为默认值
 */
public fun Modifier.mochiScrollTransition(
    orientation: Orientation = Orientation.Vertical,
    insets: PaddingValues = PaddingValues(),
    transition: GraphicsLayerScope.(phase: Float) -> Unit,
): Modifier = this then ScrollTransitionElement(orientation, insets, transition)

/** [mochiScrollTransition] 的现成效果，幅度都很克制 */
public object MochiScrollTransitions {
    /**
     * 竖向列表：越过上下边缘时缩小并淡出。
     * @param minScale 完全挡出去时缩到多少
     * @param minAlpha 完全挡出去时的不透明度
     */
    public fun edgeFade(minScale: Float = 0.92f, minAlpha: Float = 0f): GraphicsLayerScope.(Float) -> Unit = { phase ->
        val t = abs(phase).coerceIn(0f, 1f)
        if (t > 0f) {
            val s = 1f + (minScale - 1f) * t
            scaleX = s
            scaleY = s
            alpha = 1f + (minAlpha - 1f) * t
        }
    }

    /**
     * 横向轮播：越过左右边缘时轻微缩小、变淡，朝视口内侧收拢（缩放中心在靠里的那条边上）。
     * @param minScale 完全挡出去时缩到多少
     * @param minAlpha 完全挡出去时的不透明度
     */
    public fun carousel(minScale: Float = 0.9f, minAlpha: Float = 0.6f): GraphicsLayerScope.(Float) -> Unit = { phase ->
        val t = abs(phase).coerceIn(0f, 1f)
        if (t > 0f) {
            val s = 1f + (minScale - 1f) * t
            scaleX = s
            scaleY = s
            alpha = 1f + (minAlpha - 1f) * t
            transformOrigin = TransformOrigin(if (phase < 0f) 1f else 0f, 0.5f)
        }
    }

    /**
     * 轻微视差收拢：越过视口边缘时沿滚动方向朝视口内侧滞留微移，同时伴随轻度缩放与淡出。
     * @param maxOffset 完全挡出去时的最大反向补偿位移
     * @param minScale 完全挡出去时缩到多少
     * @param minAlpha 完全挡出去时的不透明度
     * @param orientation 位移轴向，与列表滚动方向保持一致
     */
    public fun parallax(
        maxOffset: Dp = 20.dp,
        minScale: Float = 0.95f,
        minAlpha: Float = 0.75f,
        orientation: Orientation = Orientation.Horizontal,
    ): GraphicsLayerScope.(Float) -> Unit = { phase ->
        val t = abs(phase).coerceIn(0f, 1f)
        if (t > 0f) {
            val s = 1f + (minScale - 1f) * t
            scaleX = s
            scaleY = s
            alpha = 1f + (minAlpha - 1f) * t
            val shift = -phase.coerceIn(-1f, 1f) * maxOffset.toPx()
            if (orientation == Orientation.Vertical) {
                translationY = shift
            } else {
                translationX = shift
            }
        }
    }
}

/** 按视口算相位。拆出来便于单元测试：start / size 是项的主轴起点和长度，[a, b] 是可见范围 */
internal fun scrollTransitionPhase(start: Float, size: Float, a: Float, b: Float): Float {
    if (size <= 0f || b <= a) return 0f
    val leading = (a - start).coerceAtLeast(0f)
    val trailing = (start + size - b).coerceAtLeast(0f)
    return ((trailing - leading) / size).coerceIn(-1f, 1f)
}

private class ScrollTransitionElement(
    val orientation: Orientation,
    val insets: PaddingValues,
    val transition: GraphicsLayerScope.(Float) -> Unit,
) : ModifierNodeElement<ScrollTransitionNode>() {
    override fun create(): ScrollTransitionNode = ScrollTransitionNode(orientation, insets, transition)

    override fun update(node: ScrollTransitionNode) {
        node.orientation = orientation
        node.insets = insets
        if (node.transition !== transition) {
            node.transition = transition
            node.forceLayer = true
        }
    }

    override fun equals(other: Any?): Boolean = other is ScrollTransitionElement &&
        other.orientation == orientation &&
        other.insets == insets &&
        other.transition === transition

    override fun hashCode(): Int = (orientation.hashCode() * 31 + insets.hashCode()) * 31 + transition.hashCode()

    override fun InspectorInfo.inspectableProperties() {
        name = "mochiScrollTransition"
        properties["orientation"] = orientation
        properties["insets"] = insets
    }
}

private class ScrollTransitionNode(
    var orientation: Orientation,
    var insets: PaddingValues,
    var transition: GraphicsLayerScope.(Float) -> Unit,
) : Modifier.Node(),
    LayoutModifierNode,
    CompositionLocalConsumerModifierNode {
    private var phase = 0f
    private var appliedPhase = Float.NaN
    var forceLayer = false

    // 图层块只在换了实例时才重新执行：相位变了就在两个固定实例间切换，同一帧更新图层，又不每帧分配新 lambda
    private var useA = true
    private val blockA: GraphicsLayerScope.() -> Unit = { transition(phase) }
    private val blockB: GraphicsLayerScope.() -> Unit = { transition(phase) }

    override val shouldAutoInvalidate: Boolean get() = false

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val direction = layoutDirection
        val density: Density = this
        return layout(placeable.width, placeable.height) {
            phase = if (isReduceMotion()) {
                0f
            } else {
                coordinates?.let { computePhase(it, placeable.width, placeable.height, direction, density) } ?: 0f
            }
            if (phase != appliedPhase || forceLayer) {
                appliedPhase = phase
                forceLayer = false
                useA = !useA
            }
            placeable.placeWithLayer(0, 0, layerBlock = if (useA) blockA else blockB)
        }
    }

    private fun computePhase(coords: LayoutCoordinates, w: Int, h: Int, direction: LayoutDirection, density: Density): Float {
        val parent = coords.parentLayoutCoordinates ?: return 0f
        if (!parent.isAttached || !coords.isAttached) return 0f
        val pos = parent.localPositionOf(coords, Offset.Zero)
        val vertical = orientation == Orientation.Vertical
        val rtl = direction == LayoutDirection.Rtl
        val viewport = if (vertical) parent.size.height.toFloat() else parent.size.width.toFloat()
        val startInset: Float
        val endInset: Float
        with(density) {
            if (vertical) {
                startInset = insets.calculateTopPadding().toPx()
                endInset = insets.calculateBottomPadding().toPx()
            } else {
                // 在视觉坐标里算（左 → 右），最后按 RTL 翻转相位
                startInset = insets.calculateLeftPadding(direction).toPx()
                endInset = insets.calculateRightPadding(direction).toPx()
            }
        }
        val start = if (vertical) pos.y else pos.x
        val size = if (vertical) h.toFloat() else w.toFloat()
        val p = scrollTransitionPhase(start, size, startInset, viewport - endInset)
        return if (!vertical && rtl) -p else p
    }
}
