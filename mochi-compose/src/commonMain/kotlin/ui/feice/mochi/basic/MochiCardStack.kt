// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.MochiSpringState
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.basic.parts.MochiGlyphs
import ui.feice.mochi.effect.content.forPixels
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.emphasized
import ui.feice.mochi.utils.MochiHapticProfile
import ui.feice.mochi.utils.rememberMochiHaptics
import ui.feice.mochi.utils.smoothstep

/**
 * 仿 iOS 26 锁屏与通知中心的通知式堆叠卡片（`MochiCardStack`）：
 * - **折叠态（`expanded = false`）**：完整呈现首张顶卡，后方最多再露出 [maxVisibleBackCards] 层叠边（默认共 3 层可见，更深层隐藏于末层位置且不透明度为 0）。
 *   每往后一层按 [MochiCardStackDefaults.ScaleStep] 等比缩小、底色向 [MochiCardStackColors.backContainerColor] 温和加深并在底边下方露出 [peekOffset] 叠边；
 *   各卡片高度不等时按实测高度计算，折叠态总占位高度严格等于「顶卡高度 + 可见后层露边之和」。
 * - **展开态（`expanded = true`）**：顶部平滑浮现分组标题与紧凑「收起」胶囊按钮（或自定义 [header]），下方所有卡片以统一 [cardSpacing] 竖向排开并恢复原尺寸与满不透明度。
 * - **单时钟连续插值**：折叠与展开由弹簧驱动同一进度，卡片位置、缩放、不透明度与外层容器布局高度同步插值，支持动画中途随时点击反向平滑衔接。
 * - **横向滑动清除**：展开态横滑单张卡片 1:1 跟手，越过阈值给轻触觉反馈，松手滑出后回调 [onDismiss] 并使下方卡片平滑补位；
 *   折叠态横滑带动整组堆叠平移，超过阈值整组滑出并回调 [onDismissAll]（未提供时回退对顶层卡片调用 [onDismiss]）。
 * - **顶部新卡进场**：新卡片插入列表顶部时自动执行缩放与淡入过渡（开启「减弱动态效果」时直接到位）。
 *
 * @param items 卡片数据集合，索引 `0` 为最顶层卡片。
 * @param expanded 当前是否处于竖向展开态。
 * @param onExpandedChange 点击折叠态堆叠展开（传入 `true`）或点击默认「收起」按钮折回（传入 `false`）时的回调。
 * @param modifier 作用于堆叠外层容器的修饰符。
 * @param enabled 是否启用点击开合、单卡点击与横滑移除手势。
 * @param key 每项数据的稳定唯一键提取函数；为 `null` 时使用数据项自身作为键。
 * @param title 展开态默认顶部分组标题文本；为 `null` 时仅在右侧展示「收起」按钮。
 * @param collapseLabel 展开态默认「收起」胶囊按钮的文字。
 * @param onCardClick 展开态轻点单张卡片时的回调。
 * @param onDismiss 横滑移除单张卡片时的回调；折叠态未提供 [onDismissAll] 时对顶卡调用该回调。
 * @param onDismissAll 折叠态横滑整组清除时的回调。
 * @param colors 卡片表面、后层叠边、头部标题与收起按钮配色。
 * @param cornerRadius 卡片的 G2 连续曲率圆角半径。
 * @param maxVisibleBackCards 折叠态顶卡后方最多可见的后层卡片层数。
 * @param peekOffset 折叠态每层可见后卡露出的底部叠边高度。
 * @param cardSpacing 展开态相邻卡片之间的竖向间距。
 * @param headerSpacing 展开态顶部分组标题行与首张卡片之间的竖向间距。
 * @param hapticProfile 横滑越过移除阈值与确认清除时的触觉反馈策略。
 * @param header 可选的展开态自定义头部插槽，参数传入收起回调 `onCollapse`；为 `null` 时使用内置标题与「收起」胶囊行。
 * @param content 单张卡片的内容插槽（已包裹在实色 G2 圆角表面与按压柔光内）。
 */
