// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.symbol

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ui.feice.mochi.theme.LocalContentColor
import ui.feice.mochi.utils.smoothstep

/**
 * 可变颜色的点亮方式（SF Symbols 的 variableColor）。
 *
 * @param cumulative false = 逐层（iterative）：一次只亮一层，从第一层走到最后一层；
 *   true = 累积（cumulative）：一层层亮起来并保持，亮满后一起暗回去
 * @param reversing 走到头后原路返回（亮满后从最后一层往回暗）
 * @param hideInactiveLayers 没亮的层完全隐去；false 时变暗到 [MochiVariableColorDefaults.InactiveAlpha]
 */
@Immutable
public data class MochiVariableColorStyle(
    val cumulative: Boolean = false,
    val reversing: Boolean = false,
    val hideInactiveLayers: Boolean = false,
)

/** 可变颜色的时序与透明度（近似 iOS 观感）。 */
public object MochiVariableColorDefaults {
    /** 每一层走过的时长（毫秒）；一遍 = (层数 + 1) × 它，往返时 = 2 × 层数 × 它 */
    public const val StepMillis: Int = 200

    /** 没亮的层的透明度 */
    public const val InactiveAlpha: Float = 0.3f
}

/**
 * 分层图标的可变颜色（SF Symbols 的 variableColor 近似）：[layers] 按点亮顺序叠在一起画（比如 Wi-Fi 的点和三道弧），
 * 静止时按 [value] 显示强度（`value > i / 层数` 的层亮着，其余变暗），[trigger] 变一次按 [style] 依次点亮一遍，
 * [isActive] 为真期间循环点亮（搜索中、连接中），变假时平滑回到 [value] 的样子。
 *
 * 只改各层透明度，不缩放不位移，减弱动态效果时照常。各层应同尺寸、同视口，按它们自己的坐标叠放。
 *
 * @param value 静止时的强度 0..1
 * @param trigger 变成新的非 null / 非 false 值时点亮一遍（第一次组合不播）
 * @param isActive 为真期间循环点亮；状态提示，由调用方的状态驱动
 * @param options 一次触发连播几遍、速度倍率
 */
@Composable
public fun MochiVariableColorSymbol(
    layers: ImmutableList<ImageVector>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = MochiSymbolDefaults.Size,
    value: Float = 1f,
    trigger: Any? = null,
    isActive: Boolean = false,
    style: MochiVariableColorStyle = MochiVariableColorStyle(),
    options: MochiSymbolEffectOptions = MochiSymbolEffectOptions.Default,
) {
    val painters = ArrayList<VectorPainter>(layers.size)
    for (layer in layers) {
        key(layer) { painters.add(rememberVectorPainter(layer)) }
    }
    val filter = remember(tint) { if (tint != Color.Unspecified) ColorFilter.tint(tint) else null }
    val scope = rememberCoroutineScope()
    val driver = remember { VariableColorDriver(trigger) }
    driver.period = variablePeriod(layers.size, style)
    driver.speed = options.speed.coerceAtLeast(0.01f)
    LaunchedEffect(trigger) { driver.onTrigger(trigger, options.repeatCount.coerceAtLeast(1), scope) }
    LaunchedEffect(isActive) { driver.setActive(isActive, scope) }

    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    Canvas(modifier.then(semantics).size(size)) {
        val n = painters.size
        if (n == 0) return@Canvas
        val inactive = if (style.hideInactiveLayers) 0f else MochiVariableColorDefaults.InactiveAlpha
        val env = driver.envelope.coerceIn(0f, 1f)
        val u = if (env > 0f) (driver.time / driver.period).let { it - floor(it) } else 0f
        for (i in 0 until n) {
            val rest = if (value > i.toFloat() / n) 1f else inactive
            val a = if (env > 0f) {
                val lit = inactive + (1f - inactive) * layerBrightness(i, n, u, style)
                rest + (lit - rest) * env
            } else {
                rest
            }
            if (a <= 0.001f) continue
            with(painters[i]) { draw(this@Canvas.size, alpha = a.coerceIn(0f, 1f), colorFilter = filter) }
        }
    }
}

