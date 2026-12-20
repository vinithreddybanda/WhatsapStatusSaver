// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.scroll

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import ui.feice.mochi.effect.overscroll.MochiOverscrollEffect
import ui.feice.mochi.shape.MochiCapsule

/**
 * 滚动指示器在视口主轴方向上的像素几何结果（起点与长度打包为单个 `Long`，绘制阶段零对象分配）。
 */
@JvmInline
public value class MochiScrollIndicatorGeometry internal constructor(private val packed: Long) {
    /** 指示器沿视口主轴的物理起点坐标（竖向为 `top`，横向为 `left`）。 */
    public val startPx: Float get() = Float.fromBits((packed ushr 32).toInt())

    /** 指示器沿视口主轴的像素长度。 */
    public val lengthPx: Float get() = Float.fromBits(packed.toInt())

    /** 指示器沿视口主轴的物理终点坐标（`startPx + lengthPx`）。 */
    public val endPx: Float get() = startPx + lengthPx

    /** 当前是否需要绘制（`lengthPx > 0f`）。 */
    public val isVisible: Boolean get() = lengthPx > 0f

    /** 提供轨道不足以显示指示器时的空几何。 */
    public companion object {
        /** 不可见空几何（内容未超出视口或轨道空间不足）。 */
        public val Empty: MochiScrollIndicatorGeometry = MochiScrollIndicatorGeometry(0L)

        internal fun of(start: Float, length: Float): MochiScrollIndicatorGeometry = MochiScrollIndicatorGeometry(
            (start.toRawBits().toLong() shl 32) or (length.toRawBits().toLong() and 0xffffffffL),
        )
    }
}

/**
 * 按平台滚动条公式计算局部视口内的滚动指示器物理像素位置与长度：
 * - 可见比例 `viewport / content > 0.99` 时不显示，返回 [MochiScrollIndicatorGeometry.Empty]；
 * - [overscrollPx] 为内容的实际越界平移像素（向下 / 向右为正，向上 / 向左为负），越过边界时将胶囊长度压短至不低于 [minimumOverscrollLengthPx]；
 * - [reverseAxis] 仅在横向 RTL 布局下镜像主轴起点，返回物理 `top` / `left` 坐标。
 */
public fun calculateMochiScrollIndicator(
    viewportSizePx: Float,
    contentSizePx: Float,
    scrollOffsetPx: Float,
    overscrollPx: Float = 0f,
    density: Float = 1f,
    startInsetPx: Float = 3f * density,
    endInsetPx: Float = 3f * density,
    reverseAxis: Boolean = false,
    minimumLengthPx: Float = 36f * density,
    minimumOverscrollLengthPx: Float = 7f * density,
): MochiScrollIndicatorGeometry {
    if (!viewportSizePx.isFinite() || !contentSizePx.isFinite() || !scrollOffsetPx.isFinite() ||
        !overscrollPx.isFinite() || !density.isFinite() || density <= 0f ||
        !startInsetPx.isFinite() || !endInsetPx.isFinite() ||
        !minimumLengthPx.isFinite() || !minimumOverscrollLengthPx.isFinite() ||
        viewportSizePx <= 0f || contentSizePx <= 0f ||
        minimumLengthPx < 0f || minimumOverscrollLengthPx < 0f
    ) {
        return MochiScrollIndicatorGeometry.Empty
    }

    val viewport = viewportSizePx.toDouble()
    val content = contentSizePx.toDouble()
    val fraction = min(viewport / content, 1.0)
    if (fraction > 0.99) return MochiScrollIndicatorGeometry.Empty
    val insetStart = max(0.0, startInsetPx.toDouble())
    val insetEnd = max(0.0, endInsetPx.toDouble())
    val track = viewport - insetStart - insetEnd
    if (track <= 0.0) return MochiScrollIndicatorGeometry.Empty

    val range = content - viewport
    val logicalTranslation = if (reverseAxis) -overscrollPx.toDouble() else overscrollPx.toDouble()
    val offset = scrollOffsetPx.toDouble().coerceIn(0.0, range) - logicalTranslation
    val base = max(minimumLengthPx.toDouble(), roundPixel(fraction * track)).coerceAtMost(track)
    val overrun = when {
        offset < 0.0 -> -offset
        offset > range -> offset - range
        else -> 0.0
    }
    val length = if (overrun == 0.0) {
        base
    } else {
        max(min(minimumOverscrollLengthPx.toDouble(), base), base - overrun)
    }
    var position = roundPixel(insetStart + (track - base) * (offset / range))
    if (offset > range) position += overrun
    position = position.coerceIn(insetStart, viewport - insetEnd - length)
    if (reverseAxis) position = viewport - position - length
    return MochiScrollIndicatorGeometry.of(position.toFloat(), length.toFloat())
}

