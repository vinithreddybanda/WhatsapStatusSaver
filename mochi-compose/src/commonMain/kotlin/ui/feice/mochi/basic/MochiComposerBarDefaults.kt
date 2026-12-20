// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.effect.elastic.mochiPressDeform
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.MochiBackdrop
import ui.feice.mochi.effect.glass.MochiGlassSurface
import ui.feice.mochi.effect.glow.MochiGlowSpec
import ui.feice.mochi.effect.glow.mochiPressGlow
import ui.feice.mochi.effect.glow.rememberMochiGlowState
import ui.feice.mochi.theme.LocalContentColor
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiIcon
import ui.feice.mochi.theme.MochiTheme

/**
 * [MochiComposerBar] 的颜色配置。
 *
 * @param platterContainer 纯色模式下中心自动增高输入胶囊的底色（开启玻璃且存在有效背景源时改由液态玻璃渲染）
 * @param buttonContainer 纯色模式下左侧展开圆钮的底色
 * @param buttonContent 左侧展开圆钮图标前景色
 * @param text 输入框正文文字颜色
 * @param placeholder 输入框占位提示文字颜色
 * @param cursor 光标与文本选区主色
 * @param sendContainer 可发送状态下右侧发送圆钮的强调底色
 * @param sendContent 可发送状态下右侧发送圆钮箭头颜色
 * @param disabledSendContainer 未提供次要动作且不可发送时的发送圆钮底色
 * @param disabledSendContent 未提供次要动作且不可发送时的发送圆钮箭头颜色
 * @param bannerContainer 输入胶囊顶部引用回复横幅的内嵌底色
 * @param divider 输入胶囊内部区域细分隔线与纯色描边颜色
 * @param glow 纯色按钮按压时的指尖柔光颜色
 */
@Immutable
public data class MochiComposerBarColors(
    public val platterContainer: Color,
    public val buttonContainer: Color,
    public val buttonContent: Color,
    public val text: Color,
    public val placeholder: Color,
    public val cursor: Color,
    public val sendContainer: Color,
    public val sendContent: Color,
    public val disabledSendContainer: Color,
    public val disabledSendContent: Color,
    public val bannerContainer: Color,
    public val divider: Color,
    public val glow: Color,
)

/** [MochiComposerBar] 的默认几何尺寸与主题配色令牌。 */
public object MochiComposerBarDefaults {
    /** 左右两侧圆形功能按钮直径（与单行 `42.dp` 输入胶囊保留 `2.dp` 光学基线对齐） */
    public val ButtonSize: Dp = 38.dp

    /** 中心输入容器单行最小高度 */
    public val PlatterMinHeight: Dp = 42.dp

    /**
     * 中心输入容器的连续曲率圆角半径（等于 [PlatterMinHeight] 的一半）：
     * 单行时呈现为标准胶囊，随多行文本、引用横幅或附件行增高时保持同心连续圆角矩形。
     */
    public val PlatterCornerRadius: Dp = 21.dp

    /** 输入胶囊内嵌引用横幅的同心内缩距离 */
    public val BannerInset: Dp = 6.dp

    /** 输入坞整体左右留白 */
    public val HorizontalPadding: Dp = 12.dp

    /** 输入坞整体上下留白 */
    public val VerticalPadding: Dp = 8.dp

    /** 左侧按钮、输入胶囊与右侧动作按钮之间的水平间距 */
    public val ItemSpacing: Dp = 8.dp

