// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.content

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.lerp
import ui.feice.mochi.utils.smoothstep

/** 渐进缩略图模糊显影默认参数。 */
public object MochiProgressiveImageDefaults {
    /** 原图刚到达时的最大初始模糊半径。 */
    public val MaxBlur: Dp = 18.dp

    /** 默认显影动画时长（毫秒）。 */
    public const val DurationMillis: Int = 420
}

/**
 * 加载期间展示预先模糊的缩略图。原图就绪后逐渐变清晰。
 * 换图时上一张图保留在底层，新图从透明开始显现。
 *
 * @param image 高清目标位图；为 `null` 时处于加载等待态
 * @param modifier 外层修饰符
 * @param thumbnail 极小尺寸缩略图占位；非空时自动烘焙柔和模糊底图
 * @param contentDescription 无障碍描述
 * @param contentScale 图片缩放裁剪方式
 * @param shape 容器 G2 连续圆角裁剪轮廓
 * @param maxBlur 原图显影起点的模糊半径
 * @param skipIfCached 若组件首次挂载时 [image] 已非空，是否跳过动画直接展示清晰原图
 * @param placeholderColor 无缩略图时的兜底占位底色
 * @param revealOverride 可选外部显影进度覆盖（`0f..1f`），用于手势检视或帧采样测试
 */
@Composable
public fun MochiProgressiveImage(
    image: ImageBitmap?,
    modifier: Modifier = Modifier,
    thumbnail: ImageBitmap? = null,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = MochiRoundedRectangle(20.dp),
    maxBlur: Dp = MochiProgressiveImageDefaults.MaxBlur,
    skipIfCached: Boolean = true,
    placeholderColor: Color = MochiTheme.colorScheme.surfaceContainerHighest,
    revealOverride: (() -> Float)? = null,
) {
    val immediate = mochiReduceMotion() || revealOverride != null
    val blurredThumb = remember(thumbnail) { thumbnail?.let { bakeTinyBlurredThumbnail(it) } }
    val target = image ?: blurredThumb
    val full = image != null
    val initiallyReady = full && skipIfCached
    var under by remember {
        mutableStateOf(if (full && !initiallyReady) blurredThumb?.let { PhotoLayer(it, false) } else null)
    }
    var over by remember {
        mutableStateOf(target?.let { PhotoLayer(it, full, if (full && !initiallyReady) 0f else 1f) })
    }

    LaunchedEffect(target, full, immediate) {
        if (immediate) {
            under = null
            over = target?.let { PhotoLayer(it, full) }
            return@LaunchedEffect
        }
        val previous = over
        if (previous != null && previous.bitmap !== target) {
            // 前景还没有盖满时，先退回底图，再换片。中途切回同一张图会从当前进度反向播放。
            if ((under != null && previous.alpha() < 1f) || target == null || under?.bitmap === target) {
                previous.progress.animateTo(0f, PhotoExitSpec)
                over = under
                under = null
            }
        }
        if (target == null) {
            over?.progress?.animateTo(0f, PhotoExitSpec)
            over = null
            return@LaunchedEffect
        }
        if (over?.bitmap !== target) {
            // 冻结上一张的显影进度作为底图。新图使用独立进度，首帧不会沿用上一张的透明度。
            under = over
            over = PhotoLayer(target, full, 0f, replacing = over?.full == true || !full)
        }
        val next = over ?: return@LaunchedEffect
        if (next.progress.value < 1f) {
            next.progress.animateTo(1f, if (next.replacing) PhotoReplaceSpec else ProgressiveRevealSpec)
        }
        under = null
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(placeholderColor, shape),
    ) {
        if (immediate) {
            val progress = (revealOverride?.invoke() ?: 1f).coerceIn(0f, 1f)
            if (blurredThumb != null && (!full || progress < 0.68f)) {
                Image(blurredThumb, if (full) null else contentDescription, Modifier.matchParentSize(), contentScale = contentScale)
            }
            if (image != null) {
                Photo(
                    image,
                    contentDescription,
                    contentScale,
                    maxBlur,
                    { progress },
                    { photoAlpha(progress) },
                )
            }
        } else {
            val current = over
            val base = under
            if (base != null && (current == null || current.alpha() < 1f)) {
                Photo(base.bitmap, null, contentScale, maxBlur, base::reveal, base::alpha)
            }
            if (current != null) {
                Photo(
                    current.bitmap,
                    contentDescription,
                    contentScale,
                    maxBlur,
                    current::reveal,
                    current::alpha,
                )
            }
        }
    }
}

private class PhotoLayer(val bitmap: ImageBitmap, val full: Boolean, initial: Float = 1f, val replacing: Boolean = false) {
    val progress = Animatable(initial)

    fun reveal(): Float = if (full) progress.value else 1f

    fun alpha(): Float = if (replacing || !full) progress.value else photoAlpha(progress.value)
}

private fun photoAlpha(progress: Float): Float = smoothstep(0f, 0.58f, progress)