private fun roundPixel(value: Double): Double = if (value >= 0.0) floor(value + 0.5) else -floor(abs(value) + 0.5)

/**
 * 滚动指示器在绘制与拖拽阶段按帧读取的度量源。
 */
public interface MochiScrollIndicatorMetrics {
    /** 视口沿主轴方向的像素尺寸；尚未完成测量时返回 `Int.MAX_VALUE`。 */
    public val viewportSize: Int

    /** 内容总长（含两端 `contentPadding`）的像素尺寸；尚未就绪时返回 `Int.MAX_VALUE`。 */
    public val contentSize: Int

    /** 自视觉起点的有界滚动像素偏移；尚未就绪时返回 `Int.MAX_VALUE`。 */
    public val scrollOffset: Int
}

/**
 * 滚动指示器的几何尺寸、显隐时序与长按拖拽参数（对齐 UIKit `UIScrollView` 指标）。
 *
 * @param shape 指示器轮廓形状，默认采用 [MochiCapsule] G2 连续胶囊，随粗细展宽实时保持半圆端头
 * @param color 指示器颜色；为 [Color.Unspecified] 时跟随当前主题 `onSurface` 乘以 [MochiScrollIndicatorDefaults.Alpha]
 * @param thickness 常规滚动时的指示器粗细
 * @param expandedThickness 长按抓住直接拖拽时的展宽粗细
 * @param startPadding 轨道起始端留白（竖向为顶部，横向为阅读方向起始端）
 * @param endPadding 轨道末尾端留白
 * @param edgePadding 指示器与所贴视口边缘之间的间隙
 * @param insets 四边独立覆盖边距；非 `null` 时直接替代 [startPadding]、[endPadding] 与 [edgePadding]
 * @param minimumLength 常规滚动时的最短胶囊长度
 * @param minimumOverscrollLength 越界拉动压短时的最短胶囊长度
 * @param fadeInMillis 开始滚动时的淡入时长（毫秒，`0` 表示立即显示）
 * @param fadeOutMillis 空闲超时后的淡出时长（毫秒）
 * @param autoHideMillis 停止滚动并静置多久后开始淡出（毫秒）
 * @param draggable 是否允许长按可见滑块直接拖拽定位内容
 * @param longPressMillis 按住可见滑块触发直接拖拽的静止时长（毫秒）
 * @param dragHitSlop 围绕可见滑块外扩的触摸命中容差（空白轨道不拦截点击）
 */
