// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.MochiSpringState
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.effect.content.MochiBlurCrossfade
import ui.feice.mochi.effect.content.MochiCounterText
import ui.feice.mochi.shape.MochiCapsule
import ui.feice.mochi.theme.MochiTheme

/** 角标的尺寸和颜色 */
public object MochiBadgeDefaults {
    /** 小红点直径 */
    public val DotSize: Dp = 10.dp

    /** 胶囊高度（也是最小宽度） */
    public val Height: Dp = 18.dp

    /** 角标底色：主题的错误色（iOS 的系统红） */
    @Composable
    public fun color(): Color = MochiTheme.colorScheme.error

    /** 角标文字颜色 */
    @Composable
    public fun contentColor(): Color = MochiTheme.colorScheme.onError
}

/**
 * 角标（iOS 的 badge）：[text] 为 null = 没有，"" = 小红点，其他 = 红色胶囊里的文字（通常是数字）。
 *
 * 出现 / 消失从 0 弹出 / 缩回（缩放原点在左下角，贴着图标右上角长出来）；内容变了带果冻回弹「弹一下」，
 * 数字按计数器滚动（变大往上、变小往下）；宽度随内容连续变化，消失动画期间继续显示最后的内容。
 * 放在图标上用 [MochiBadgedBox]。
 */
@Composable
public fun MochiBadge(
    text: String?,
    modifier: Modifier = Modifier,
    color: Color = MochiBadgeDefaults.color(),
    contentColor: Color = MochiBadgeDefaults.contentColor(),
) {
    val scale = remember { MochiSpringState(if (text != null) 1f else 0f) }
    var shown by remember { mutableStateOf(text) }
    if (text != null || shown != null) {
        val reduce = mochiReduceMotion()
        LaunchedEffect(text, reduce) {
            val changed = text != null && shown != null && shown != text
            val goal = if (text != null) 1f else 0f
            if (text != null) shown = text
            // 进场、退场和数字更新只驱动一个缩放量。正在运动时保留速度，停稳后才补一次脉冲。
            when {
                reduce -> scale.snapTo(goal)

                scale.value != goal || scale.velocity != 0f ->
                    scale.animateTo(goal, if (text == null) MochiMotionTokens.Settle else MochiMotionTokens.Bounce)

                changed -> scale.pulse(restValue = 1f, amplitude = 0.25f)
            }
            if (text == null) shown = null
        }
    }
    val value = shown ?: return
    val dot = value.isEmpty()
    val prev = remember { arrayOf(value) }
    val number = if (dot) prev[0] else value
    val dir = remember(number) {
        val a = prev[0].toIntOrNull()
        val b = number.toIntOrNull()
        if (a != null && b != null) b.compareTo(a) else 0
    }
    SideEffect { prev[0] = number }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val footnoteStyle = MochiTheme.textStyles.footnote
    val badgeStyle = remember(footnoteStyle) { footnoteStyle.merge(BadgeTextStyle) }
    val animating by remember { derivedStateOf { scale.isRunning || scale.value != 1f } }
    Box(
        modifier
            .then(
                if (animating) {
                    Modifier.graphicsLayer {
                        val s = scale.value.coerceAtLeast(0f)
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(if (rtl) 1f else 0f, 1f)
                    }
                } else {
                    Modifier
                },
            )
            .background(color, MochiCapsule),
        contentAlignment = Alignment.Center,
    ) {
        // 点和数字之间由模糊替换过渡尺寸。只改数字时，宽度完全跟随计数器。
        MochiBlurCrossfade(dot) { isDot ->
            if (isDot) {
                Box(Modifier.size(MochiBadgeDefaults.DotSize))
            } else {
                Box(
                    modifier = Modifier.height(MochiBadgeDefaults.Height).widthIn(min = MochiBadgeDefaults.Height),
                    contentAlignment = Alignment.Center,
                ) {
                    MochiCounterText(
                        number,
                        direction = dir,
                        color = contentColor,
                        style = badgeStyle,
                        modifier = Modifier.padding(horizontal = 5.dp),
                    )
                }
            }
        }
    }
}

/**
 * 把角标挂在 [content]（通常是图标）的右上角：角标中心落在右上角外侧一点（iOS 的位置），不占布局。
 */
@Composable
public fun MochiBadgedBox(
    badge: String?,
    modifier: Modifier = Modifier,
    color: Color = MochiBadgeDefaults.color(),
    contentColor: Color = MochiBadgeDefaults.contentColor(),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        content()
        MochiBadge(badge, badgeAnchor(badge), color, contentColor)
    }
}

/**
 * 图标右上角的摆放（标签栏和 [MochiBadgedBox] 共用）：左边缘钉住，变长时只往右长（iOS），
 * 不会往左盖住图标；对外只报最小胶囊的宽度，不随文字变化挤动布局。
 */
@Composable
internal fun BoxScope.badgeAnchor(badge: String?): Modifier = Modifier
    .align(Alignment.TopEnd)
    .layout { measurable, _ ->
        val p = measurable.measure(Constraints())
        // 以测得的当前高度插值锚点，数字与圆点互换或退场时不提前换位置。
        val dot = MochiBadgeDefaults.DotSize.roundToPx()
        val full = MochiBadgeDefaults.Height.roundToPx()
        val progress = when {
            full > dot -> ((p.height - dot).toFloat() / (full - dot)).coerceIn(0f, 1f)
            badge == "" -> 0f
            else -> 1f
        }
        val dx = (3.dp + 6.dp * progress).roundToPx()
        val dy = ((-1).dp - 4.dp * progress).roundToPx()
        layout(minOf(p.height, p.width), p.height) { p.placeRelative(dx, dy) }
    }

private val BadgeTextStyle = TextStyle(
    fontSize = 12.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.SemiBold,
    textMotion = TextMotion.Animated,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)
