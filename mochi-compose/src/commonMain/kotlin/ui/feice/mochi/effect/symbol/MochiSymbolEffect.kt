// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.symbol

import androidx.compose.runtime.Immutable

/**
 * 图标符号效果（iOS 17 / 18 SF Symbols 的 `symbolEffect`）。分两类：
 * - [MochiDiscreteSymbolEffect]：离散效果，`trigger` 变一次播一次（弹一下、晃一下、转一圈），用来确认一次操作
 * - [MochiIndefiniteSymbolEffect]：状态效果，`isActive` 为真期间一直持续，变假时平滑回到静止，用来表示一个正在进行的状态
 *   （录音中、处理中）。状态效果只在调用方明确传 `isActive = true` 时才运行，不要拿来做装饰
 *
 * 用 [mochiSymbolEffect] 挂到图标上（[MochiSymbol] 或任何内容）。效果只改图层的缩放、位移、旋转和透明度，不改布局；
 * 变换以内容中心为原点（可用 `transformOrigin` 改，比如铃铛绕顶部晃）。时序与幅度照 iOS 的观感给出，是近似值，
 * 见 [MochiSymbolEffectDefaults]。减弱动态效果时离散效果退化为一次轻微的透明度起伏；状态效果中持续缩放直接切换至目标尺寸，
 * 其余循环效果只保留柔和的透明度起伏。
 */
public sealed interface MochiSymbolEffect {
    /**
     * 弹一下（SF Symbols 的 bounce）：先压一下再弹起。[MochiSymbolBounceDirection.Up] 压扁后放大、微微上抬再落回；
     * [MochiSymbolBounceDirection.Down] 往下压小再带回弹地弹回原样（和 [ui.feice.mochi.effect.content.mochiBounce] 同一手感）。
     */
    @Immutable
    public data class Bounce(val direction: MochiSymbolBounceDirection = MochiSymbolBounceDirection.Up) : MochiDiscreteSymbolEffect

    /**
     * 晃一下（SF Symbols 的 wiggle，iOS 18）：朝 [direction] 摆过去，再来回衰减两下停住。
     * 左右、上下是平移，[MochiSymbolWiggleDirection.Forward] / [MochiSymbolWiggleDirection.Backward] 跟随阅读方向，
     * 顺时针 / 逆时针是绕变换原点的摆动（铃铛：`transformOrigin = TransformOrigin(0.5f, 0.1f)`）。
     */
    @Immutable
    public data class Wiggle(val direction: MochiSymbolWiggleDirection = MochiSymbolWiggleDirection.Clockwise) : MochiDiscreteSymbolEffect

    /**
     * 转一圈（SF Symbols 的 rotate，iOS 18）。离散：从静止加速转一整圈，带一点点过冲后停住；
     * 状态：`isActive` 期间匀速一直转（齿轮、刷新），变假时转完当前这圈减速停在原角度。
     */
    @Immutable
    public data class Rotate(val direction: MochiSymbolRotateDirection = MochiSymbolRotateDirection.Clockwise) :
        MochiDiscreteSymbolEffect,
        MochiIndefiniteSymbolEffect

    /**
     * 缩放（SF Symbols 的 scale）。状态：`isActive` 期间保持放大（[MochiSymbolScaleDirection.Up]）或缩小，变假时弹回原大；
     * 离散：放大 / 缩小一下再回来，用作强调。
     */
    @Immutable
    public data class Scale(val direction: MochiSymbolScaleDirection = MochiSymbolScaleDirection.Up) :
        MochiDiscreteSymbolEffect,
        MochiIndefiniteSymbolEffect

    /** 脉冲（SF Symbols 的 pulse）：透明度降下去再回来。状态：`isActive` 期间一直起伏；离散：起伏一次。 */
    public data object Pulse : MochiDiscreteSymbolEffect, MochiIndefiniteSymbolEffect

    /**
     * 呼吸（SF Symbols 的 breathe，iOS 18）：缓慢放大再缩回。[pulse] 为真时透明度一起起伏（breathe.pulse），
     * 否则只缩放（breathe.plain）。状态：`isActive` 期间一直起伏；离散：一次。
     */
    @Immutable
    public data class Breathe(val pulse: Boolean = false) :
        MochiDiscreteSymbolEffect,
        MochiIndefiniteSymbolEffect
}

/** 能由 `trigger` 触发、播一次的符号效果（见 [mochiSymbolEffect] 的 trigger 版本）。 */
public sealed interface MochiDiscreteSymbolEffect : MochiSymbolEffect

/** `isActive` 期间持续的符号效果（见 [mochiSymbolEffect] 的 isActive 版本）。 */
public sealed interface MochiIndefiniteSymbolEffect : MochiSymbolEffect

