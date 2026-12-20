// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.anim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import kotlin.math.acos
import kotlin.math.exp
import kotlin.math.sqrt
import kotlinx.coroutines.currentCoroutineContext

/**
 * 一个可打断的标量。用 remember 保留同一个实例，在 LaunchedEffect 中重新指定目标。
 * 位置与速度跨协程取消保留。拖动用 [snapTo] 接管，松手给 [animateTo] 传每秒的速度。
 * 同一个量只应有一个驱动者。系统关闭动画时立即到位，应用级减弱动态效果时直接调用 [snapTo]。
 */
@Stable
public class MochiSpringState(initialValue: Float) {
    private val motion = Animatable(initialValue.also { require(it.isFinite()) })
    private val mutex = MutatorMutex()

    /** 当前帧的位置，动画中断后保留。 */
    public val value: Float get() = motion.value

    /** 当前动画或最近一次 [snapTo] 的目标位置。 */
    public val targetValue: Float get() = motion.targetValue

    /** 弹簧正在向目标运动时为 true。 */
    public val isRunning: Boolean get() = motion.isRunning

    /** 当前速度，单位为 [value] 的单位每秒。取消后保留，正常结束或直接接管时归零。 */
    public var velocity: Float by mutableFloatStateOf(0f)
        private set

    /** 中断动画，立即移动到 [targetValue] 并将速度归零。 */
    public suspend fun snapTo(targetValue: Float) {
        require(targetValue.isFinite())
        mutex.mutate {
            motion.snapTo(targetValue)
            velocity = 0f
        }
    }

    /**
     * 未传 [initialVelocity] 时继承上一次中断的速度。空间变化选用 [MochiMotionTokens] 的弹簧档位。
     * 允许传入已有的自定义 [AnimationSpec]，具体曲线是否使用初速由该规格决定。
     */
    public suspend fun animateTo(
        targetValue: Float,
        animationSpec: AnimationSpec<Float> = MochiMotionTokens.Control,
        initialVelocity: Float? = null,
    ) {
        require(targetValue.isFinite())
        if ((currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f) <= 0f) {
            snapTo(targetValue)
            return
        }
        mutex.mutate {
            val speed = (initialVelocity ?: velocity).takeIf { it.isFinite() } ?: 0f
            // Animatable 在协程取消时会清零内部速度。单独保存最后一帧，下一次改目标时交还给弹簧。
            motion.animateTo(targetValue, animationSpec, initialVelocity = speed) {
                this@MochiSpringState.velocity = velocity
            }
            velocity = 0f
        }
    }

    /**
     * 给静止点 [restValue] 一个初速，压下与回弹共用一根弹簧。静止时第一次峰值相对静止点为 [amplitude]。
     * 负数表示先向较小值运动。再次触发时位置连续，初速由本次冲量指定。
     */
    public suspend fun pulse(restValue: Float, amplitude: Float) {
        require(amplitude.isFinite())
        val spring = MochiMotionTokens.bounceSpring
        val z = spring.dampingRatio
        // 欠阻尼解的第一处速度零点。由位移反求初速，不等待压下动画结束。
        val gain = sqrt(spring.stiffness) * exp(z * acos(z) / sqrt(1f - z * z))
        animateTo(restValue, spring, initialVelocity = amplitude * gain)
    }
}
