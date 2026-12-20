// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.navigation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.MochiSprings
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.utils.lerp
import ui.feice.mochi.utils.needsGlBlur
import ui.feice.mochi.utils.smoothstep
import ui.feice.mochi.utils.supportsBlur

/**
 * [MochiNavHost] 与 [MochiNavigator.push] 支持的页面切换动画预设。
 *
 * 所有预设统一基于 [MochiSprings] / [MochiMotionTokens] 弹簧令牌驱动，支持推入、返回、中途任意时刻反向打断连续衔接，
 * 以及系统预测性返回、应用内手势返回、桌面端鼠标侧键与 `Alt+←` 返回：
 * - Android 与桌面端默认均采用 [IosPush]（横向视差侧推、底层压暗与共享顶栏原位变形；桌面端全屏默认不附加回退圆角）；
 * - [DesktopVertical] 作为可选纵向共享轴预设保留。
 */
public enum class MochiPageTransition {
    /**
     * 桌面纵向共享轴转场（可选预设）：
     * 旧页正文先行向下微移 `24.dp` 并淡出净空，随后新页正文自上方 `-24.dp` 下落并淡入，任意帧两页内容零重叠；
     * 返回方向沿垂直轴对称反向（顶页向下微移淡出，底页自上方下落淡入）。顶栏保持原位静止（标题模糊过渡、共享顶栏按钮原位变形），全屏直角、不缩放底层。
     */
    DesktopVertical,

    /**
     * iOS 标准横向侧推（Android 与桌面端平台默认）：
     * 新页自尾端向首端全幅推入，底层页以 `30%` 视差反向退让并压暗（桌面端全屏不附加回退圆角，面板内不压暗逻辑与 Android 一致），支持共享顶栏控件原位变形。
     */
    IosPush,

    /**
     * iOS 底部模态面板升起（Page Sheet Modal）：
     * 新页作为顶部连续圆角模态卡自底部升起并保留顶部堆叠留白，底层页向后景深退缩至 `0.94×` 并压暗；返回时向下滑落退出。
     */
    IosModal,

    /**
     * iOS 全屏覆盖升起（Full-Screen Cover）：
     * 新页作为不透明全屏页面自底边垂直升起盖满窗口，底层页原位保持 `1.0×` 静止并渐暗；返回时整页垂直下滑退出。
     */
    IosCover,

    /**
     * iOS 18 缩放展开（Navigation Transition `.zoom`）：
     * 配合 [mochiNavSource] 与 `push(route, MochiPageTransition.IosZoom, from = key)` 时执行完整源卡片到整页的 G2 连续变形；
     * 未指定来源卡片时按纵深缩放交替：旧页向近处放大至 `1.06×` 先行淡出，新页随后自 `0.90×` 放大淡入，避免双页内容重叠。
     */
    IosZoom,

    /**
     * Mochi 景深侧推（Depth Push）：
     * 新页带 G2 连续曲率圆角轮廓自尾端全幅推入，底层页作为实体卡片向纵深缩小至 `0.93×`、向首端视差退让 `12%` 并渐显 G2 圆角与柔和压暗；返回时对称恢复。
     */
    MochiDepthPush,

    /**
     * Mochi 卡片抬升（Card Lift）：
     * 配合 [mochiNavSource] 与 `from = key` 时以微弹性实体曲线将来源卡片连续展开为整页；
     * 未指定来源时新页作为 `28.dp` G2 连续圆角实体卡片自下方 `+56.dp`、`0.92×` 轻盈抬升铺满窗口，底层页退缩至 `0.95×` 并压暗，返回时临界阻尼平滑收拢。
     */
    MochiCardLift,

    /**
     * Mochi 底部上推（Bottom Push）：
     * 新页带顶部 `26.dp` G2 连续圆角自底边整幅向上推入铺满窗口，底层页同步向上视差推走 `22%` 并微缩至 `0.96×` 压暗；支持未消费向下拖动跟手返回。
     */
    MochiBottomPush,

    /**
     * Mochi 柔焦交叉（Blur Crossfade）：
     * 底层页保持不透明托底并随覆盖进度柔和散焦模糊、微缩至 `0.97×`，顶层页自带实色画布从柔焦与 `1.03×` 微放大中凝聚清晰（不支持硬件模糊的设备自动降级为缩放淡化）。
     */
    MochiBlurFade,