    /** 解析当前 [MochiTheme] 下的信息输入坞默认配色。 */
    @Composable
    public fun colors(
        platterContainer: Color = MochiButtonDefaults.barColors().container,
        buttonContainer: Color = MochiButtonDefaults.barColors().container,
        buttonContent: Color = MochiTheme.colorScheme.onSurface,
        text: Color = MochiTheme.colorScheme.onSurface,
        placeholder: Color = MochiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        cursor: Color = MochiTheme.colorScheme.primary,
        sendContainer: Color = MochiTheme.colorScheme.primary,
        sendContent: Color = MochiTheme.colorScheme.onPrimary,
        disabledSendContainer: Color = MochiDefaults.fill(),
        disabledSendContent: Color = MochiTheme.colorScheme.onSurfaceVariant,
        bannerContainer: Color = MochiDefaults.fill().copy(alpha = if (MochiTheme.colorScheme.isDark) 0.22f else 0.10f),
        divider: Color = MochiTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        glow: Color = Color.White.copy(alpha = if (MochiTheme.colorScheme.isDark) 0.18f else 0.28f),
    ): MochiComposerBarColors = remember(
        platterContainer,
        buttonContainer,
        buttonContent,
        text,
        placeholder,
        cursor,
        sendContainer,
        sendContent,
        disabledSendContainer,
        disabledSendContent,
        bannerContainer,
        divider,
        glow,
    ) {
        MochiComposerBarColors(
            platterContainer = platterContainer,
            buttonContainer = buttonContainer,
            buttonContent = buttonContent,
            text = text,
            placeholder = placeholder,
            cursor = cursor,
            sendContainer = sendContainer,
            sendContent = sendContent,
            disabledSendContainer = disabledSendContainer,
            disabledSendContent = disabledSendContent,
            bannerContainer = bannerContainer,
            divider = divider,
            glow = glow,
        )
    }
}

/**
 * [MochiComposerBar] 两侧槽位（`leadingButton` / `secondaryAction`）专用的圆形图标按钮：
 * 主题启用栏级或控件液态玻璃且存在有效 [backdrop] 时直接通过 [MochiGlassSurface] 实时折射下方对话流，
 * 与左侧默认展开圆钮及中心输入胶囊共享同一光学玻璃材质；纯色模式下自动回退为标准实心按钮与按压柔光。
 *
 * @param onClick 点击回调
 * @param modifier 外部修饰符
 * @param enabled 是否可点击
 * @param size 圆钮直径，默认 [MochiComposerBarDefaults.ButtonSize]（`38.dp`）
 * @param backdrop 液态玻璃采样背景源，默认读取 [LocalMochiBackdrop]
 * @param colors 纯色回退时使用的输入坞配色
 * @param content 居中渲染的图标内容（内部已注入适配玻璃或纯色对比度的 [LocalContentColor]）
 */
@Suppress("ktlint:compose:content-slot-reused")
@Composable
public fun MochiComposerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = MochiComposerBarDefaults.ButtonSize,
    backdrop: MochiBackdrop? = LocalMochiBackdrop.current,
    colors: MochiComposerBarColors = MochiComposerBarDefaults.colors(),
    content: @Composable () -> Unit,
) {
    val materials = MochiTheme.materials
    val glass = materials.controlGlass ?: materials.bar
    val interaction = remember { MutableInteractionSource() }
    val useGlass = glass != null && backdrop != null

    if (useGlass) {
        MochiGlassSurface(
            modifier = modifier
                .size(size)
                .then(if (enabled) Modifier.mochiPressDeform() else Modifier)
                .semantics { role = Role.Button }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            material = glass,
            backdrop = backdrop,
            cornerRadius = null,
            interactionSource = interaction,
        ) {
            content()
        }
    } else {
        val glow = rememberMochiGlowState(remember(colors.glow) { MochiGlowSpec(colors.glow) })
        Box(
            modifier
                .size(size)
                .then(if (enabled) Modifier.mochiPressDeform() else Modifier)
                .clip(CircleShape)
                .background(colors.buttonContainer, CircleShape)
                .then(if (enabled) Modifier.mochiPressGlow(glow, CircleShape) else Modifier)
                .semantics { role = Role.Button }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.buttonContent, content = content)
        }
    }
}

@Suppress("ktlint:compose:content-slot-reused") // 玻璃表面与纯色表面按材质配置二选一渲染，同一实例不会并存两份插槽
@Composable
internal fun ComposerPlatterSurface(
    glass: MochiGlass?,
    backdrop: MochiBackdrop?,
    colors: MochiComposerBarColors,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(useGlass: Boolean) -> Unit,
) {
    val useGlass = glass != null && backdrop != null
    if (useGlass) {
        MochiGlassSurface(
            modifier = modifier,
            material = glass,
            backdrop = backdrop,
            cornerRadius = MochiComposerBarDefaults.PlatterCornerRadius,
            contentAlignment = Alignment.CenterStart,
        ) { content(true) }
    } else {
        Box(
            modifier.background(colors.platterContainer, shape),
            contentAlignment = Alignment.CenterStart,
        ) { content(false) }
    }
}

