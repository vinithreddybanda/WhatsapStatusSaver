// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.scroll

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import ui.feice.mochi.anim.isReduceMotion
import ui.feice.mochi.effect.glass.GlassScrollWhile
import ui.feice.mochi.effect.overscroll.MochiOverscrollEffect
import ui.feice.mochi.utils.smoothstep

/**
 * 顶部弹性头图的默认尺寸、视差系数与顶栏联动参数。
 */
public object MochiStretchyHeaderDefaults {
    /** 头图的默认基准高度 */
    public val Height: Dp = 280.dp

    /** 向上正常滚动时的默认视差系数：`0f` = 1:1 随列表滚动，`0.5f` = 半速视差上移，`1f` = 钉在顶部被下方内容遮盖 */
    public const val ParallaxRatio: Float = 0.5f

    /** 头图底边接近顶栏下沿时，顶栏标题与滚动边缘渐隐平滑浮现的过渡距离 */
    public val BarFadeSpan: Dp = 36.dp

    /**
     * 生成供 [ui.feice.mochi.navigation.MochiTitleBar] 的 `titleProgress` / `backgroundProgress`
     * 与 [ui.feice.mochi.effect.mask.mochiScrollEdgeBlur] 的 `alpha` 共用的进度函数：
     * 头图展开覆盖顶栏时返回 `0f`，头图底边滚入距 [barBottom] 剩余 [fadeSpan] 的区间内平滑升至 `1f`。
     *
     * 只在绘制与图层阶段读取滚动状态，滚动期间零重组。
     *
     * @param state 绑定在 [MochiStretchyHeader] 上的状态实例
     * @param barBottom 顶栏下沿距滚动容器顶边的距离（全屏边到边布局下通常为状态栏高度 + 顶栏高度）
     * @param fadeSpan 从开始淡入到完全显现的滚动距离
     */
    @Composable
    public fun barProgress(state: MochiStretchyHeaderState, barBottom: Dp, fadeSpan: Dp = BarFadeSpan): () -> Float {
        state.ObserveGlassScroll()
        val density = LocalDensity.current
        val bottomPx = with(density) { barBottom.toPx() }
        val spanPx = with(density) { fadeSpan.toPx().coerceAtLeast(1f) }
        return remember(state, bottomPx, spanPx) {
            {
                if (state.isPastHeader) {
                    1f
                } else {
                    val h = state.heightPx
                    if (h <= 0f) {
                        0f
                    } else {
                        val end = (h - bottomPx).coerceAtLeast(1f)
                        val start = (end - spanPx).coerceAtLeast(0f)
                        smoothstep(start, end, state.scrollPx)
                    }
                }
            }
        }
    }
}

/**
 * [MochiStretchyHeader] 的实时几何与折叠进度状态。
 *
 * 所有像素属性与进度回调均由快照状态驱动，设计为在 `layout`、`graphicsLayer` 或 `draw` 阶段读取，避免滚动期间触发重组。
 * 绑定 [LazyListState] 或 [ScrollState] 后，即使头图项在懒加载列表中已滚出屏幕被回收，折叠进度仍保持在 `1f`。
 */
