// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // Deliberate theme token, alongside LocalMochiMaterials.

package ui.feice.mochi.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import ui.feice.mochi.effect.metaball.MochiMetaballShadow

/**
 * 一档阴影：大而淡、往里收的环境影 + 小而很淡的接触影（见 [MochiMetaballShadow]）。
 * 不透明度是乘在阴影颜色上的系数，浅色、深色各一份（深色背景上要更重才看得出）。
 * 只要一层贴着的软影（控件拇指）时把环境影的不透明度设成 0
 */
@Immutable
public data class MochiShadowLevel(
    val ambientOffset: Dp,
    val ambientBlur: Dp,
    val ambientInset: Dp,
    val ambientAlpha: Float,
    val ambientAlphaDark: Float,
    val keyOffset: Dp,
    val keyBlur: Dp,
    val keyAlpha: Float,
    val keyAlphaDark: Float,
) {
    /** 换算成画阴影用的像素参数；[visibility] 0..1 整体淡入淡出 */
    public fun resolve(density: Density, dark: Boolean, visibility: Float = 1f): MochiMetaballShadow = with(density) {
        MochiMetaballShadow(
            ambientOffset = ambientOffset.toPx(),
            ambientSigma = ambientBlur.toPx().coerceAtLeast(0.5f),
            ambientAlpha = (if (dark) ambientAlphaDark else ambientAlpha) * visibility,
            keyOffset = keyOffset.toPx(),
            keySigma = keyBlur.toPx().coerceAtLeast(0.5f),
            keyAlpha = (if (dark) keyAlphaDark else keyAlpha) * visibility,
            ambientInset = ambientInset.toPx(),
        )
    }
}

/** 两档之间插值（按压、展开时阴影跟着进度变） */
public fun lerp(start: MochiShadowLevel, stop: MochiShadowLevel, fraction: Float): MochiShadowLevel {
    val t = fraction.coerceIn(0f, 1f)
    fun f(a: Float, b: Float) = a + (b - a) * t
    return MochiShadowLevel(
        ambientOffset = lerp(start.ambientOffset, stop.ambientOffset, t),
        ambientBlur = lerp(start.ambientBlur, stop.ambientBlur, t),
        ambientInset = lerp(start.ambientInset, stop.ambientInset, t),
        ambientAlpha = f(start.ambientAlpha, stop.ambientAlpha),
        ambientAlphaDark = f(start.ambientAlphaDark, stop.ambientAlphaDark),
        keyOffset = lerp(start.keyOffset, stop.keyOffset, t),
        keyBlur = lerp(start.keyBlur, stop.keyBlur, t),
        keyAlpha = f(start.keyAlpha, stop.keyAlpha),
        keyAlphaDark = f(start.keyAlphaDark, stop.keyAlphaDark),
    )
}

/**
 * 阴影档位表：组件只从这里按语义取档位，配合 [MochiColorScheme.shadow] 绘制，不在组件内部硬编码半径或不透明度。
 * 用 `MochiTheme(shadows = MochiShadows(floating = …))` 换掉某一档，或传 [MochiShadows.None] 全局关闭阴影。
 *
 * 只有浮在内容之上的元素允许投射阴影，且任何档位的视觉浓淡不得重于底栏外框的 [raised]：
 * - [contact]：贴着轨道或色板的静止控件拇指（开关、滑块、强度滑条、取色器游标与通道拇指）
 * - [contactPressed]：按住拖动中的开关、滑块与取色器拇指
 * - [low]：低浮起轻浮层
 * - [raised]：常驻浮动栏外框（底栏、悬浮侧栏静止态）、悬浮操作按钮、表情回应条与长按拖拽拾起项
 * - [lifted]：按住抬起的浮动栏或悬浮按钮、提示条
 * - [floating]：展开的菜单、弹出层、警告框、顶部通知、放大镜与浮动侧边栏（扩散更广、接触影更淡）
 *
 * 正文内的选中指示块、分段选择器滑块、卡片、列表行与普通按钮默认不画阴影。
 * 菜单、弹出层展开时在 [rest] 和 [floating] 之间按进度插值。
 */
@Immutable
public data class MochiShadows(
    val contact: MochiShadowLevel = Contact,
    val contactPressed: MochiShadowLevel = ContactPressed,
    val low: MochiShadowLevel = Low,
    val raised: MochiShadowLevel = Raised,
    val lifted: MochiShadowLevel = Lifted,
    val floating: MochiShadowLevel = Floating,
    val rest: MochiShadowLevel = Rest,
) {
    /** 提供关闭全部阴影的主题配置。 */
    public companion object {
        /** 没有阴影：放进 `MochiTheme(shadows = …)` 就是全平的外观 */
        public val None: MochiShadows = MochiShadowLevel(0.dp, 0.dp, 0.dp, 0f, 0f, 0.dp, 0.dp, 0f, 0f).let {
            MochiShadows(it, it, it, it, it, it, it)
        }
    }
}

// 控件拇指静止与按压：统一直乘 MochiTheme.colorScheme.shadow（不再隐式乘 0.22 系数），大而淡、边缘几乎无硬线
private val Contact = MochiShadowLevel(
    ambientOffset = 2.dp,
    ambientBlur = 6.dp,
    ambientInset = 1.dp,
    ambientAlpha = 0.05f,
    ambientAlphaDark = 0.08f,
    keyOffset = 1.dp,
    keyBlur = 2.5.dp,
    keyAlpha = 0.03f,
    keyAlphaDark = 0.045f,
)
private val Low = elevation(0.2f)
private val Raised = elevation(0.35f)
private val Lifted = elevation(0.6f)
private val Rest = elevation(0f)
private val Floating = elevation(1f)

private val ContactPressed = MochiShadowLevel(
    ambientOffset = 4.dp,
    ambientBlur = 10.dp,
    ambientInset = 1.5.dp,
    ambientAlpha = 0.065f,
    ambientAlphaDark = 0.10f,
    keyOffset = 1.5.dp,
    keyBlur = 4.dp,
    keyAlpha = 0.028f,
    keyAlphaDark = 0.045f,
)
private val DefaultShadows = MochiShadows()

/**
 * 浮起程度 0..1 的一档：越高扩散半径越大、内收越多、贴边接触影越淡（iOS 26 宽柔淡影观感），
 * 使顶层菜单与弹窗的视觉浓淡始终不重于底栏外框的 [Raised]。
 */
internal fun elevation(e: Float): MochiShadowLevel {
    fun f(a: Float, b: Float) = a + (b - a) * e
    return MochiShadowLevel(
        ambientOffset = f(4f, 14f).dp,
        ambientBlur = f(12f, 28f).dp,
        ambientInset = f(2f, 8f).dp,
        ambientAlpha = f(0.06f, 0.082f),
        ambientAlphaDark = f(0.115f, 0.155f),
        keyOffset = f(0.5f, 1.5f).dp,
        keyBlur = f(3f, 5f).dp,
        keyAlpha = f(0.022f, 0.016f),
        keyAlphaDark = f(0.042f, 0.034f),
    )
}

internal val LocalMochiShadows = staticCompositionLocalOf { DefaultShadows }