    /**
     * Material 3 共享轴 X（Shared Axis X）：
     * 新页带实色画布自尾端 `+36.dp` 滑入并淡入覆盖，旧页同步向首端位移 `-36.dp` 退让；返回时沿水平轴对称反向。
     */
    MaterialSharedAxisX,

    /**
     * Material 3 共享轴 Y（Shared Axis Y）：
     * 新页带实色画布自下方 `+36.dp` 升起并淡入覆盖，旧页同步向上位移 `-36.dp` 退让；返回时沿垂直轴对称反向。
     */
    MaterialSharedAxisY,

    /**
     * Material 3 共享轴 Z（Shared Axis Z）：
     * 新页带实色画布自 `0.88×` 放大至 `1.0×` 淡入覆盖，旧页同步沿纵深放大至 `1.08×` 退让；返回时顶页缩回 `0.88×` 淡出。
     */
    MaterialSharedAxisZ,

    /**
     * Material 3 淡入穿透（Fade Through）：
     * 在恒定主题分组背景画布上先出后入：旧页先行原位微敛淡出净空，新页随后自 `0.92×` 舒展至 `1.0×` 并淡入，避免两页文字重叠。
     */
    MaterialFadeThrough,

    /**
     * Material 3 容器变换（Container Transform）：
     * 配合 [mochiNavSource] 与 `from = key` 时以临界阻尼无回弹曲线（约 `450–480ms`）将来源容器连续展开为目标页；
     * 未指定来源时自居中 `28.dp` G2 圆角卡片容器平稳舒展至全窗口轮廓，返回时收拢回容器。
     */
    MaterialContainerTransform,

    /**
     * Material 3 淡入淡出（Fade）：
     * 底层页保持原位不透明托底，顶层页实色背景先行遮蔽旧页后，内容自 `0.80×` 放大至 `1.0×` 并在前约 `150ms` 线性显影至不透明，退出约 `75–80ms` 快速收起。
     */
    MaterialFade,
    ;

    public companion object {
        /**
         * 当前运行平台的默认无源页面转场：Android 与 Desktop 均为 [IosPush]（桌面端默认不附加回退圆角）。
         */
        public val PlatformDefault: MochiPageTransition
            get() = platformDefaultPageTransition()
    }
}

/** 该转场在提供 `from = sourceKey` 时是否启用 `mochiNavSource` 连续容器变形管线。 */
internal val MochiPageTransition.supportsSourceMorph: Boolean
    get() = this == MochiPageTransition.IosZoom ||
        this == MochiPageTransition.MaterialContainerTransform ||
        this == MochiPageTransition.MochiCardLift

/** 该转场是否启用共享顶栏控件原位分裂/汇合变形（适用于全幅整页切换的 [IosPush] 与 [DesktopVertical]；底部升起模态不接管父页顶栏）。 */
internal val MochiPageTransition.usesSharedTopBar: Boolean
    get() = this == MochiPageTransition.IosPush || this == MochiPageTransition.DesktopVertical

/** 该转场在完全打开静止（`progress == 1f`）后是否完全遮挡底层页面（[MochiPageTransition.IosModal] 顶部留出堆叠边，不隐藏底层）。 */
internal val MochiPageTransition.hidesUnderlyingAtRest: Boolean
    get() = this != MochiPageTransition.IosModal

/** 该转场在转场进行中是否需要在底层页面上方绘制独立压暗遮罩层。 */
internal val MochiPageTransition.usesUnderScrimOverlay: Boolean
    get() = when (this) {
        MochiPageTransition.IosPush,
        MochiPageTransition.IosModal,
        MochiPageTransition.IosCover,
        MochiPageTransition.MochiDepthPush,
        MochiPageTransition.MochiCardLift,
        MochiPageTransition.MochiBottomPush,
        -> true

        MochiPageTransition.DesktopVertical,
        MochiPageTransition.IosZoom,
        MochiPageTransition.MochiBlurFade,
        MochiPageTransition.MaterialSharedAxisX,
        MochiPageTransition.MaterialSharedAxisY,
        MochiPageTransition.MaterialSharedAxisZ,
        MochiPageTransition.MaterialFadeThrough,
        MochiPageTransition.MaterialContainerTransform,
        MochiPageTransition.MaterialFade,
        -> false
    }

/** 该转场在无源模式下是否将底层页面向纵深缩小退让（宿主需在缩退卡片四周铺设柔和纵深衬底，避免亮色闪纯黑或暗色闪亮边）。 */
internal val MochiPageTransition.recessesUnderlyingInDepth: Boolean
    get() = this == MochiPageTransition.IosModal ||
        this == MochiPageTransition.MochiDepthPush ||
        this == MochiPageTransition.MochiCardLift ||
        this == MochiPageTransition.MochiBottomPush

