// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.content

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.MochiSpringState
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.utils.lerp
import ui.feice.mochi.utils.smoothstep

/** 景深门户模糊转场默认参数。 */
public object MochiBlurPortalDefaults {
    /** 转场峰值模糊半径。 */
    public val MaxBlur: Dp = 14.dp

    /** 远景退后缩放比例。 */
    public const val FarScale: Float = 0.92f

    /** 近景散焦缩放比例。 */
    public const val NearScale: Float = 1.06f
}

/**
 * 双向景深门户模糊转场容器：状态切换时旧内容模糊缩放淡出，新内容从散焦聚拢清晰；支持水平右滑跟手回退。
 *
 * @param targetState 当前目标状态
 * @param modifier 外层修饰符
 * @param forward 为 `true` 时按前进景深（旧层后退缩小、新层由近收束），为 `false` 时按返回景深镜像演进
 * @param maxBlur 隐去端的最大模糊半径
 * @param containerColor 多层交叉期间衬底色，防止半透明叠帧透底
 * @param spec 空间与模糊进度弹簧
 * @param swipeBackEnabled 是否允许水平右滑跟手回退至 [previousState]
 * @param previousState 右滑回退时预览的上一状态
 * @param onSwipeBack 右滑松手越过阈值确认回退时的回调
 * @param contentAlignment 内容对齐方式
 * @param content 状态内容插槽
 */