@Composable
public fun <T> MochiCardStack(
    items: ImmutableList<T>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    key: ((item: T) -> Any)? = null,
    title: String? = null,
    collapseLabel: String = "收起",
    onCardClick: ((item: T) -> Unit)? = null,
    onDismiss: ((item: T) -> Unit)? = null,
    onDismissAll: (() -> Unit)? = null,
    colors: MochiCardStackColors = MochiCardStackDefaults.colors(),
    cornerRadius: Dp = MochiCardStackDefaults.CornerRadius,
    maxVisibleBackCards: Int = MochiCardStackDefaults.MaxVisibleBackCards,
    peekOffset: Dp = MochiCardStackDefaults.PeekOffset,
    cardSpacing: Dp = MochiCardStackDefaults.CardSpacing,
    headerSpacing: Dp = MochiCardStackDefaults.HeaderSpacing,
    hapticProfile: MochiHapticProfile = MochiHapticProfile.IosLike,
    header: (@Composable (onCollapse: () -> Unit) -> Unit)? = null,
    content: @Composable (item: T) -> Unit,
) {
    val seenKeys = remember { HashSet<Any>() }
    var initialized by remember { mutableStateOf(false) }

    if (items.isEmpty()) {
        SideEffect {
            seenKeys.clear()
            initialized = false
        }
        Spacer(modifier)
        return
    }

    val reduceMotion = mochiReduceMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptics = rememberMochiHaptics(hapticProfile)
    val currentHaptics by rememberUpdatedState(haptics)

    val expandAnim = remember { MochiSpringState(if (expanded) 1f else 0f) }
    val groupOffsetX = remember { Animatable(0f) }
    val groupCollapse = remember { Animatable(1f) }
    var groupDismissing by remember { mutableStateOf(false) }
    val stackWidthHolder = remember { IntArray(1) }

    LaunchedEffect(expanded, reduceMotion) {
        val goal = if (expanded) 1f else 0f
        if (reduceMotion) {
            expandAnim.snapTo(goal)
        } else if (expandAnim.targetValue != goal || expandAnim.value != goal) {
            val spec = if (expanded) MochiMotionTokens.Present else MochiMotionTokens.Settle
            expandAnim.animateTo(goal, spec)
        }
    }

    val currentItems by rememberUpdatedState(items)
    val currentExpanded by rememberUpdatedState(expanded)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnDismissAll by rememberUpdatedState(onDismissAll)

    val settlePixelSpec = remember { MochiMotionTokens.Settle.forPixels() }
    val controlPixelSpec = remember { MochiMotionTokens.Control.forPixels() }

    fun triggerGroupDismiss(side: Float, velocity: Float, startOffset: Float) {
        if (groupDismissing) return
        val clearAll = currentOnDismissAll
        val singleDismiss = currentOnDismiss
        val topItem = currentItems.firstOrNull()
        if (clearAll == null && (singleDismiss == null || topItem == null)) return
        groupDismissing = true
        val width = stackWidthHolder[0].toFloat().coerceAtLeast(1f)
        scope.launch {
            if (reduceMotion) {
                groupOffsetX.snapTo(side * width * 1.15f)
                groupCollapse.snapTo(0f)
            } else {
                val slideJob = launch {
                    if (groupOffsetX.value != startOffset) groupOffsetX.snapTo(startOffset)
                    groupOffsetX.animateTo(side * width * 1.15f, settlePixelSpec, initialVelocity = velocity)
                }
                val collapseJob = launch {
                    groupCollapse.animateTo(0f, MochiMotionTokens.Settle)
                }
                slideJob.join()
                collapseJob.join()
            }
            if (clearAll != null) {
                clearAll()
            } else if (singleDismiss != null && topItem != null) {
                singleDismiss(topItem)
            }
            // 等待外部状态刷新：若整组已清空则归位待命；若仅移除了顶卡仍有剩余卡片，则柔和恢复堆叠展示
            withFrameNanos { }
            withFrameNanos { }
            groupOffsetX.snapTo(0f)
            if (currentItems.isEmpty() || reduceMotion) {
                groupCollapse.snapTo(1f)
            } else {
                groupCollapse.animateTo(1f, MochiMotionTokens.Present)
            }
            groupDismissing = false
        }
    }

    val cardShape = remember(cornerRadius) { MochiRoundedRectangle(cornerRadius) }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    val flingVelocityPx = with(density) { MochiCardStackDefaults.DismissVelocityThreshold.toPx() }

    val count = items.size
    val activeStates = remember(count) { arrayOfNulls<CardStackEntryState>(count) }

    SideEffect {
        seenKeys.clear()
        for (i in 0 until count) {
            val item = items[i]
            seenKeys.add(key?.invoke(item) ?: item as Any)
        }
        initialized = true
    }

    val collapsedGestureModifier = if (!expanded && enabled) {
        Modifier.pointerInput(flingVelocityPx, reduceMotion) {
            detectHorizontalDismissOrTap(
                canSwipe = {
                    currentEnabled &&
                        !currentExpanded &&
                        !groupDismissing &&
                        (currentOnDismissAll != null || currentOnDismiss != null)
                },
                canRubberBand = {
                    currentEnabled &&
                        !currentExpanded &&
                        !groupDismissing &&
                        currentOnDismissAll == null &&
                        currentOnDismiss == null
                },
                reduceMotion = reduceMotion,
                currentOffset = { groupOffsetX.value },
                snapOffset = { target -> groupOffsetX.snapTo(target) },
                settleBack = { velocity, start ->
                    scope.launch {
                        if (reduceMotion) {
                            groupOffsetX.snapTo(0f)
                        } else {
                            if (groupOffsetX.value != start) groupOffsetX.snapTo(start)
                            groupOffsetX.animateTo(0f, controlPixelSpec, initialVelocity = velocity)
                        }
                    }
                },
                onThresholdChanged = {
                    currentHaptics.threshold()
                },
                onSwipedOut = { side, velocity, start, wasArmed ->
                    if (!wasArmed) currentHaptics.confirm()
                    triggerGroupDismiss(side, velocity, start)
                },
                onTap = {
                    if (currentEnabled && !currentExpanded && !groupDismissing) {
                        currentHaptics.tapOpen()
                        currentOnExpandedChange(true)
                    }
                },
                flingVelocityPx = flingVelocityPx,
                scope = scope,
            )
        }
    } else {
        Modifier
    }

    val collapsedSemanticsModifier = if (!expanded) {
        Modifier.semantics(mergeDescendants = true) {
            if (!enabled) {
                disabled()
            } else {
                role = Role.Button
                onClick(label = "展开卡片组") {
                    if (!groupDismissing) {
                        currentHaptics.tapOpen()
                        currentOnExpandedChange(true)
                    }
                    true
                }
                if (!groupDismissing && (currentOnDismissAll != null || currentOnDismiss != null)) {
                    val actionLabel = if (currentOnDismissAll != null) "清除全部" else "移除顶层卡片"
                    customActions = listOf(
                        CustomAccessibilityAction(actionLabel) {
                            currentHaptics.confirm()
                            triggerGroupDismiss(-1f, 0f, groupOffsetX.value)
                            true
                        },
                    )
                }
            }
        }
    } else {
        Modifier
    }

    val onCollapseCallback: () -> Unit = remember { { currentOnExpandedChange(false) } }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .then(collapsedGestureModifier)
            .then(collapsedSemanticsModifier),
        content = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!expanded) Modifier.clearAndSetSemantics { } else Modifier),
            ) {
                if (header != null) {
                    header(onCollapseCallback)
                } else {
                    DefaultCardStackHeader(
                        title = title,
                        collapseLabel = collapseLabel,
                        enabled = enabled && expanded,
                        colors = colors,
                        onCollapse = onCollapseCallback,
                    )
                }
            }

            for (index in 0 until count) {
                val item = items[index]
                val itemKey = key?.invoke(item) ?: item as Any
                key(itemKey) {
                    val entryState = remember {
                        val skipEnter = !initialized || reduceMotion || itemKey in seenKeys
                        CardStackEntryState(initialEntered = skipEnter)
                    }
                    activeStates[index] = entryState
                    CardStackItemSurface(
                        state = entryState,
                        index = index,
                        expanded = expanded,
                        enabled = enabled,
                        reduceMotion = reduceMotion,
                        maxVisibleBackCards = maxVisibleBackCards,
                        cornerRadiusPx = cornerRadiusPx,
                        cardShape = cardShape,
                        colors = colors,
                        expandProgress = { expandAnim.value },
                        groupVisibility = { groupCollapse.value.coerceIn(0f, 1f) },
                        haptics = haptics,
                        dismissVelocityThreshold = MochiCardStackDefaults.DismissVelocityThreshold,
                        onCardClick = if (onCardClick != null) {
                            { onCardClick(item) }
                        } else {
                            null
                        },
                        onDismiss = if (onDismiss != null) {
                            { onDismiss(item) }
                        } else {
                            null
                        },
                    ) {
                        content(item)
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val cardCount = measurables.size - 1
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val cardConstraints = if (constraints.hasBoundedWidth) {
            Constraints(
                minWidth = constraints.maxWidth,
                maxWidth = constraints.maxWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            )
        } else {
            looseConstraints
        }

        val headerPlaceable = measurables[0].measure(cardConstraints)
        val cardPlaceables = Array<Placeable>(cardCount) { i ->
            measurables[i + 1].measure(cardConstraints)
        }

        var maxCardWidth = headerPlaceable.width
        for (i in 0 until cardCount) {
            val pl = cardPlaceables[i]
            if (pl.width > maxCardWidth) maxCardWidth = pl.width
            activeStates[i]?.let { st ->
                st.measuredWidthPx = pl.width
                st.measuredHeightPx = pl.height
            }
        }
        val layoutWidth = constraints.constrainWidth(maxCardWidth)
        stackWidthHolder[0] = layoutWidth

        val p = expandAnim.value
        val pClamped = p.coerceIn(0f, 1f)
        val gCollapse = groupCollapse.value.coerceIn(0f, 1f)
        val gOffsetX = groupOffsetX.value
        val peekPx = peekOffset.toPx()
        val cardSpacingPx = cardSpacing.toPx()
        val headerSpacingPx = headerSpacing.toPx()
        val enterSlidePx = CardEnterSlideOffset.toPx()
        val maxBackFloat = maxVisibleBackCards.coerceAtLeast(0).toFloat()

        var runningDepth = 0f
        var baseTopHeight = 0f
        for (i in 0 until cardCount) {
            val st = activeStates[i]
            val w = st?.weight ?: 1f
            val d = runningDepth
            val c = d.coerceIn(0f, maxBackFloat)
            if (st != null) {
                st.depth = d
                st.clampedDepth = c
            }
            val topShare = (min(d + w, 1f) - min(d, 1f)).coerceAtLeast(0f)
            baseTopHeight += cardPlaceables[i].height * topShare
            runningDepth += w
        }
        val effectiveBackPeeks = (runningDepth - 1f).coerceIn(0f, maxBackFloat)
        val collapsedTotalHeight = baseTopHeight + effectiveBackPeeks * peekPx

        val headerBlockPx = headerPlaceable.height + headerSpacingPx
        var cursorY = headerBlockPx
        val expandedTops = FloatArray(cardCount)
        for (i in 0 until cardCount) {
            val w = activeStates[i]?.weight ?: 1f
            val h = cardPlaceables[i].height.toFloat()
            expandedTops[i] = cursorY
            cursorY += if (i < cardCount - 1) (h + cardSpacingPx) * w else h * w
        }
        if (cardCount >= 2) {
            val lastWeight = activeStates[cardCount - 1]?.weight ?: 1f
            if (lastWeight < 1f) {
                val prevWeight = activeStates[cardCount - 2]?.weight ?: 1f
                cursorY = (cursorY - cardSpacingPx * (1f - lastWeight) * prevWeight).coerceAtLeast(headerBlockPx)
            }
        }
        val expandedTotalHeight = cursorY

        val visualBottoms = FloatArray(cardCount)
        val cardScales = FloatArray(cardCount)
        for (i in 0 until cardCount) {
            val st = activeStates[i]
            val h = cardPlaceables[i].height.toFloat()
            val c = st?.clampedDepth ?: i.toFloat().coerceAtMost(maxBackFloat)
            val sFold = (1f - c * MochiCardStackDefaults.ScaleStep).coerceAtLeast(0.7f)
            val enterT = (st?.enterAnim?.value ?: 1f).coerceIn(0f, 1f)
            val enterSlide = (1f - enterT) * enterSlidePx
            val bFold = baseTopHeight + c * peekPx - enterSlide
            val bExp = expandedTops[i] + h - enterSlide
            visualBottoms[i] = lerpFloat(bFold, bExp, p)
            val maxFoldUnscaledH = (baseTopHeight + c * peekPx).coerceAtLeast(0f) / sFold
            val allowedH = lerpFloat(min(h, maxFoldUnscaledH), h, pClamped)
            st?.topClipPx = (h - allowedH).coerceAtLeast(0f)
            cardScales[i] = lerpFloat(sFold, 1f, p.coerceIn(0f, 1.04f)) * lerpFloat(CardEnterStartScale, 1f, enterT)
        }

        val rawHeight = lerpFloat(collapsedTotalHeight, expandedTotalHeight, p) * gCollapse
        val layoutHeight = constraints.constrainHeight(rawHeight.roundToInt().coerceAtLeast(0))
        val headerAlpha = smoothstep(0.25f, 0.85f, pClamped) * gCollapse

        layout(layoutWidth, layoutHeight) {
            if (headerAlpha > 0.002f) {
                headerPlaceable.placeWithLayer(0, 0) {
                    alpha = headerAlpha
                    val hs = lerpFloat(0.94f, 1f, headerAlpha)
                    scaleX = hs
                    scaleY = hs
                    translationY = (p - 1f) * (headerPlaceable.height * 0.35f)
                }
            }

            // 从最深层向顶卡倒序放置，使第 0 张顶卡渲染在最上方且优先响应指针命中；折叠静止态跳过完全不可见的深层卡
            for (i in cardCount - 1 downTo 0) {
                val st = activeStates[i]
                val d = st?.depth ?: i.toFloat()
                if (pClamped <= 0.001f && d >= maxBackFloat + 0.999f) continue
                val pl = cardPlaceables[i]
                val c = st?.clampedDepth ?: 0f
                val parallax = 1f - c * 0.04f
                val tx = (st?.offsetX?.value ?: 0f) + gOffsetX * parallax
                val ty = visualBottoms[i] - pl.height.toFloat()
                val sc = cardScales[i]
                pl.placeWithLayer((layoutWidth - pl.width) / 2, 0) {
                    transformOrigin = BottomCenterOrigin
                    scaleX = sc
                    scaleY = sc
                    translationX = tx
                    translationY = ty
                }
            }
        }
    }
}

@Composable
private fun DefaultCardStackHeader(
    title: String?,
    collapseLabel: String,
    enabled: Boolean,
    colors: MochiCardStackColors,
    onCollapse: () -> Unit,
) {
    val titleBase = MochiTheme.textStyles.titleMedium
    val titleStyle = remember(titleBase) { titleBase.emphasized() }
    val labelBase = MochiTheme.textStyles.labelLarge
    val labelStyle = remember(labelBase) { labelBase.emphasized() }
    val buttonColors = remember(colors.collapseContainerColor, colors.collapseContentColor, colors.glowColor) {
        MochiButtonColors(
            container = colors.collapseContainerColor,
            content = colors.collapseContentColor,
            outline = Color.Transparent,
            pressedContainer = Color.Transparent,
            glow = colors.glowColor,
            disabledContainer = colors.collapseContainerColor,
            disabledContent = colors.collapseContentColor.copy(alpha = 0.38f),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (title != null) {
            Text(
                text = title,
                style = titleStyle,
                color = colors.headerTitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        MochiButton(
            onClick = onCollapse,
            enabled = enabled,
            style = MochiButtonStyle.Tonal,
            colors = buttonColors,
            contentPadding = MochiCardStackDefaults.CollapseButtonPadding,
            minHeight = MochiCardStackDefaults.CollapseButtonHeight,
            behavior = CollapseButtonBehavior,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MochiGlyphs.Chevron(
                    tint = colors.collapseContentColor,
                    size = 12.dp,
                    rotation = { -90f },
                )
                Text(
                    text = collapseLabel,
                    style = labelStyle,
                    color = colors.collapseContentColor,
                )
            }
        }
    }
}

private val BottomCenterOrigin: TransformOrigin = TransformOrigin(0.5f, 1f)

private val CollapseButtonBehavior: MochiButtonBehavior = MochiButtonDefaults.behavior(
    pressScale = 1.06f,
    follow = 3.dp,
    maxGrow = 4.dp,
    yieldToScroll = true,
)

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