/** 该转场是否支持在页面未消费的纵向向下拖动中直接跟手收起（用于自底部升起的模态、全屏覆盖与底部上推页）。 */
internal val MochiPageTransition.supportsDownwardSwipeDismiss: Boolean
    get() = this == MochiPageTransition.IosModal ||
        this == MochiPageTransition.IosCover ||
        this == MochiPageTransition.MochiBottomPush

internal fun MochiPageTransition.enterSpring(spec: MochiNavSpec): AnimationSpec<Float> = when (this) {
    MochiPageTransition.IosPush,
    MochiPageTransition.DesktopVertical,
    MochiPageTransition.MochiDepthPush,
    MochiPageTransition.MochiBottomPush,
    MochiPageTransition.MochiBlurFade,
    -> spec.push

    MochiPageTransition.MochiCardLift -> MochiMotionTokens.Present

    MochiPageTransition.IosModal -> DesktopModalEnterSpring

    MochiPageTransition.IosCover -> CoverSpring

    MochiPageTransition.IosZoom -> ZoomNoSourceSpring

    MochiPageTransition.MaterialSharedAxisX,
    MochiPageTransition.MaterialSharedAxisY,
    MochiPageTransition.MaterialSharedAxisZ,
    MochiPageTransition.MaterialFadeThrough,
    -> MaterialSharedAxisSpring

    MochiPageTransition.MaterialContainerTransform -> MaterialContainerSpring

    MochiPageTransition.MaterialFade -> MaterialFadeEnterSpec
}

internal fun MochiPageTransition.exitSpring(spec: MochiNavSpec): AnimationSpec<Float> = when (this) {
    MochiPageTransition.IosPush,
    MochiPageTransition.DesktopVertical,
    MochiPageTransition.MochiDepthPush,
    MochiPageTransition.MochiCardLift,
    MochiPageTransition.MochiBottomPush,
    MochiPageTransition.MochiBlurFade,
    -> spec.push

    MochiPageTransition.IosModal -> DesktopModalExitSpring

    MochiPageTransition.IosCover -> CoverSpring

    MochiPageTransition.IosZoom -> ZoomNoSourceSpring

    MochiPageTransition.MaterialSharedAxisX,
    MochiPageTransition.MaterialSharedAxisY,
    MochiPageTransition.MaterialSharedAxisZ,
    MochiPageTransition.MaterialFadeThrough,
    -> MaterialSharedAxisSpring

    MochiPageTransition.MaterialContainerTransform -> MaterialContainerSpring

    MochiPageTransition.MaterialFade -> MaterialFadeExitSpec
}

/** `MaterialContainerTransform` 带 `mochiNavSource` 时统一使用的无回弹临界阻尼容器弹簧（约 450–480ms）。 */
internal val MaterialContainerMorphSpring: AnimationSpec<Float> =
    MochiSprings.smooth(480, visibilityThreshold = 0.0002f)

private val DesktopModalEnterSpring: AnimationSpec<Float> =
    MochiSprings.smooth(420, visibilityThreshold = 0.0005f)
private val DesktopModalExitSpring: AnimationSpec<Float> =
    MochiSprings.smooth(360, visibilityThreshold = 0.0005f)
private val CoverSpring: AnimationSpec<Float> =
    MochiSprings.smooth(400, visibilityThreshold = 0.0005f)
private val ZoomNoSourceSpring: AnimationSpec<Float> =
    MochiSprings.smooth(400, visibilityThreshold = 0.0005f)
private val MaterialSharedAxisSpring: AnimationSpec<Float> =
    MochiSprings.smooth(460, visibilityThreshold = 0.0005f)
private val MaterialContainerSpring: AnimationSpec<Float> =
    MochiSprings.smooth(480, visibilityThreshold = 0.0005f)
private val MaterialFadeEnterSpec: AnimationSpec<Float> =
    tween(durationMillis = 200, easing = LinearEasing)
private val MaterialFadeExitSpec: AnimationSpec<Float> =
    tween(durationMillis = 80, easing = LinearEasing)

