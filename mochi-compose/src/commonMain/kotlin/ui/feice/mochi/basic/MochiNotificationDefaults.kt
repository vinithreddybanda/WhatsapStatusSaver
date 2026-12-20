// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiTheme

/** 单条顶部横幅通知的数据快照。 */
@Immutable
public class MochiNotificationData internal constructor(
    public val title: String,
    public val subtitle: String?,
    public val message: String?,
    public val time: String?,
    public val icon: (@Composable () -> Unit)?,
    public val durationMillis: Long,
    public val onClick: (() -> Unit)?,
    internal val id: Long,
)

/** 顶部横幅通知状态控制器，通过 [show] 触发，由 [MochiNotificationHost] 渲染。 */
@Stable
public class MochiNotificationState internal constructor() {
    internal var current: MochiNotificationData? by mutableStateOf(null)
    private var seq = 0L

    /** 当前是否有通知请求显示。 */
    public val isVisible: Boolean
        get() = current != null

    /**
     * 显示顶部横幅通知；已有通知显示时原地替换内容与尺寸。
     *
     * @param title 首行主标题
     * @param subtitle 第二行副标题
     * @param message 正文说明（最多两行）
     * @param time 首行右侧时间戳
     * @param icon 左侧应用图标插槽（标准尺寸 [MochiNotificationDefaults.IconSize]）
     * @param durationMillis 自动收起前的停留时长（毫秒），按住期间暂停计时
     * @param onClick 点击横幅时执行的回调（执行后收起）；为 `null` 时点击仅收起
     */
    public fun show(
        title: String,
        subtitle: String? = null,
        message: String? = null,
        time: String? = null,
        icon: (@Composable () -> Unit)? = null,
        durationMillis: Long = 2800L,
        onClick: (() -> Unit)? = null,
    ) {
        current = MochiNotificationData(
            title = title,
            subtitle = subtitle,
            message = message,
            time = time,
            icon = icon,
            durationMillis = durationMillis,
            onClick = onClick,
            id = ++seq,
        )
    }

    /** 收起当前显示的横幅通知。 */
    public fun dismiss() {
        current = null
    }
}

/** 创建并记住 [MochiNotificationState] 实例。 */
@Composable
public fun rememberMochiNotificationState(): MochiNotificationState = remember { MochiNotificationState() }

/**
 * 顶部横幅通知纯色模式配色；主题启用液态玻璃且使用默认配色时自动切换为玻璃前景令牌。
 *
 * @param container 纯色模式下的卡片背景色
 * @param title 主标题与副标题颜色
 * @param message 正文说明颜色
 * @param time 右上角时间戳颜色
 * @param glow 纯色模式下按压时的指尖高光颜色
 */
@Immutable
public data class MochiNotificationColors(val container: Color, val title: Color, val message: Color, val time: Color, val glow: Color)

/** 顶部横幅通知默认几何尺寸与配色。 */
public object MochiNotificationDefaults {
    /** 横幅最大宽度 */
    public val MaxWidth: Dp = 400.dp

    /** 横幅距屏幕左右边缘留白 */
    public val HorizontalMargin: Dp = 12.dp

    /** 横幅稳态距状态栏下沿留白 */
    public val TopMargin: Dp = 8.dp

    /** 横幅连续曲率圆角半径 */
    public val CornerRadius: Dp = 24.dp

    /** 左侧应用图标标准边长 */
    public val IconSize: Dp = 38.dp

    /** 解析当前主题下的横幅通知配色。 */
    @Composable
    public fun colors(
        container: Color = MochiTheme.colorScheme.run { if (isDark) surfaceContainerHigh else surfaceContainerLowest },
        title: Color = MochiTheme.colorScheme.onSurface,
        message: Color = MochiTheme.colorScheme.onSurface.copy(alpha = 0.88f),
        time: Color = MochiTheme.colorScheme.onSurfaceVariant,
        glow: Color = MochiTheme.colorScheme.run { if (isDark) Color.White.copy(alpha = 0.18f) else onSurface.copy(alpha = 0.08f) },
    ): MochiNotificationColors = remember(container, title, message, time, glow) {
        MochiNotificationColors(
            container = container,
            title = title,
            message = message,
            time = time,
            glow = glow,
        )
    }
}
