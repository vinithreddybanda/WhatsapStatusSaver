// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.unit.Dp
import kotlin.math.min
import ui.feice.mochi.effect.shadow.drawMochiShadow
import ui.feice.mochi.navigation.mochiNavOccluder
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.lerp

/**
 * 悬浮在滚动内容上方的主操作大圆纯图标按钮（默认 56dp 正圆，[MochiButtonDefaults.FloatingActionSize]）：
 * - 放在 [MochiToolbarScaffold] 的 `toolbar` 插槽（或提供 `LocalMochiBackdrop` 的浮层作用域）内时，若当前主题启用了控件液态玻璃，
 *   按钮自动按 [colors] 染色并实时折射下方滚动内容；
 * - 主题关闭玻璃、处于纯色外观或未提供实时背景源时，自动回落为带柔和浮起双层阴影的实色圆钮，按压时阴影随形变抬升；
 * - 自动登记 [mochiNavOccluder]，从当前页的卡片整页展开时先留在变形容器上方再平滑淡出，不出现首帧跳层；若挂在根标签页外层需随推页下滑收起，可在 [modifier] 追加 `Modifier.mochiHideWhenCovered()`。
 *
 * @param navId 参与跨页共享栏变形时的稳定语义 ID；常规右下角悬浮按钮保持 null 即可
 * @param contentKey 与 [navId] 搭配使用的图标内容标识，见 [MochiBarIconButton]
 */
@Composable
public fun MochiFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = MochiButtonDefaults.FloatingActionSize,
    colors: MochiButtonColors = MochiButtonDefaults.colors(MochiButtonStyle.Filled),
    behavior: MochiButtonBehavior = MochiButtonDefaults.heroBehavior(),
    navId: String? = null,
    contentKey: Any? = null,
    content: @Composable () -> Unit,
) {
    val glass = barGlass(colors)
    val flex = remember { BarFlex() }
    val dark = MochiTheme.colorScheme.isDark
    val shadowColor = MochiTheme.colorScheme.shadow
    val shadows = MochiTheme.shadows
    val container = if (enabled) colors.container else colors.disabledContainer
    val shadowModifier = if (glass == null && container.alpha > 0f) {
        Modifier.drawBehind {
            val rect = flex.rect(this.size.toRect())
            val radius = min(rect.width, rect.height) / 2f
            val press = (flex.visual?.pressAmount ?: 0f).coerceIn(0f, 1f)
            val level = lerp(shadows.raised, shadows.lifted, press)
            drawMochiShadow(rect, radius, level.resolve(this, dark), shadowColor)
        }
    } else {
        Modifier
    }
    CompositionLocalProvider(LocalBarControlGlass provides glass, LocalBarFlex provides flex) {
        MochiIconButton(
            onClick = onClick,
            modifier = modifier
                .mochiNavOccluder()
                .barShape(navId, colors, glass)
                .then(shadowModifier),
            enabled = enabled,
            style = MochiButtonStyle.Filled,
            colors = colors,
            cornerRadius = null,
            size = size,
            behavior = behavior,
        ) {
            Box(navItem(navId, contentKey), contentAlignment = Alignment.Center) { content() }
        }
    }
}