@Composable
public fun <T> MochiBlurPortal(
    targetState: T,
    modifier: Modifier = Modifier,
    forward: Boolean = true,
    maxBlur: Dp = MochiBlurPortalDefaults.MaxBlur,
    containerColor: Color = MochiDefaults.groupedBackground(),
    spec: FiniteAnimationSpec<Float> = MochiMotionTokens.Page,
    swipeBackEnabled: Boolean = false,
    previousState: T? = null,
    onSwipeBack: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable (T) -> Unit,
) {
    val reduceMotion = mochiReduceMotion()
    val currentForward by rememberUpdatedState(forward)
    val currentSpec by rememberUpdatedState(spec)
    val currentPrevious by rememberUpdatedState(previousState)
    val currentOnSwipeBack by rememberUpdatedState(onSwipeBack)
    val scope = rememberCoroutineScope()

    val slots = remember { mutableStateListOf(PortalSlot(targetState, initial = 1f)) }
    var scrubbing by remember { mutableStateOf(false) }

    LaunchedEffect(targetState, reduceMotion, scrubbing) {
        if (scrubbing) return@LaunchedEffect
        if (reduceMotion) {
            slots.toList().forEach { it.job?.cancel() }
            slots.removeAll { it.key != targetState }
            val active = slots.firstOrNull() ?: PortalSlot(targetState, 1f).also { slots.add(it) }
            active.leaving = false
            active.hiddenScale = 1f
            active.p.snapTo(1f)
            return@LaunchedEffect
        }
        val fwd = currentForward
        val exitHiddenScale = if (fwd) MochiBlurPortalDefaults.FarScale else MochiBlurPortalDefaults.NearScale
        val enterHiddenScale = if (fwd) MochiBlurPortalDefaults.NearScale else MochiBlurPortalDefaults.FarScale

        for (s in slots.toList()) {
            if (s.key == targetState || s.leaving) continue
            if (s.p.value == 1f && s.p.velocity == 0f) s.hiddenScale = exitHiddenScale
            s.settle(scope, slots, false, currentSpec)
        }
        // 中途折返不调换两层的绘制顺序，半透明重叠处不会突然变色。
        val targetSlot = slots.firstOrNull { it.key == targetState } ?: PortalSlot(targetState, 0f).also {
            it.hiddenScale = enterHiddenScale
            slots.add(it)
        }
        targetSlot.settle(scope, slots, true, currentSpec)
    }

    val swipeModifier = if (swipeBackEnabled && previousState != null && onSwipeBack != null) {
        Modifier.pointerInput(targetState, previousState, reduceMotion) {
            val tracker = VelocityTracker()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var overSlop = 0f
                val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    if (over > 0f) {
                        change.consume()
                        overSlop = over
                    }
                } ?: return@awaitEachGesture
                if (overSlop <= 0f) return@awaitEachGesture
                val prevKey = currentPrevious ?: return@awaitEachGesture
                if (prevKey == targetState) return@awaitEachGesture

                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                scrubbing = true

                val curSlot = slots.firstOrNull { it.key == targetState }
                    ?: PortalSlot<T>(targetState, 1f).also { slots.add(it) }

                @Suppress("UNCHECKED_CAST")
                val typedPrev = prevKey as T
                val backSlot = slots.firstOrNull { it.key == typedPrev }
                    ?: PortalSlot<T>(typedPrev, 0f).also { slots.add(0, it) }

                // 只接管两层。连续切换时还没退完的其他层继续离场。
                curSlot.job?.cancel()
                backSlot.job?.cancel()
                val startCurrent = curSlot.p.value
                val startPrevious = backSlot.p.value
                if (startCurrent == 1f) curSlot.hiddenScale = MochiBlurPortalDefaults.NearScale
                if (startPrevious == 0f) backSlot.hiddenScale = MochiBlurPortalDefaults.FarScale

                tracker.resetTracking()
                tracker.addPointerInputChange(down)
                tracker.addPointerInputChange(drag)
                var dx = overSlop

                fun syncScrub() {
                    val delta = dx / widthPx
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        curSlot.p.snapTo((startCurrent - delta).coerceIn(0f, 1f))
                        backSlot.p.snapTo((startPrevious + delta).coerceIn(0f, 1f))
                    }
                }

                fun finish(commit: Boolean, velocity: Float) {
                    scrubbing = false
                    val motion = if (commit) currentSpec else MochiMotionTokens.Control
                    curSlot.settle(scope, slots, !commit, motion, -velocity, reduceMotion)
                    backSlot.settle(scope, slots, commit, motion, velocity, reduceMotion)
                }

                val released = try {
                    syncScrub()
                    horizontalDrag(drag.id) { change ->
                        dx = (dx + change.positionChange().x).coerceIn(0f, widthPx)
                        tracker.addPointerInputChange(change)
                        change.consume()
                        syncScrub()
                    }
                } catch (e: CancellationException) {
                    finish(false, 0f)
                    throw e
                }

                val vx = if (released) tracker.calculateVelocity().x / widthPx else 0f
                val commit = released && (dx / widthPx > 0.42f || vx > 1.1f)
                finish(commit, vx)
                if (commit) currentOnSwipeBack?.invoke()
            }
        }
    } else {
        Modifier
    }

    Layout(
        modifier = modifier
            .then(swipeModifier)
            .drawBehind {
                if (slots.size > 1 && containerColor.alpha > 0f) {
                    drawRect(containerColor)
                }
            },
        content = {
            for (s in slots) {
                key(s) {
                    PortalSlotBox(slot = s, maxBlur = maxBlur) {
                        content(s.key)
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val maxW = placeables.maxOfOrNull { it.width } ?: 0
        val maxH = placeables.maxOfOrNull { it.height } ?: 0
        val lw = maxW.coerceIn(constraints.minWidth, constraints.maxWidth)
        val lh = maxH.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(lw, lh) {
            placeables.forEach { pl ->
                val offset = contentAlignment.align(IntSize(pl.width, pl.height), IntSize(lw, lh), layoutDirection)
                pl.place(offset)
            }
        }
    }
}

@Stable
private class PortalSlot<T>(val key: T, initial: Float) {
    val p = MochiSpringState(initial)
    var leaving by mutableStateOf(false)
    var hiddenScale: Float = MochiBlurPortalDefaults.NearScale
    var job: Job? = null
    val active: Boolean by derivedStateOf { p.isRunning || p.value < 0.999f }

    fun settle(
        scope: CoroutineScope,
        slots: MutableList<PortalSlot<T>>,
        visible: Boolean,
        spec: FiniteAnimationSpec<Float>,
        velocity: Float? = null,
        immediate: Boolean = false,
    ) {
        // 松手后回调会同步改变 targetState。复用这次落定，否则下一帧会丢掉松手速度。
        if (velocity == null && visible == !leaving && job?.isActive == true) return
        val goal = if (visible) 1f else 0f
        job?.cancel()
        leaving = !visible
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (immediate) {
                p.snapTo(goal)
            } else if (p.value != goal || (velocity ?: p.velocity) != 0f) {
                p.animateTo(goal, spec, velocity)
            }
            if (!visible) slots.remove(this@PortalSlot)
        }
    }
}

@Composable
private fun <T> PortalSlotBox(slot: PortalSlot<T>, maxBlur: Dp, content: @Composable () -> Unit) {
    fun slotBlur(): Dp {
        val v = slot.p.value.coerceIn(0f, 1f)
        return if (v >= 0.995f) 0.dp else maxBlur * (1f - v)
    }

    Layout(
        content = content,
        modifier = Modifier.mochiBlur(continuous = true, radius = ::slotBlur),
    ) { measurables, constraints ->
        val pls = measurables.map { it.measure(constraints) }
        val w = pls.maxOfOrNull { it.width } ?: 0
        val h = pls.maxOfOrNull { it.height } ?: 0
        layout(w, h) {
            if (!slot.active) {
                pls.forEach { it.place(0, 0) }
            } else {
                pls.forEach { pl ->
                    pl.placeWithLayer(0, 0) {
                        val v = slot.p.value.coerceIn(0f, 1f)
                        val a = smoothstep(0.28f, 0.94f, v)
                        mochiBlurAlpha(a, slotBlur(), continuous = true)
                        val sc = lerp(slot.hiddenScale, 1f, v)
                        scaleX = sc
                        scaleY = sc
                    }
                }
            }
        }
    }
}