/** 一遍的时长（秒，原速） */
private fun variablePeriod(n: Int, style: MochiVariableColorStyle): Float {
    val step = MochiVariableColorDefaults.StepMillis / 1000f
    val k = max(n, 1)
    return if (style.reversing) 2f * k * step else (k + 1) * step
}

/** 第 [i] 层在一遍里进度 [u] 时的亮度 0..1 */
private fun layerBrightness(i: Int, n: Int, u: Float, style: MochiVariableColorStyle): Float {
    val tri = 1f - abs(2f * u - 1f)
    return if (!style.cumulative) {
        // 亮的位置从第一层之前走到最后一层之后（往返时走到最后一层再回来）
        val c = if (style.reversing) -1f + tri * n else -1f + u * (n + 1)
        smoothstep(0f, 1f, 1f - abs(c - i))
    } else if (style.reversing) {
        smoothstep(0f, 1f, (tri * n - i).coerceIn(0f, 1f))
    } else {
        // 前 75% 一层层亮满，后 25% 一起暗回去
        val fill = smoothstep(0f, 1f, (u / 0.75f * n - i).coerceIn(0f, 1f))
        fill * (1f - smoothstep(0.75f, 1f, u))
    }
}

/** 驱动可变颜色的时钟：离散触发播 N 遍，状态开着时循环；强度包络让静止样子和点亮动画之间平滑交接 */
private class VariableColorDriver(private var lastTrigger: Any?) {
    var time by mutableFloatStateOf(0f)
    var envelope by mutableFloatStateOf(0f)
    var period = 1f
    var speed = 1f

    private var end = 0f
    private var discretePlaying = false
    private var wantActive = false
    private val spring = SymbolSpring()
    private var clock = 0f
    private var job: Job? = null

    fun onTrigger(t: Any?, cycles: Int, scope: CoroutineScope) {
        if (t == lastTrigger) return
        lastTrigger = t
        if (t == null || t == false || wantActive) return
        if (job?.isActive == true && discretePlaying) {
            end = max(end, (floor(time / period) + 1f + cycles) * period)
            return
        }
        if (job?.isActive != true) {
            time = 0f
            clock = 0f
        }
        discretePlaying = true
        end = time + cycles * period
        start(scope)
    }

    fun setActive(active: Boolean, scope: CoroutineScope) {
        if (active == wantActive) return
        wantActive = active
        if (active) {
            if (job?.isActive != true) {
                time = 0f
                clock = 0f
                spring.snap(0f)
            } else if (discretePlaying) {
                spring.snap(envelope)
            }
            discretePlaying = false
            spring.retarget(1f, clock, SymbolCurves.FadeInResponse, 1f)
        } else {
            spring.retarget(0f, clock, SymbolCurves.FadeOutResponse, 1f)
        }
        start(scope)
    }

    private fun running(): Boolean = if (discretePlaying) time < end else wantActive || !spring.settled(clock)

    private fun step(dt: Float) {
        clock += dt
        if (discretePlaying) {
            time = min(end, time + dt * speed)
            val ramp = min(EnvelopeRamp, period * 0.25f)
            envelope = smoothstep(0f, ramp, time) * (1f - smoothstep(end - ramp, end, time))
        } else {
            // 一直开着时只留一遍以内的时间，长时间运行也不丢精度
            time = (time + dt * speed) % (period * 64f)
            envelope = spring.value(clock)
        }
    }

    private fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        job = scope.launch {
            var last = -1L
            try {
                while (running()) {
                    withFrameNanos { now ->
                        val dt = if (last < 0L) 0f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                        last = now
                        step(dt)
                    }
                }
            } finally {
                discretePlaying = false
                if (!wantActive) {
                    envelope = 0f
                    time = 0f
                }
            }
        }
    }
}

/** 离散播放开头、结尾的淡入淡出时长（秒）：静止样子和点亮动画之间不硬切 */
private const val EnvelopeRamp = 0.12f