@Stable
public class MochiStretchyHeaderState internal constructor(
    private val listState: LazyListState? = null,
    private val scrollState: ScrollState? = null,
    private val headerIndex: Int = 0,
) {
    internal var measuredHeightPx by mutableFloatStateOf(0f)
    internal var measuredScrollPx by mutableFloatStateOf(0f)
    internal var measuredPullPx by mutableFloatStateOf(0f)
    internal var attached by mutableStateOf(false)

    private val pastHeaderState = if (listState != null) {
        derivedStateOf { listState.firstVisibleItemIndex > headerIndex }
    } else {
        null
    }

    internal val isPastHeader: Boolean
        get() = pastHeaderState?.value == true || (!attached && measuredHeightPx > 0f && measuredScrollPx >= measuredHeightPx * 0.5f)

    /** 头图实测基准高度（px） */
    public val heightPx: Float get() = measuredHeightPx

    /** 当前下拉越界拉伸距离（px，`>= 0f`） */
    public val pullPx: Float get() = measuredPullPx

    /** 当前向上滚过的距离（px，`>= 0f`） */
    public val scrollPx: Float
        get() {
            if (pastHeaderState?.value == true) return measuredHeightPx.coerceAtLeast(1f)
            if (scrollState != null) return scrollState.value.toFloat().coerceAtLeast(0f)
            if (listState != null) {
                val idx = listState.firstVisibleItemIndex
                if (idx < headerIndex) return 0f
                if (idx == headerIndex) {
                    return max(listState.firstVisibleItemScrollOffset.toFloat(), measuredScrollPx).coerceAtLeast(0f)
                }
            }
            return if (!attached && measuredScrollPx > 0f) measuredHeightPx.coerceAtLeast(measuredScrollPx) else measuredScrollPx
        }

    /**
     * 计算当前折叠进度（`0f` = 展开停在顶部，`1f` = 滚过头图可见底边）。
     *
     * @param collapsedInsetPx 折叠终点的顶部预留像素高度（例如顶栏底边位置）；默认 `0f` 表示整张头图滚出视口顶边时到达 `1f`
     */
    public fun collapseProgress(collapsedInsetPx: Float = 0f): Float {
        if (isPastHeader) return 1f
        val h = measuredHeightPx
        if (h <= 0f) return 0f
        val span = (h - collapsedInsetPx).coerceAtLeast(1f)
        return (scrollPx / span).coerceIn(0f, 1f)
    }

    /** 折叠进度回调（`0f` = 展开，`1f` = 滚过头图底边），可直接传给顶栏或遮罩的绘制阶段参数 */
    public val progress: () -> Float = { collapseProgress(0f) }

    @Composable
    internal fun ObserveGlassScroll() {
        when {
            listState != null -> GlassScrollWhile(listState) { listState.isScrollInProgress }
            scrollState != null -> GlassScrollWhile(scrollState) { scrollState.isScrollInProgress }
        }
    }
}

/**
 * 创建并记住与 [LazyListState] 绑定的 [MochiStretchyHeaderState]。
 *
 * @param listState 宿主 `LazyColumn` 的滚动状态
 * @param headerIndex 头图在列表中的项索引，默认第 `0` 项
 */
@Composable
public fun rememberMochiStretchyHeaderState(listState: LazyListState, headerIndex: Int = 0): MochiStretchyHeaderState =
    remember(listState, headerIndex) {
        MochiStretchyHeaderState(listState = listState, headerIndex = headerIndex)
    }

/**
 * 创建并记住与 [ScrollState] 绑定的 [MochiStretchyHeaderState]。
 *
 * @param scrollState 宿主 `verticalScroll` 容器的滚动状态
 */
@Composable
public fun rememberMochiStretchyHeaderState(scrollState: ScrollState): MochiStretchyHeaderState =
    remember(scrollState) { MochiStretchyHeaderState(scrollState = scrollState) }

/**
 * 创建并记住仅依赖实测视口坐标的 [MochiStretchyHeaderState]。
 */
@Composable
public fun rememberMochiStretchyHeaderState(): MochiStretchyHeaderState = remember { MochiStretchyHeaderState() }