internal val ModalTopRestGap = 24.dp
internal val ModalTopCornerRadius = 22.dp
internal val MaterialSharedAxisDistance = 36.dp
internal val MaterialContainerFallbackCorner = 28.dp
internal val MochiCardLiftCorner = 28.dp
internal val MochiCardLiftOffset = 56.dp
internal val MochiPushMovingCorner = 26.dp
internal val DesktopVerticalShift = 24.dp
internal const val MochiDepthUnderShift = 0.12f
internal const val MochiBottomUnderShift = 0.22f

/**
 * 零分配页面图层变换缓冲：由被覆盖底层页、前景活动页、G2 圆角遮罩与独立压暗层共用同一套几何计算，消除多处重复公式。
 */
internal class NavSlideTransformBuf {
    var tx: Float = 0f
    var ty: Float = 0f
    var scale: Float = 1f
    var origin: TransformOrigin = TransformOrigin.Center
    var alpha: Float = 1f
    var contentAlpha: Float = 1f
    var contentScale: Float = 1f
    var blurPx: Float = 0f
    var clipRect: Rect = Rect.Zero
    var hasCustomClipRect: Boolean = false
    var tl: Float = 0f
    var tr: Float = 0f
    var br: Float = 0f
    var bl: Float = 0f

    fun reset(fullSize: Size) {
        tx = 0f
        ty = 0f
        scale = 1f
        origin = TransformOrigin.Center
        alpha = 1f
        contentAlpha = 1f
        contentScale = 1f
        blurPx = 0f
        clipRect = Rect(Offset.Zero, fullSize)
        hasCustomClipRect = false
        tl = 0f
        tr = 0f
        br = 0f
        bl = 0f
    }

    val hasRoundedCorners: Boolean
        get() = maxOf(tl, tr, br, bl) > 0.5f

    fun setUniformCorners(radius: Float) {
        tl = radius
        tr = radius
        br = radius
        bl = radius
    }

    fun setCorners(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float) {
        tl = topLeft
        tr = topRight
        br = bottomRight
        bl = bottomLeft
    }
}

/** 计算被上层无源页面 [aboveTr] 覆盖时（覆盖进度 [rawCover] ∈ 0..1），底层页面的几何变换、透明度、模糊与圆角。 */
internal fun computeUnderSlideTransform(
    aboveTr: MochiPageTransition,
    rawCover: Float,
    aboveReverse: Boolean = false,
    size: Size,
    isRtl: Boolean,
    density: Density,
    out: NavSlideTransformBuf,
) {
    out.reset(size)
    val cover = rawCover.coerceIn(0f, 1f)
    if (cover <= 0f) return
    val dir = if (isRtl) 1f else -1f

    when (aboveTr) {
        MochiPageTransition.DesktopVertical -> {
            // 桌面纵向共享轴：外层保持 0,0 直角整窗与 1.0x 尺寸，旧页在前 ~35% 先行淡出（正文微移由内层承接，顶栏保持原位静止）
            out.alpha = underSequentialAlpha(cover, aboveReverse)
        }

        MochiPageTransition.IosPush -> {
            out.tx = -SlideUnderShift * size.width * cover
        }

        MochiPageTransition.IosModal -> {
            out.scale = lerp(1f, 0.94f, cover)
            out.origin = TransformOrigin(0.5f, 0f)
            out.ty = with(density) { 10.dp.toPx() } * cover
            out.setUniformCorners(with(density) { 16.dp.toPx() } * cover)
        }

        MochiPageTransition.IosCover,
        MochiPageTransition.MaterialContainerTransform,
        MochiPageTransition.MaterialFade,
        -> Unit

        MochiPageTransition.IosZoom -> {
            out.scale = lerp(1f, 1.06f, underSequentialShift(cover, aboveReverse))
            out.alpha = underSequentialAlpha(cover, aboveReverse)
        }

        MochiPageTransition.MochiDepthPush -> {
            out.tx = dir * MochiDepthUnderShift * size.width * cover
            out.scale = lerp(1f, 0.93f, cover)
            out.setUniformCorners(with(density) { 22.dp.toPx() } * smoothstep(0f, 0.35f, cover))
        }

        MochiPageTransition.MochiCardLift -> {
            out.scale = lerp(1f, 0.95f, cover)
            out.ty = with(density) { 8.dp.toPx() } * cover
            out.setUniformCorners(with(density) { 18.dp.toPx() } * smoothstep(0f, 0.35f, cover))
        }

        MochiPageTransition.MochiBottomPush -> {
            out.ty = -MochiBottomUnderShift * size.height * cover
            out.scale = lerp(1f, 0.96f, cover)
            out.setUniformCorners(with(density) { 18.dp.toPx() } * smoothstep(0f, 0.35f, cover))
        }

        MochiPageTransition.MochiBlurFade -> {
            // 底层全程保持 1.0x 满幅不透明托底并做边缘钳位光学散焦模糊，杜绝缩放露边与闪灰闪黑
            out.blurPx = with(density) { 14.dp.toPx() } * smoothstep(0f, 0.78f, cover)
        }

        MochiPageTransition.MaterialSharedAxisX -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.tx = dir * dist * smoothstep(0f, 0.56f, cover)
            // 在恒定页面背景画布上旧页前段先行退让淡出，避免两页清晰文字在中段重叠产生重影
            out.alpha = 1f - smoothstep(0.05f, 0.48f, cover)
        }

        MochiPageTransition.MaterialSharedAxisY -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.ty = -dist * smoothstep(0f, 0.56f, cover)
            out.alpha = 1f - smoothstep(0.05f, 0.48f, cover)
        }

        MochiPageTransition.MaterialSharedAxisZ -> {
            out.scale = lerp(1f, 1.08f, smoothstep(0f, 0.56f, cover))
            out.alpha = 1f - smoothstep(0.05f, 0.48f, cover)
        }

        MochiPageTransition.MaterialFadeThrough -> {
            // 先出后入：前段在恒定主题分组背景画布上先行微敛淡出净空，与后段上层舒展淡入平滑交接
            out.scale = lerp(1f, 0.96f, smoothstep(0.04f, 0.48f, cover))
            out.alpha = 1f - smoothstep(0.04f, 0.48f, cover)
        }
    }
}

