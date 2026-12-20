// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // LocalButtonGroupRowHeight：按钮组内部传递同行目标最小高度

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.effect.metaball.rememberMochiMetaballRenderer
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.supportsShaders

private val DefaultButtonBehavior = MochiButtonDefaults.behavior()
private val DefaultHeroBehavior = MochiButtonDefaults.heroBehavior()

// 宿主没有玻璃、按压高光或跟手形变，显式定制这些效果时仍由 ButtonCore 处理。
@Composable
private fun hostButtonDefaults(
    style: MochiButtonStyle,
    colors: MochiButtonColors,
    behavior: MochiButtonBehavior,
    icon: Boolean,
): MochiButtonColors? {
    if (style.isGlass || LocalBarControlGlass.current != null) return null
    if (behavior != DefaultButtonBehavior && !(icon && behavior == DefaultHeroBehavior)) return null
    val defaults = MochiButtonDefaults.colors(style)
    if (colors.pressedContainer != defaults.pressedContainer || colors.glow != defaults.glow) return null
    if (style != MochiButtonStyle.Outlined && colors.outline != defaults.outline) return null
    return defaults
}

/**
 * 按钮：按下轻微放大，从手指处亮起高光（光心带阻尼地跟手），并朝手指方向偏一点、略微拉长（跟手形变）；
 * 手指拖出按钮太远松手不算点击；松手带一点回弹恢复。
 *
 * 放在 [MochiButtonGroup] 里时，按下的按钮放大后和旁边靠得近的按钮像水滴一样用融球颈连起来，旁边的按钮也被吸过去一点。
 *
 * @param cornerRadius 圆角；null = 胶囊
 * @param minHeight 最小高度；顶栏里用 [MochiBarButton]（44dp）
 */
@Composable
public fun MochiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: MochiButtonStyle = MochiButtonStyle.Filled,
    colors: MochiButtonColors = MochiButtonDefaults.colors(style),
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    minHeight: Dp = MochiButtonDefaults.Height,
    behavior: MochiButtonBehavior = MochiButtonDefaults.behavior(),
    content: @Composable RowScope.() -> Unit,
) {
    val host = LocalMochiHostControls.current
    val defaults = if (host != null) hostButtonDefaults(style, colors, behavior, icon = false) else null
    if (host != null && defaults != null) {
        val groupHeight = LocalButtonGroupRowHeight.current
        val sized = if (minHeight == MochiButtonDefaults.Height) modifier else modifier.defaultMinSize(minHeight = minHeight)
        CompositionLocalProvider(LocalButtonGroupRowHeight provides null, LocalMochiSingleLineButtonText provides true) {
            host.Button(
                onClick = onClick,
                modifier = if (groupHeight == null) sized else sized.then(GroupMinHeightElement(groupHeight)),
                enabled = enabled,
                style = style,
                colors = colors.takeUnless { it == defaults },
                cornerRadius = cornerRadius,
                contentPadding = contentPadding.takeUnless { it === MochiButtonDefaults.ContentPadding },
                content = content,
            )
        }
        return
    }
    MochiButtonImpl(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
        colors = colors,
        cornerRadius = cornerRadius,
        contentPadding = contentPadding,
        minHeight = minHeight,
        behavior = behavior,
        playTapHaptic = true,
        content = content,
    )
}

@Composable
internal fun MochiButtonImpl(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: MochiButtonStyle = MochiButtonStyle.Filled,
    colors: MochiButtonColors = MochiButtonDefaults.colors(style),
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    minHeight: Dp = MochiButtonDefaults.Height,
    behavior: MochiButtonBehavior = MochiButtonDefaults.behavior(),
    playTapHaptic: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val spec = bodyGlassSpec(style, colors, enabled)
    val groupRowHeight = LocalButtonGroupRowHeight.current
    val buttonModifier = modifier
        .defaultMinSize(minHeight = minHeight)
        .then(if (groupRowHeight != null) GroupMinHeightElement(groupRowHeight) else Modifier)
    val contentModifier = when {
        contentPadding === MochiButtonDefaults.ContentPadding -> DefaultElasticButtonPadding
        contentPadding === MochiButtonDefaults.BarContentPadding -> BarElasticButtonPadding
        else -> Modifier.padding(contentPadding)
    }
    CompositionLocalProvider(
        LocalBarControlGlass provides (bodyGlass(spec) ?: LocalBarControlGlass.current),
        LocalMochiSingleLineButtonText provides true,
        LocalButtonGroupRowHeight provides null,
    ) {
        ButtonCore(
            onClick = onClick,
            enabled = enabled,
            colors = colors,
            cornerRadius = cornerRadius,
            behavior = behavior,
            modifier = buttonModifier,
            glassSpec = spec,
            playTapHaptic = playTapHaptic,
        ) {
            MochiButtonContentRow(
                modifier = contentModifier,
                horizontalSpacing = 8.dp,
                centerContent = true,
                content = content,
            )
        }
    }
}