/**
 * 仿 iOS App Store / Apple Music 专辑详情页的顶部弹性头图容器，作为 `LazyColumn` 首项或 `Column(Modifier.verticalScroll(...))` 首项放置：
 *
 * - **下拉越界拉伸**：顶边锚定在滚动视口顶边，可见高度随越界下拉距离实时增加，背景内容以底边中心为原点等比放大（`scale >= 1f`），
 *   严丝合缝填满顶部空隙且不与下方内容脱开；在 [ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll] 下无需手动传递越界实例即可自动联动，
 *   开启系统「减弱动态效果」时自动停用放大与视差。
 * - **上滑视差与裁切**：向上正常滚动时，背景内容按 [parallaxRatio] 平滑滞后上移并在头图底边整齐裁切，不侵入下方分组卡片边距；
 *   可选的 [overlay] 前景插槽（如底部标题、简介与操作按钮）保持 `1:1` 原始字号贴合底边随列表移动，不被放大变形或视差裁切。
 * - **顶栏联动**：配合 [rememberMochiStretchyHeaderState] 与 [MochiStretchyHeaderDefaults.barProgress]，可在零重组前提下驱动
 *   [ui.feice.mochi.navigation.MochiTitleBar] 的标题显隐与滚动边缘模糊。
 *
 * @param modifier 应用于头图外层容器的修饰符
 * @param height 头图未拉伸时的基准高度
 * @param state 可选状态对象，用于向外暴露折叠进度与拉伸读数
 * @param overscroll 可选的显式越界回弹实例；为 `null` 时自动从滚动视口坐标差读取 `ProvideMochiOverscroll` 的越界位移
 * @param parallaxRatio 向上正常滚动时的视差系数（`0f..1f`）
 * @param contentAlignment 背景 [content] 在容器内的对齐方式
 * @param overlay 可选的前景叠加层（保持 `1:1` 字号与位置，不随背景放大或视差偏移）
 * @param content 可拉伸与视差移动的背景媒体内容（例如铺满容器的 `Image(..., contentScale = ContentScale.Crop)`）
 */
@Composable
public fun MochiStretchyHeader(
    modifier: Modifier = Modifier,
    height: Dp = MochiStretchyHeaderDefaults.Height,
    state: MochiStretchyHeaderState? = null,
    overscroll: MochiOverscrollEffect? = null,
    parallaxRatio: Float = MochiStretchyHeaderDefaults.ParallaxRatio,
    contentAlignment: Alignment = Alignment.Center,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val anchor = remember { StretchyAnchor() }
    Box(
        modifier = modifier
            .then(StretchyAnchorElement(anchor, state))
            .fillMaxWidth()
            .height(height),
    ) {
        Box(
            modifier = Modifier
                .then(StretchyHeaderElement(state = state, overscroll = overscroll, parallaxRatio = parallaxRatio, anchor = anchor))
                .fillMaxSize(),
            contentAlignment = contentAlignment,
            content = content,
        )
        overlay?.invoke(this)
    }
}

/**
 * 将任意头图表面变为下拉弹性拉伸、上滑视差移动的修饰符。
 * 放在头图元素尺寸修饰符（如 `fillMaxWidth().height(...)`）的外侧，并使该元素作为滚动容器的首项。
 *
 * @param state 可选状态对象，用于向外暴露折叠进度与拉伸读数
 * @param overscroll 可选的显式越界回弹实例；为 `null` 时自动从滚动视口坐标差读取越界位移
 * @param parallaxRatio 向上正常滚动时的视差系数（`0f..1f`）
 */
public fun Modifier.mochiStretchyHeader(
    state: MochiStretchyHeaderState? = null,
    overscroll: MochiOverscrollEffect? = null,
    parallaxRatio: Float = MochiStretchyHeaderDefaults.ParallaxRatio,
): Modifier = this then StretchyHeaderElement(state = state, overscroll = overscroll, parallaxRatio = parallaxRatio, anchor = null)

/** 有 [MochiStretchyHeader.overlay] 时挂在外层 Box 上直接读取视口相对坐标，避免内层被外层 Box 的尺寸节点挡住 */
internal class StretchyAnchor {
    var pullPx: Float = 0f
    var scrollUpPx: Float = 0f
    var onInvalidate: (() -> Unit)? = null
}