/** 计算前景无源页面自身按预设 [selfTr] 在进度 [rawProgress]（允许微回弹如 1.01f）下的几何变换、透明度、模糊与圆角。 */
internal fun computeOverSlideTransform(
    selfTr: MochiPageTransition,
    rawProgress: Float,
    selfReverse: Boolean = false,
    size: Size,
    activeCorners: MochiScreenCorners,
    fallbackCornerPx: Float,
    isRtl: Boolean,
    density: Density,
    out: NavSlideTransformBuf,
) {
    out.reset(size)
    val p = rawProgress.coerceIn(0f, 1f)
    val dir = if (isRtl) -1f else 1f
    val c = activeCorners

    fun lerpToScreenCorners(startRadius: Float, frac: Float) {
        if (frac >= 0.999f) {
            out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
        } else {
            out.setCorners(
                lerp(startRadius, c.topLeft, frac),
                lerp(startRadius, c.topRight, frac),
                lerp(startRadius, c.bottomRight, frac),
                lerp(startRadius, c.bottomLeft, frac),
            )
        }
    }

    when (selfTr) {
        MochiPageTransition.DesktopVertical -> {
            out.alpha = topSequentialAlpha(p, selfReverse)
            if (c != MochiScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MochiPageTransition.IosPush -> {
            out.tx = size.width * (1f - p)
            fun resolve(raw: Float): Float = if (raw > 0.5f) raw else fallbackCornerPx
            if (p < 0.999f) {
                out.setCorners(resolve(c.topLeft), resolve(c.topRight), resolve(c.bottomRight), resolve(c.bottomLeft))
            } else if (c != MochiScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MochiPageTransition.IosModal -> {
            val topGap = min(with(density) { ModalTopRestGap.toPx() }, size.height * 0.08f)
            out.ty = lerp(size.height, topGap, p)
            val topR = with(density) { ModalTopCornerRadius.toPx() }
            out.setCorners(topR, topR, c.bottomRight, c.bottomLeft)
        }

        MochiPageTransition.IosCover -> {
            out.ty = size.height * (1f - p)
            if (c != MochiScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MochiPageTransition.IosZoom -> {
            val rem = topSequentialShift(p, selfReverse)
            out.scale = lerp(1f, 0.90f, rem)
            out.alpha = topSequentialAlpha(p, selfReverse)
            val r0 = with(density) { 20.dp.toPx() }
            out.setCorners(
                lerp(c.topLeft, r0, rem),
                lerp(c.topRight, r0, rem),
                lerp(c.bottomRight, r0, rem),
                lerp(c.bottomLeft, r0, rem),
            )
        }

        MochiPageTransition.MochiDepthPush -> {
            out.tx = dir * size.width * (1f - p)
            val r0 = with(density) { MochiPushMovingCorner.toPx() }
            lerpToScreenCorners(r0, smoothstep(0.72f, 1f, p))
        }

        MochiPageTransition.MochiCardLift -> {
            out.scale = lerp(0.92f, 1f, p)
            out.ty = with(density) { MochiCardLiftOffset.toPx() } * (1f - p)
            out.alpha = smoothstep(0f, 0.12f, p)
            lerpToScreenCorners(with(density) { MochiCardLiftCorner.toPx() }, smoothstep(0.45f, 1f, p))
        }

        MochiPageTransition.MochiBottomPush -> {
            out.ty = size.height * (1f - p)
            val topR0 = with(density) { MochiPushMovingCorner.toPx() }
            val settle = smoothstep(0.76f, 1f, p)
            out.setCorners(
                lerp(topR0, c.topLeft, settle),
                lerp(topR0, c.topRight, settle),
                c.bottomRight,
                c.bottomLeft,
            )
        }

        MochiPageTransition.MochiBlurFade -> {
            out.scale = lerp(1.025f, 1f, p)
            out.alpha = smoothstep(0.06f, 0.88f, p)
            out.blurPx = if (p >= 0.995f) 0f else with(density) { 12.dp.toPx() } * (1f - smoothstep(0.14f, 0.92f, p))
            if (c != MochiScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MochiPageTransition.MaterialSharedAxisX -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.tx = dir * dist * (1f - smoothstep(0.32f, 1f, p))
            out.alpha = smoothstep(0.38f, 0.95f, p)
        }

        MochiPageTransition.MaterialSharedAxisY -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.ty = dist * (1f - smoothstep(0.32f, 1f, p))
            out.alpha = smoothstep(0.38f, 0.95f, p)
        }

        MochiPageTransition.MaterialSharedAxisZ -> {
            out.scale = lerp(0.90f, 1f, smoothstep(0.32f, 1f, p))
            out.alpha = smoothstep(0.38f, 0.95f, p)
        }

        MochiPageTransition.MaterialFadeThrough -> {
            out.scale = lerp(0.92f, 1f, smoothstep(0.38f, 1f, p))
            out.alpha = smoothstep(0.40f, 0.96f, p)
        }

        MochiPageTransition.MaterialContainerTransform -> {
            out.scale = lerp(0.86f, 1f, p)
            out.ty = with(density) { 24.dp.toPx() } * (1f - p)
            out.alpha = smoothstep(0f, 0.14f, p)
            lerpToScreenCorners(with(density) { MaterialContainerFallbackCorner.toPx() }, smoothstep(0.30f, 1f, p))
        }

        MochiPageTransition.MaterialFade -> {
            // M3 Fade：顶层全幅实色背景先快速不透明遮蔽旧页，内容随后自 0.80x 放大并在前约 150ms（p <= 0.75）线性到 1，彻底消除两页文字重影
            out.alpha = (p / 0.34f).coerceIn(0f, 1f)
            out.contentAlpha = ((p - 0.32f) / 0.43f).coerceIn(0f, 1f)
            val scalePhase = ((p - 0.24f) / 0.76f).coerceIn(0f, 1f)
            val easedScale = 1f - (1f - scalePhase) * (1f - scalePhase)
            out.contentScale = lerp(0.80f, 1f, easedScale)
        }
    }
}

private const val ClampBlurStepRatio = 1.4f
private val LnClampBlurStep = ln(ClampBlurStepRatio)
private const val MaxClampBlurLevel = 11
private val PageClampBlurCache = arrayOfNulls<RenderEffect>(MaxClampBlurLevel + 1)

/** 页面级边缘钳位（[TileMode.Clamp]）分档模糊缓存：防止全屏模糊在窗口四边产生半透明黑框，且同档零重复分配。 */
internal fun mochiPageClampBlur(blurPx: Float): RenderEffect? {
    if (blurPx <= 0.6f || needsGlBlur || !MochiGraphics.blur || !supportsBlur) return null
    val scaled = blurPx * MochiGraphics.blurScale
    if (!scaled.isFinite() || scaled < 0.75f) return null
    val level = (ln(scaled) / LnClampBlurStep).roundToInt().coerceIn(0, MaxClampBlurLevel)
    return PageClampBlurCache[level] ?: run {
        val radius = ClampBlurStepRatio.pow(level)
        BlurEffect(radius, radius, TileMode.Clamp).also { PageClampBlurCache[level] = it }
    }
}