@Composable
internal fun ComposerExpandButton(
    expanded: Boolean,
    enabled: Boolean,
    glass: MochiGlass?,
    backdrop: MochiBackdrop?,
    colors: MochiComposerBarColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotationState = animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = MochiMotionTokens.Control,
        label = "composerExpandRotation",
    )
    val interaction = remember { MutableInteractionSource() }
    val useGlass = glass != null && backdrop != null
    val description = if (expanded) "收起附件面板" else "展开附件面板"

    if (useGlass) {
        MochiGlassSurface(
            modifier = modifier
                .size(MochiComposerBarDefaults.ButtonSize)
                .then(if (enabled) Modifier.mochiPressDeform() else Modifier)
                .semantics {
                    role = Role.Button
                    contentDescription = description
                }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            material = glass,
            backdrop = backdrop,
            cornerRadius = null,
            interactionSource = interaction,
        ) {
            ComposerPlusGlyph(tint = LocalContentColor.current, rotation = { rotationState.value })
        }
    } else {
        val glow = rememberMochiGlowState(remember(colors.glow) { MochiGlowSpec(colors.glow) })
        Box(
            modifier
                .size(MochiComposerBarDefaults.ButtonSize)
                .then(if (enabled) Modifier.mochiPressDeform() else Modifier)
                .clip(CircleShape)
                .background(colors.buttonContainer, CircleShape)
                .then(if (enabled) Modifier.mochiPressGlow(glow, CircleShape) else Modifier)
                .semantics {
                    role = Role.Button
                    contentDescription = description
                }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            ComposerPlusGlyph(tint = colors.buttonContent, rotation = { rotationState.value })
        }
    }
}

@Composable
internal fun ComposerSendButton(
    active: Boolean,
    enabled: Boolean,
    container: Color,
    content: Color,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glow = rememberMochiGlowState(remember(glowColor) { MochiGlowSpec(glowColor) })
    Box(
        modifier
            .size(MochiComposerBarDefaults.ButtonSize)
            .then(if (enabled && active) Modifier.mochiPressDeform() else Modifier)
            .clip(CircleShape)
            .background(container, CircleShape)
            .then(if (enabled && active) Modifier.mochiPressGlow(glow, CircleShape) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = "发送"
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled && active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ComposerUpArrowGlyph(tint = content)
    }
}

@Composable
private fun ComposerPlusGlyph(tint: Color, rotation: () -> Float) {
    val tintState = rememberUpdatedState(tint)
    Spacer(
        Modifier
            .size(16.dp)
            .graphicsLayer { rotationZ = rotation() }
            .drawWithCache {
                val stroke = 1.85.dp.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arm = size.minDimension * (7f / 24f)
                onDrawBehind {
                    val c = tintState.value
                    drawLine(c, Offset(cx - arm, cy), Offset(cx + arm, cy), stroke, StrokeCap.Round)
                    drawLine(c, Offset(cx, cy - arm), Offset(cx, cy + arm), stroke, StrokeCap.Round)
                }
            },
    )
}

@Composable
private fun ComposerUpArrowGlyph(tint: Color) {
    MochiIcon("arrow-up", Modifier.size(18.dp), tint = tint) { slot ->
        val tintState = rememberUpdatedState(tint)
        Spacer(
            slot.drawWithCache {
                val strokeWidth = 2.dp.toPx()
                val cx = size.width / 2f
                val topY = size.height * (5f / 24f)
                val botY = size.height * (19f / 24f)
                val wingX = size.width * (7f / 24f)
                val wingY = size.height * 0.5f
                val head = Path().apply {
                    moveTo(cx - wingX, wingY)
                    lineTo(cx, topY)
                    lineTo(cx + wingX, wingY)
                }
                val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    val c = tintState.value
                    drawLine(c, Offset(cx, botY), Offset(cx, topY + strokeWidth * 0.2f), strokeWidth, StrokeCap.Round)
                    drawPath(head, c, style = stroke)
                }
            },
        )
    }
}