private val PhotoReplaceSpec = tween<Float>(durationMillis = 280)
private val PhotoExitSpec = tween<Float>(durationMillis = 200)

@Composable
private fun BoxScope.Photo(
    bitmap: ImageBitmap,
    contentDescription: String?,
    contentScale: ContentScale,
    maxBlur: Dp,
    reveal: () -> Float,
    opacity: () -> Float,
) {
    fun activeBlur(): Dp {
        val cur = reveal()
        return if (cur >= 0.995f) 0.dp else maxBlur * (1f - cur)
    }
    Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = Modifier.matchParentSize()
            .graphicsLayer {
                mochiBlurAlpha(opacity(), activeBlur(), continuous = true)
                val sc = lerp(1.035f, 1f, reveal())
                scaleX = sc
                scaleY = sc
            }
            .mochiBlur(continuous = true, radius = ::activeBlur),
    )
}

/**
 * 从原图生成极小尺寸（默认长边 `36px`）的模糊缩略图，供 [MochiProgressiveImage] 的 `thumbnail` 参数使用。
 */
public fun ImageBitmap.createMochiBlurThumbnail(maxDimension: Int = 36): ImageBitmap = bakeTinyBlurredThumbnail(this, maxDimension)

/**
 * 将任意缩略图缩小至不超过 [maxDim] 像素并在 CPU 上执行三遍对称盒式模糊（等效高斯核），
 * 默认长边为 36 像素，结果可作为等待原图时的底图。
 */
internal fun bakeTinyBlurredThumbnail(source: ImageBitmap, maxDim: Int = 36): ImageBitmap {
    val sw = source.width.coerceAtLeast(1)
    val sh = source.height.coerceAtLeast(1)
    val scale = min(1f, maxDim.coerceAtLeast(8).toFloat() / max(sw, sh).toFloat())
    val tw = (sw * scale).roundToInt().coerceAtLeast(4)
    val th = (sh * scale).roundToInt().coerceAtLeast(4)

    return scaledThumbnail(source, tw, th) { pixels ->
        val temp = IntArray(tw * th)
        val radius = max(2, min(tw, th) / 6)
        repeat(3) {
            boxBlurHorizontal(pixels, temp, tw, th, radius)
            boxBlurVertical(temp, pixels, tw, th, radius)
        }
    }
}

internal expect fun scaledThumbnail(source: ImageBitmap, width: Int, height: Int, blur: (IntArray) -> Unit): ImageBitmap

private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val div = 2 * r + 1
    for (y in 0 until h) {
        val row = y * w
        var sumA = 0
        var sumR = 0
        var sumG = 0
        var sumB = 0
        for (k in -r..r) {
            val c = src[row + k.coerceIn(0, w - 1)]
            sumA += (c ushr 24) and 0xFF
            sumR += (c ushr 16) and 0xFF
            sumG += (c ushr 8) and 0xFF
            sumB += c and 0xFF
        }
        for (x in 0 until w) {
            dst[row + x] = ((sumA / div) shl 24) or ((sumR / div) shl 16) or ((sumG / div) shl 8) or (sumB / div)
            val removeIdx = (x - r).coerceIn(0, w - 1)
            val addIdx = (x + r + 1).coerceIn(0, w - 1)
            val cOut = src[row + removeIdx]
            val cIn = src[row + addIdx]
            sumA += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
            sumR += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
            sumG += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
            sumB += (cIn and 0xFF) - (cOut and 0xFF)
        }
    }
}

private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val div = 2 * r + 1
    for (x in 0 until w) {
        var sumA = 0
        var sumR = 0
        var sumG = 0
        var sumB = 0
        for (k in -r..r) {
            val c = src[k.coerceIn(0, h - 1) * w + x]
            sumA += (c ushr 24) and 0xFF
            sumR += (c ushr 16) and 0xFF
            sumG += (c ushr 8) and 0xFF
            sumB += c and 0xFF
        }
        for (y in 0 until h) {
            dst[y * w + x] = ((sumA / div) shl 24) or ((sumR / div) shl 16) or ((sumG / div) shl 8) or (sumB / div)
            val removeIdx = (y - r).coerceIn(0, h - 1)
            val addIdx = (y + r + 1).coerceIn(0, h - 1)
            val cOut = src[removeIdx * w + x]
            val cIn = src[addIdx * w + x]
            sumA += ((cIn ushr 24) and 0xFF) - ((cOut ushr 24) and 0xFF)
            sumR += ((cIn ushr 16) and 0xFF) - ((cOut ushr 16) and 0xFF)
            sumG += ((cIn ushr 8) and 0xFF) - ((cOut ushr 8) and 0xFF)
            sumB += (cIn and 0xFF) - (cOut and 0xFF)
        }
    }
}

private val ProgressiveRevealSpec = tween<Float>(
    durationMillis = MochiProgressiveImageDefaults.DurationMillis,
    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f),
)