private data class StretchyAnchorElement(val anchor: StretchyAnchor, val state: MochiStretchyHeaderState?) :
    ModifierNodeElement<StretchyAnchorNode>() {
    override fun create(): StretchyAnchorNode = StretchyAnchorNode(anchor, state)

    override fun update(node: StretchyAnchorNode) {
        node.anchor = anchor
        node.state = state
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "mochiStretchyAnchor"
    }
}

private class StretchyAnchorNode(var anchor: StretchyAnchor, var state: MochiStretchyHeaderState?) :
    Modifier.Node(),
    GlobalPositionAwareModifierNode {
    override fun onAttach() {
        state?.attached = true
    }

    override fun onDetach() {
        state?.attached = false
        anchor.pullPx = 0f
        state?.measuredPullPx = 0f
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (!coordinates.isAttached) return
        val viewport = findScrollViewport(coordinates) ?: return
        if (!viewport.isAttached) return
        val y = viewport.localPositionOf(coordinates, Offset.Zero).y
        val nextPull = y.coerceAtLeast(0f)
        val nextScroll = (-y).coerceAtLeast(0f)
        val h = coordinates.size.height.toFloat()
        state?.let { s ->
            if (h > 0f && s.measuredHeightPx != h) s.measuredHeightPx = h
            if (abs(s.measuredPullPx - nextPull) > 0.05f) s.measuredPullPx = nextPull
            if (abs(s.measuredScrollPx - nextScroll) > 0.05f) s.measuredScrollPx = nextScroll
        }
        if (abs(anchor.pullPx - nextPull) > 0.05f || abs(anchor.scrollUpPx - nextScroll) > 0.05f) {
            anchor.pullPx = nextPull
            anchor.scrollUpPx = nextScroll
            anchor.onInvalidate?.invoke()
        }
    }
}

private data class StretchyHeaderElement(
    val state: MochiStretchyHeaderState?,
    val overscroll: MochiOverscrollEffect?,
    val parallaxRatio: Float,
    val anchor: StretchyAnchor?,
) : ModifierNodeElement<StretchyHeaderNode>() {
    override fun create(): StretchyHeaderNode = StretchyHeaderNode(state, overscroll, parallaxRatio, anchor)

    override fun update(node: StretchyHeaderNode) {
        node.update(state, overscroll, parallaxRatio, anchor)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "mochiStretchyHeader"
        properties["parallaxRatio"] = parallaxRatio
    }
}