@Immutable
public data class MochiScrollIndicatorSpec(
    val shape: Shape = MochiScrollIndicatorDefaults.Shape,
    val color: Color = Color.Unspecified,
    val thickness: Dp = MochiScrollIndicatorDefaults.Thickness,
    val expandedThickness: Dp = MochiScrollIndicatorDefaults.ExpandedThickness,
    val startPadding: Dp = MochiScrollIndicatorDefaults.StartPadding,
    val endPadding: Dp = MochiScrollIndicatorDefaults.EndPadding,
    val edgePadding: Dp = MochiScrollIndicatorDefaults.EdgePadding,
    val insets: PaddingValues? = null,
    val minimumLength: Dp = MochiScrollIndicatorDefaults.MinimumLength,
    val minimumOverscrollLength: Dp = MochiScrollIndicatorDefaults.MinimumOverscrollLength,
    val fadeInMillis: Int = MochiScrollIndicatorDefaults.FadeInMillis,
    val fadeOutMillis: Int = MochiScrollIndicatorDefaults.FadeOutMillis,
    val autoHideMillis: Long = MochiScrollIndicatorDefaults.AutoHideMillis,
    val draggable: Boolean = true,
    val longPressMillis: Long = MochiScrollIndicatorDefaults.LongPressMillis,
    val dragHitSlop: Dp = MochiScrollIndicatorDefaults.DragHitSlop,
) {
    init {
        require(thickness.value.isFinite() && thickness.value >= 0f) { "thickness must be finite and non-negative" }
        require(expandedThickness.value.isFinite() && expandedThickness.value >= 0f) {
            "expandedThickness must be finite and non-negative"
        }
        require(startPadding.value.isFinite() && startPadding.value >= 0f) {
            "startPadding must be finite and non-negative"
        }
        require(endPadding.value.isFinite() && endPadding.value >= 0f) {
            "endPadding must be finite and non-negative"
        }
        require(edgePadding.value.isFinite() && edgePadding.value >= 0f) {
            "edgePadding must be finite and non-negative"
        }
        require(minimumLength.value.isFinite() && minimumLength.value >= 0f) {
            "minimumLength must be finite and non-negative"
        }
        require(minimumOverscrollLength.value.isFinite() && minimumOverscrollLength.value >= 0f) {
            "minimumOverscrollLength must be finite and non-negative"
        }
        require(fadeInMillis >= 0 && fadeOutMillis >= 0 && autoHideMillis >= 0L) {
            "Indicator timing must be non-negative"
        }
        require(longPressMillis > 0L) { "longPressMillis must be positive" }
        require(dragHitSlop.value.isFinite() && dragHitSlop.value >= 0f) {
            "dragHitSlop must be finite and non-negative"
        }
    }

    /** 提供多个滚动容器可共用的指示器规格。 */
    public companion object {
        /** 默认滚动指示器规格。 */
        public val Default: MochiScrollIndicatorSpec = MochiScrollIndicatorSpec()
    }
}

/** 滚动指示器默认几何与时序常量（对应 UIKit 点数 1:1 映射 dp）。 */
public object MochiScrollIndicatorDefaults {
    /** 默认胶囊形状（G2 连续曲率）。 */
    public val Shape: Shape = MochiCapsule

    /** 四边等距内缩快捷值。 */
    public val Insets: PaddingValues = PaddingValues(3.dp)

    /** 常规滚动时的指示器粗细。 */
    public val Thickness: Dp = 3.dp

    /** 长按抓住进入直接操控时的展宽粗细。 */
    public val ExpandedThickness: Dp = 8.dp

    /** 轨道起始端默认留白。 */
    public val StartPadding: Dp = 3.dp

    /** 轨道末尾端默认留白。 */
    public val EndPadding: Dp = 3.dp

    /** 指示器距视口贴靠边缘的默认间距。 */
    public val EdgePadding: Dp = 3.dp

    /** 兼容旧命名：同 [EdgePadding]。 */
    public val EdgeInset: Dp = EdgePadding

    /** 可见滑块四周的拖拽命中外扩半径。 */
    public val DragHitSlop: Dp = 12.dp

    /** 常规滚动时的最短胶囊长度。 */
    public val MinimumLength: Dp = 36.dp

    /** 兼容旧命名：同 [MinimumLength]。 */
    public val MinLength: Dp = MinimumLength

    /** 越界拉动压短时的最短胶囊长度。 */
    public val MinimumOverscrollLength: Dp = 7.dp

    /** 兼容旧命名：同 [MinimumOverscrollLength]。 */
    public val CompressedMinLength: Dp = MinimumOverscrollLength

    /** 默认颜色相对主题 `onSurface` 的不透明度。 */
    public const val Alpha: Float = 0.35f

    /** 开始滚动时的淡入时长（毫秒，`0` 表示立即显示）。 */
    public const val FadeInMillis: Int = 0

