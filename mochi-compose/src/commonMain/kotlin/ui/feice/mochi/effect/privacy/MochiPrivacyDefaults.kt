// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.privacy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiTheme

/**
 * 隐私遮罩视觉样式。
 *
 * 所有样式在隐藏态落定后均不向屏幕绘制原内容像素，无法通过截图、拉高对比度、反卷积或无障碍树还原被遮内容。
 */
public enum class MochiPrivacyStyle {
    /**
     * Telegram 剧透风格点云（默认）：稀疏微粒各自独立执行缓慢随机游走与淡入淡出生命周期循环；
     * 文字与行内控件上采用与内容同色系的单色颗粒，图片与高覆盖率媒体上铺设极度模糊的平滑底色并叠加微光颗粒；
     * 切换显隐时颗粒从点按处向外推散消失或反向聚拢。
     */
    Particles,

    /**
     * 高品质平滑毛玻璃模糊：仅基于抹除字形细节的低清离屏采样经多遍高斯预平滑、双三次连续插值、鲜艳度提亮与防色带微抖动合成细腻毛玻璃；
     * 切换显隐时模糊半径随弹簧平滑收回或恢复。
     */
    Frosted,

    /**
     * 实色圆角涂抹块：使用与主题表面调和的连续圆角实色块遮盖，不取样原内容颜色；
     * 切换显隐时涂抹块像擦除一样从一侧抹开或反向遮回。
     */
    Redacted,
}

/**
 * 应用退入后台或进入系统最近任务概览时的窗口级缩略图保护策略。
 */
public enum class MochiRecentsPolicy {
    /**
     * 按系统能力自动选择（默认）：
     * - Android 13（API 33）及以上调用 `Activity.setRecentsScreenshotEnabled(false)` 关闭最近任务现场缩略图，前台仍允许正常截屏；
     * - Android 6.0 至 12L（API 23–32）在生效期间为宿主窗口添加 `FLAG_SECURE`，防止系统在生命周期重绘完成前抓取明文缩略图。
     */
    Auto,

    /**
     * 仅调用系统最近任务缩略图开关：Android 13+ 禁用最近任务缩略图；
     * Android 12L 及以下不添加 `FLAG_SECURE`，保留前台截屏能力，后台仅依赖 `ON_PAUSE` 同步打码重绘。
     */
    RecentsOnly,

    /**
     * 所有 Android 版本均在生效期间为宿主窗口启用 `FLAG_SECURE`，同时拦截最近任务缩略图、前台截屏与录屏。
     */
    SecureWindow,

    /**
     * 不修改宿主 `Activity` 或 `Window` 标志，仅在生命周期暂停或桌面窗口失焦时执行界面级遮盖。
     */
    None,
}

/**
 * 隐私遮罩与后台自动打码的默认令牌。
 */
public object MochiPrivacyDefaults {
    /** 默认遮罩圆角半径。 */
    public val CornerRadius: Dp = 8.dp

    /** 默认遮罩形状（G2 连续曲率圆角矩形）。 */
    public val Shape: Shape = MochiRoundedRectangle(CornerRadius)

    /**
     * 低分辨率颜色采样的最小单格跨度。
     * 单格尺寸大于常规字号尺度，结合多遍高斯预平滑确保单个字符或笔画特征不会落入独立色格。
     */
    public val MinSampleCellSize: Dp = 14.dp

    /** 低分辨率宏观平滑网格单边最大格数（最高 `16×16`）。 */
    public const val MaxSampleGrid: Int = 16

    /** 大面积或整页遮罩的着色器逻辑粒子数量上限，超出后自动放宽粒子间距，保持稀疏透气。 */
    public const val MaxParticleCount: Int = 1800

    /** 无着色器回退路径（Canvas 批量点绘制）的单节点粒子数量上限。 */
    public const val MaxFallbackParticles: Int = 220

    /** 点云从触点扩散揭开与重新遮盖过渡边缘的柔化羽化宽度。 */
    public val RevealFeather: Dp = 32.dp

    /** [MochiPrivacyStyle.Frosted] 显隐过渡时的峰值光学高斯模糊半径。 */
    public val FrostedBlurRadius: Dp = 24.dp

    /** [MochiPrivacyStyle.Redacted] 单侧擦除与遮回过渡边缘的羽化宽度。 */
    public val RedactedWipeFeather: Dp = 14.dp

    /**
     * [MochiPrivacyStyle.Redacted] 实色涂抹块的默认填充色，随主题深浅色模式自适应。
     */
    @Composable
    @ReadOnlyComposable
    public fun redactedColor(): Color {
        val cs = MochiTheme.colorScheme
        val tint = cs.secondaryContainer.copy(alpha = if (cs.isDark) 0.42f else 0.55f)
        return tint.compositeOver(cs.surfaceContainerHighest)
    }
}