private class StretchyHeaderNode(
    private var state: MochiStretchyHeaderState?,
    private var overscroll: MochiOverscrollEffect?,
    private var parallaxRatio: Float,
    private var anchor: StretchyAnchor?,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {
    private var localPullPx = 0f
    private var localScrollUpPx = 0f
    private var contentLayer: GraphicsLayer? = null

    private val invalidateCallback: () -> Unit = {
        if (isAttached) invalidateDraw()
    }

    fun update(state: MochiStretchyHeaderState?, overscroll: MochiOverscrollEffect?, parallaxRatio: Float, anchor: StretchyAnchor?) {
        if (this.anchor !== anchor) {
            this.anchor?.onInvalidate = null
            this.anchor = anchor
            if (isAttached) anchor?.onInvalidate = invalidateCallback
        }
        if (this.state !== state) {
            this.state?.attached = false
            this.state = state
            if (isAttached && anchor == null) state?.attached = true
        }
        this.overscroll = overscroll
        this.parallaxRatio = parallaxRatio
        invalidateDraw()
    }

    override fun onAttach() {
        anchor?.onInvalidate = invalidateCallback
        if (anchor == null) state?.attached = true
    }

    override fun onDetach() {
        if (anchor?.onInvalidate === invalidateCallback) anchor?.onInvalidate = null
        if (anchor == null) {
            state?.attached = false
            state?.measuredPullPx = 0f
        }
        localPullPx = 0f
        contentLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        contentLayer = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (anchor != null || !coordinates.isAttached) return
        val viewport = findScrollViewport(coordinates) ?: return
        if (!viewport.isAttached) return
        val y = viewport.localPositionOf(coordinates, Offset.Zero).y
        val nextPull = y.coerceAtLeast(0f)
        val nextScroll = (-y).coerceAtLeast(0f)
        val h = coordinates.size.height.toFloat()
        state?.let { s ->
            if (h > 0f && s.measuredHeightPx != h) s.measuredHeightPx = h
            if (abs(s.measuredPullPx - nextPull) > 0.05f) s.measuredPullPx = nextPull
            if (abs(s.measuredScrollPx - nextScroll) > 0.05f) s.measuredScrollPx = nextScroll
        }
        if (abs(localPullPx - nextPull) > 0.05f || abs(localScrollUpPx - nextScroll) > 0.05f) {
            localPullPx = nextPull
            localScrollUpPx = nextScroll
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            drawContent()
            return
        }
        state?.let { s ->
            if (s.measuredHeightPx != h) s.measuredHeightPx = h
        }
        val explicitPull = overscroll?.offset?.y?.coerceAtLeast(0f) ?: 0f
        val measuredPull = anchor?.pullPx ?: localPullPx
        val scrollUp = anchor?.scrollUpPx ?: localScrollUpPx
        val pull = if (scrollUp <= 0.5f) max(measuredPull, explicitPull) else 0f
        if (explicitPull > measuredPull) {
            state?.let { s ->
                if (abs(s.measuredPullPx - pull) > 0.05f) s.measuredPullPx = pull
            }
        }

        if (isReduceMotion()) {
            drawContent()
            return
        }

        val ratio = parallaxRatio.coerceIn(0f, 1f)
        val stretching = pull > 0.05f
        val parallaxShift = if (!stretching && scrollUp > 0.05f && ratio > 0f) scrollUp * ratio else 0f
        if (!stretching && parallaxShift <= 0.05f) {
            drawContent()
            return
        }

        val intW = w.roundToInt().coerceAtLeast(1)
        val intH = h.roundToInt().coerceAtLeast(1)
        val layer = contentLayer ?: requireGraphicsContext().createGraphicsLayer().also { contentLayer = it }
        layer.record(IntSize(intW, intH)) {
            this@draw.drawContent()
        }
        if (stretching) {
            val s = (h + pull) / h
            layer.pivotOffset = Offset(w / 2f, h)
            layer.scaleX = s
            layer.scaleY = s
            layer.translationY = 0f
            // 顶边延伸至 -pull（对应滚动视口顶边 0），底边贴紧 h（对应视口 h + pull），左右对齐容器边界
            clipRect(left = 0f, top = -pull, right = w, bottom = h) {
                drawLayer(layer)
            }
        } else {
            layer.pivotOffset = Offset(w / 2f, h / 2f)
            layer.scaleX = 1f
            layer.scaleY = 1f
            layer.translationY = parallaxShift
            // 底边在 h 处裁齐，防止半速视差下移的画面渗入下方分组列表的圆角与水平留白
            clipRect(left = 0f, top = 0f, right = w, bottom = h) {
                drawLayer(layer)
            }
        }
    }
}

/**
 * 向上查找滚动视口外框坐标（位于 `OffsetOverscrollEffect` 与 `ScrollNode` 外侧的 `outerCoordinator`）：
 * 滚动容器自身必挂有裁切与越界 `LayoutModifierNode`（`inner !== outer`），而无修饰符的包裹 `Box` / `Column` 满足 `inner === outer`。
 */
private fun findScrollViewport(coords: LayoutCoordinates): LayoutCoordinates? {
    var cur = coords
    repeat(4) {
        val outer = cur.parentCoordinates ?: return cur.parentLayoutCoordinates
        val inner = cur.parentLayoutCoordinates
        if (inner !== outer) return outer
        cur = outer
    }
    return coords.parentCoordinates ?: coords.parentLayoutCoordinates
}