    /** 静置超时后的淡出时长（毫秒）。 */
    public const val FadeOutMillis: Int = 250

    /** 停止滚动后开始淡出前的保持时长（毫秒）。 */
    public const val AutoHideMillis: Long = 1000L

    /** 兼容旧命名：同 [AutoHideMillis]。 */
    public const val HideDelayMillis: Long = AutoHideMillis

    /** 按住可见滑块触发拖拽所需的静止时长（毫秒）。 */
    public const val LongPressMillis: Long = 250L

    /** 抓住滑块时的粗细展宽时长（毫秒）。 */
    public const val ExpandMillis: Int = 200

    /** 松开滑块时的粗细收回时长（毫秒）。 */
    public const val RetractMillis: Int = 300
}

/**
 * 纯绘制修饰符：不含自动显隐与触摸处理，按帧读取 [metrics]、[overscroll]、[alpha] 与 [expansion] 绘制滚动指示器。
 */
public fun Modifier.drawMochiScrollIndicator(
    metrics: MochiScrollIndicatorMetrics?,
    orientation: Orientation = Orientation.Vertical,
    spec: MochiScrollIndicatorSpec = MochiScrollIndicatorSpec.Default,
    overscroll: () -> Float = ZeroFloat,
    alpha: () -> Float = UnitFloat,
    expansion: () -> Float = ZeroFloat,
): Modifier = this then DrawScrollIndicatorElement(metrics, orientation, spec, overscroll, alpha, expansion)

/**
 * 完整的 iOS 风格滚动指示器（含自动显隐、行高累加精确度量与长按滑块跟手拖拽）：
 * - 挂在静止视口（滚动容器自身修饰符链或同尺寸外框）上，切勿挂在随内容平移的子层上；
 * - [LazyListState] 与 [LazyGridState] 按滚过行的实测主轴尺寸累加前缀偏移，不等高列表不因可见项均值波动而跳变；
 * - 长按可见滑块满 [MochiScrollIndicatorSpec.longPressMillis] 后变粗并触发轻震，沿轨道增量映射拖拽；
 *   传入容器共用的 [overscrollEffect] 时，拖过两端会像手指一样继续拉出橡皮筋越界并在松手后平滑回弹。
 */
public fun Modifier.mochiScrollIndicator(
    state: ScrollableState,
    orientation: Orientation = Orientation.Vertical,
    spec: MochiScrollIndicatorSpec = MochiScrollIndicatorSpec.Default,
    reverseScrolling: Boolean? = null,
    overscroll: (() -> Float)? = null,
    overscrollEffect: OverscrollEffect? = null,
    onDraggingChanged: (Boolean) -> Unit = NoOpDragging,
): Modifier = this then ScrollIndicatorElement(
    state = state,
    orientation = orientation,
    spec = spec,
    extraInsets = null,
    reverseScrolling = reverseScrolling,
    overscroll = overscroll,
    overscrollEffect = overscrollEffect,
    onDraggingChanged = onDraggingChanged,
)

/** [ScrollState] 便捷重载（加在 `verticalScroll` / `horizontalScroll` 之前）。 */
public fun Modifier.mochiScrollIndicator(
    state: ScrollState,
    vertical: Boolean = true,
    insets: PaddingValues = PaddingValues(),
    overscroll: MochiOverscrollEffect? = null,
    interactive: Boolean = true,
    color: Color = Color.Unspecified,
): Modifier = this then ScrollIndicatorElement(
    state = state,
    orientation = if (vertical) Orientation.Vertical else Orientation.Horizontal,
    spec = MochiScrollIndicatorSpec(color = color, draggable = interactive),
    extraInsets = insets,
    reverseScrolling = false,
    overscroll = null,
    overscrollEffect = overscroll,
    onDraggingChanged = NoOpDragging,
)