/** [MochiSymbolEffect.Bounce] 的方向。 */
public enum class MochiSymbolBounceDirection {
    /** 压扁后放大、上抬再落回 */
    Up,

    /** 往下压小再弹回 */
    Down,
}

/** [MochiSymbolEffect.Wiggle] 的方向。 */
public enum class MochiSymbolWiggleDirection {
    /** 先往左 */
    Left,

    /** 先往右 */
    Right,

    /** 先往阅读方向（从左到右的语言里是右） */
    Forward,

    /** 先往阅读方向的反方向 */
    Backward,

    /** 先往上 */
    Up,

    /** 先往下 */
    Down,

    /** 顺时针摆 */
    Clockwise,

    /** 逆时针摆 */
    CounterClockwise,
}

/** [MochiSymbolEffect.Rotate] 的方向。 */
public enum class MochiSymbolRotateDirection {
    /** 顺时针 */
    Clockwise,

    /** 逆时针 */
    CounterClockwise,
}

/** 缩放方向：[MochiSymbolEffect.Scale] 的放大 / 缩小，也是 [MochiSymbol] 出现、消失时从哪个大小来、到哪个大小去。 */
public enum class MochiSymbolScaleDirection {
    /** 放大（出现时从小长到原大；消失时放大着淡去） */
    Up,

    /** 缩小（出现时从大缩回原大；消失时缩小着淡去） */
    Down,
}

/**
 * 符号效果的播放选项。
 *
 * @param repeatCount 离散效果一次触发连播几遍（至少 1）；状态效果忽略
 * @param speed 速度倍率：2 = 两倍速；时长按它缩短，幅度不变
 */
@Immutable
public data class MochiSymbolEffectOptions(val repeatCount: Int = 1, val speed: Float = 1f) {
    /** 提供按原速播放一次的图标动效配置。 */
    public companion object {
        /** 播一遍、原速 */
        public val Default: MochiSymbolEffectOptions = MochiSymbolEffectOptions()
    }
}

/**
 * 符号效果的时序与幅度。全部是照 iOS 17 / 18 SF Symbols 观感估出来的近似值（没有逆向原生参数），
 * 位移按内容自身的宽高算比例，旋转按度。
 */
public object MochiSymbolEffectDefaults {
    /** bounce.up：先压到的大小（约 80ms 压到） */
    public const val BounceUpSquash: Float = 0.88f

    /** bounce.up：弹起的最大大小（再以阻尼比 0.55 的弹簧落回 1） */
    public const val BounceUpPeak: Float = 1.1f

    /** bounce.up：弹起时上抬的距离 = 超出 1 的部分 × 这个比例 × 高度 */
    public const val BounceLift: Float = 0.5f

    /** bounce.down：往下压到的大小（约 75ms 压到，再按 response 0.34s、阻尼比 0.55 弹回，同 MochiMotionTokens.Bounce） */
    public const val BounceDownDepth: Float = 0.8f

    /** bounce.down：压下时下沉的距离 = 缩小的部分 × 这个比例 × 高度 */
    public const val BounceSink: Float = 0.25f

    /** wiggle：一次晃动的总时长（毫秒），两个来回、逐渐衰减 */
    public const val WiggleDurationMillis: Int = 700

    /** wiggle：平移方向第一下的最大位移（内容宽 / 高的比例） */
    public const val WiggleOffset: Float = 0.12f

    /** wiggle：顺 / 逆时针第一下的最大角度（度） */
    public const val WiggleAngle: Float = 15f

    /** rotate（离散）：转一圈的弹簧 response（毫秒），阻尼比 0.8，约 1 秒停稳 */
    public const val RotateResponseMillis: Int = 700

    /** rotate（状态）：匀速转一圈的时长（毫秒） */
    public const val RotatePeriodMillis: Int = 1000

    /** scale.up 的目标大小 */
    public const val ScaleUp: Float = 1.2f

    /** scale.down 的目标大小 */
    public const val ScaleDown: Float = 0.8f

    /** pulse：最暗时的透明度 */
    public const val PulseMinAlpha: Float = 0.35f

    /** pulse：一次起伏的时长（毫秒） */
    public const val PulsePeriodMillis: Int = 1000

    /** breathe：最大时的大小 */
    public const val BreatheScale: Float = 1.08f

    /** breathe.pulse：最暗时的透明度 */
    public const val BreatheMinAlpha: Float = 0.55f

    /** breathe：一次起伏的时长（毫秒） */
    public const val BreathePeriodMillis: Int = 1600

    /** 减弱动态效果时，离散效果改成一次透明度起伏：最多降掉多少 */
    public const val ReducedDip: Float = 0.45f

    /** 减弱动态效果时那次透明度起伏的时长（毫秒） */
    public const val ReducedDipMillis: Int = 300
}