/** 图标按钮：圆形（或给 cornerRadius 的圆角方形），默认 48dp */
@Composable
public fun MochiIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: MochiButtonStyle = MochiButtonStyle.Tonal,
    colors: MochiButtonColors = MochiButtonDefaults.colors(style),
    cornerRadius: Dp? = null,
    size: Dp = MochiButtonDefaults.IconSize,
    behavior: MochiButtonBehavior = MochiButtonDefaults.behavior(),
    content: @Composable () -> Unit,
) {
    val host = LocalMochiHostControls.current
    val defaults = if (host != null) hostButtonDefaults(style, colors, behavior, icon = true) else null
    if (host != null && defaults != null) {
        host.IconButton(
            onClick = onClick,
            modifier = if (size == MochiButtonDefaults.IconSize) modifier else modifier.size(size),
            enabled = enabled,
            style = style,
            colors = colors.takeUnless { it == defaults },
            cornerRadius = cornerRadius,
            content = content,
        )
        return
    }
    val spec = bodyGlassSpec(style, colors, enabled)
    CompositionLocalProvider(LocalBarControlGlass provides (bodyGlass(spec) ?: LocalBarControlGlass.current)) {
        ButtonCore(onClick, enabled, colors, cornerRadius, behavior, modifier.size(size), spec) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}

/**
 * 页面单一主操作大圆纯图标按钮（如媒体播放/暂停、录音启停、计时开始、快门）：
 * 默认 64dp（[MochiButtonDefaults.IconSizeLarge]）正圆、实色填充（[MochiButtonStyle.Filled]）与 [MochiButtonDefaults.heroBehavior] 手感。
 * 全屏沉浸式舞台可传 `size = MochiButtonDefaults.IconSizeHero`（72dp）；若需悬浮在滚动内容上方并实时折射背景，请使用 [MochiFloatingActionButton]。
 */
@Composable
public fun MochiHeroIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: MochiButtonStyle = MochiButtonStyle.Filled,
    colors: MochiButtonColors = MochiButtonDefaults.colors(style),
    size: Dp = MochiButtonDefaults.IconSizeLarge,
    behavior: MochiButtonBehavior = MochiButtonDefaults.heroBehavior(),
    content: @Composable () -> Unit,
) {
    MochiIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
        colors = colors,
        cornerRadius = null,
        size = size,
        behavior = behavior,
        content = content,
    )
}

/**
 * 按钮组：里面的 [MochiButton] / [MochiIconButton] 的底色由组统一画。按下的按钮放大后，
 * 和间距小于 [MochiButtonGroupBehavior.reach] 的邻居用融球颈连起来（像 iOS 26 工具栏里挨着的按钮），邻居也朝它靠过去一点。
 * 组里的按钮建议用不透明底色（填充 / 色调）。
 */
@Composable
public fun MochiButtonGroup(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    behavior: MochiButtonGroupBehavior = MochiButtonDefaults.groupBehavior(),
    content: @Composable RowScope.() -> Unit,
) {
    val group = remember { ButtonGroupState() }
    val rowHeight = remember { GroupRowHeightHolder() }
    val renderer = rememberMochiMetaballRenderer()
    val density = LocalDensity.current
    with(density) {
        group.fusePx = behavior.fuseRadius.toPx()
        group.reachPx = behavior.reach.toPx()
        group.attractPx = behavior.attraction.toPx()
        group.acrossKinds = behavior.fuseAcrossKinds
        group.glassMargin = GroupGlassMargin.toPx()
    }
    // 玻璃层要融合形状，只在 Android 13+ 有；栏里的组（按钮已经是栏玻璃）不另画。
    // 组里哪些按钮是玻璃由各自的样式决定（[bodyGlassSpec]），纯色的照常由组画，两种可以混排
    group.glassOn = LocalBarControlGlass.current == null && supportsShaders
    Box(modifier, propagateMinConstraints = true) {
        if (group.glassOn) {
            val materials = group.buttons.mapNotNull { it.groupGlass?.material }.distinct()
            for (m in materials) key(m) { GroupGlassLayer(group, m) }
        }
        MochiButtonGroupRow(
            rowHeight = rowHeight,
            modifier = Modifier
                .onPlaced { group.coords = it }
                .drawBehind { group.draw(this@drawBehind, renderer) },
            spacing = spacing,
        ) {
            CompositionLocalProvider(
                LocalMochiButtonGroup provides group,
                LocalButtonGroupRowHeight provides rowHeight,
            ) {
                content()
            }
        }
    }
}

internal val LocalButtonGroupRowHeight = staticCompositionLocalOf<GroupRowHeightHolder?> { null }

internal data class GroupMinHeightElement(val holder: GroupRowHeightHolder) : ModifierNodeElement<GroupMinHeightNode>() {
    override fun create(): GroupMinHeightNode = GroupMinHeightNode(holder)

    override fun update(node: GroupMinHeightNode) {
        node.holder = holder
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "mochiGroupMinHeight"
    }
}

internal class GroupMinHeightNode(var holder: GroupRowHeightHolder) :
    Modifier.Node(),
    LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val targetMin = maxOf(constraints.minHeight, holder.minHeightPx).coerceAtMost(constraints.maxHeight)
        val placeable = measurable.measure(constraints.copy(minHeight = targetMin))
        return layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.minIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.maxIntrinsicHeight(width)
}