/** [LazyListState]（`LazyColumn` / `LazyRow`）便捷重载，方向与反向排列自动跟随列表布局。 */
public fun Modifier.mochiScrollIndicator(
    state: LazyListState,
    insets: PaddingValues = PaddingValues(),
    overscroll: MochiOverscrollEffect? = null,
    interactive: Boolean = true,
    color: Color = Color.Unspecified,
): Modifier = this then ScrollIndicatorElement(
    state = state,
    orientation = null,
    spec = MochiScrollIndicatorSpec(color = color, draggable = interactive),
    extraInsets = insets,
    reverseScrolling = null,
    overscroll = null,
    overscrollEffect = overscroll,
    onDraggingChanged = NoOpDragging,
)

/** [LazyGridState]（`LazyVerticalGrid` / `LazyHorizontalGrid`）便捷重载，方向自动跟随网格布局。 */
public fun Modifier.mochiScrollIndicator(
    state: LazyGridState,
    insets: PaddingValues = PaddingValues(),
    overscroll: MochiOverscrollEffect? = null,
    interactive: Boolean = true,
    color: Color = Color.Unspecified,
): Modifier = this then ScrollIndicatorElement(
    state = state,
    orientation = null,
    spec = MochiScrollIndicatorSpec(color = color, draggable = interactive),
    extraInsets = insets,
    reverseScrolling = null,
    overscroll = null,
    overscrollEffect = overscroll,
    onDraggingChanged = NoOpDragging,
)

/** [LazyStaggeredGridState] 便捷重载，方向自动跟随瀑布流布局。 */
public fun Modifier.mochiScrollIndicator(
    state: LazyStaggeredGridState,
    insets: PaddingValues = PaddingValues(),
    overscroll: MochiOverscrollEffect? = null,
    interactive: Boolean = true,
    color: Color = Color.Unspecified,
): Modifier = this then ScrollIndicatorElement(
    state = state,
    orientation = null,
    spec = MochiScrollIndicatorSpec(color = color, draggable = interactive),
    extraInsets = insets,
    reverseScrolling = null,
    overscroll = null,
    overscrollEffect = overscroll,
    onDraggingChanged = NoOpDragging,
)

/** [PagerState] 便捷重载，方向自动跟随分页器布局。 */
public fun Modifier.mochiScrollIndicator(
    state: PagerState,
    insets: PaddingValues = PaddingValues(),
    overscroll: MochiOverscrollEffect? = null,
    interactive: Boolean = true,
    color: Color = Color.Unspecified,
): Modifier = this then ScrollIndicatorElement(
    state = state,
    orientation = null,
    spec = MochiScrollIndicatorSpec(color = color, draggable = interactive),
    extraInsets = insets,
    reverseScrolling = null,
    overscroll = null,
    overscrollEffect = overscroll,
    onDraggingChanged = NoOpDragging,
)

internal class IndicatorInsets(val left: Float, val right: Float, val top: Float, val bottom: Float)

internal fun MochiScrollIndicatorSpec.resolveInsets(
    density: Density,
    direction: LayoutDirection,
    vertical: Boolean,
    extraInsets: PaddingValues? = null,
): IndicatorInsets {
    val override = insets
    val base = if (override != null) {
        with(density) {
            IndicatorInsets(
                left = override.calculateLeftPadding(direction).toPx(),
                right = override.calculateRightPadding(direction).toPx(),
                top = override.calculateTopPadding().toPx(),
                bottom = override.calculateBottomPadding().toPx(),
            )
        }
    } else {
        val start = with(density) { startPadding.toPx() }
        val end = with(density) { endPadding.toPx() }
        val edge = with(density) { edgePadding.toPx() }
        if (vertical) {
            IndicatorInsets(left = edge, right = edge, top = start, bottom = end)
        } else {
            val rtl = direction == LayoutDirection.Rtl
            IndicatorInsets(
                left = if (rtl) end else start,
                right = if (rtl) start else end,
                top = edge,
                bottom = edge,
            )
        }
    }
    if (extraInsets == null) return base
    return with(density) {
        IndicatorInsets(
            left = base.left + extraInsets.calculateLeftPadding(direction).toPx(),
            right = base.right + extraInsets.calculateRightPadding(direction).toPx(),
            top = base.top + extraInsets.calculateTopPadding().toPx(),
            bottom = base.bottom + extraInsets.calculateBottomPadding().toPx(),
        )
    }
}

private val ZeroFloat: () -> Float = { 0f }
private val UnitFloat: () -> Float = { 1f }
private val NoOpDragging: (Boolean) -> Unit = {}

private class DrawScrollIndicatorElement(
    val metrics: MochiScrollIndicatorMetrics?,
    val orientation: Orientation,
    val spec: MochiScrollIndicatorSpec,
    val overscroll: () -> Float,
    val alpha: () -> Float,
    val expansion: () -> Float,
) : ModifierNodeElement<DrawOnlyScrollIndicatorNode>() {
    override fun create(): DrawOnlyScrollIndicatorNode =
        DrawOnlyScrollIndicatorNode(metrics, orientation, spec, overscroll, alpha, expansion)

    override fun update(node: DrawOnlyScrollIndicatorNode) {
        node.update(metrics, orientation, spec, overscroll, alpha, expansion)
    }

    override fun equals(other: Any?): Boolean = other is DrawScrollIndicatorElement &&
        other.metrics == metrics &&
        other.orientation == orientation &&
        other.spec == spec &&
        other.overscroll === overscroll &&
        other.alpha === alpha &&
        other.expansion === expansion

    override fun hashCode(): Int {
        var h = metrics?.hashCode() ?: 0
        h = 31 * h + orientation.hashCode()
        h = 31 * h + spec.hashCode()
        h = 31 * h + overscroll.hashCode()
        h = 31 * h + alpha.hashCode()
        h = 31 * h + expansion.hashCode()
        return h
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "drawMochiScrollIndicator"
        properties["orientation"] = orientation
        properties["spec"] = spec
    }
}

private class ScrollIndicatorElement(
    val state: ScrollableState,
    val orientation: Orientation?,
    val spec: MochiScrollIndicatorSpec,
    val extraInsets: PaddingValues?,
    val reverseScrolling: Boolean?,
    val overscroll: (() -> Float)?,
    val overscrollEffect: OverscrollEffect?,
    val onDraggingChanged: (Boolean) -> Unit,
) : ModifierNodeElement<ScrollIndicatorNode>() {
    override fun create(): ScrollIndicatorNode = ScrollIndicatorNode(
        state = state,
        explicitOrientation = orientation,
        spec = spec,
        extraInsets = extraInsets,
        reverseScrolling = reverseScrolling,
        overscroll = overscroll,
        overscrollEffect = overscrollEffect,
        onDraggingChanged = onDraggingChanged,
    )

    override fun update(node: ScrollIndicatorNode) {
        node.update(
            state = state,
            explicitOrientation = orientation,
            spec = spec,
            extraInsets = extraInsets,
            reverseScrolling = reverseScrolling,
            overscroll = overscroll,
            overscrollEffect = overscrollEffect,
            onDraggingChanged = onDraggingChanged,
        )
    }

    override fun equals(other: Any?): Boolean = other is ScrollIndicatorElement &&
        other.state == state &&
        other.orientation == orientation &&
        other.spec == spec &&
        other.extraInsets == extraInsets &&
        other.reverseScrolling == reverseScrolling &&
        other.overscroll === overscroll &&
        other.overscrollEffect === overscrollEffect &&
        other.onDraggingChanged === onDraggingChanged

    override fun hashCode(): Int {
        var h = state.hashCode()
        h = 31 * h + (orientation?.hashCode() ?: 0)
        h = 31 * h + spec.hashCode()
        h = 31 * h + (extraInsets?.hashCode() ?: 0)
        h = 31 * h + (reverseScrolling?.hashCode() ?: 0)
        h = 31 * h + (overscroll?.hashCode() ?: 0)
        h = 31 * h + (overscrollEffect?.hashCode() ?: 0)
        h = 31 * h + onDraggingChanged.hashCode()
        return h
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "mochiScrollIndicator"
        properties["orientation"] = orientation
        properties["spec"] = spec
        properties["extraInsets"] = extraInsets
    }
}
