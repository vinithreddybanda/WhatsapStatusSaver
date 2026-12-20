package com.vinithreddybanda.whatsapstatus

import android.content.Context
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure as AndroidPathMeasure
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.delay
import ui.feice.mochi.effect.content.mochiBlur
import ui.feice.mochi.effect.content.mochiBlurAlpha
import ui.feice.mochi.utils.rememberMochiHaptics

private class InkWord(
    val strokes: List<Path>,
    val box: Rect,
    val lift: Boolean,
    val fillPath: Path? = null,
) {
    val lengths: FloatArray = strokes.map { path ->
        PathMeasure().apply { setPath(path, false) }.length
    }.toFloatArray()

    val durations: FloatArray = FloatArray(strokes.size) { index ->
        if (lift) 90f + lengths[index] * 1.35f else 120f + lengths[index] * 1.55f
    }

    val gap: Float = if (lift) 40f else 0f

    val starts: FloatArray = FloatArray(strokes.size).also { result ->
        var elapsed = 0f
        for (index in strokes.indices) {
            result[index] = elapsed
            elapsed += durations[index] + gap
        }
    }

    val end: Float = starts.last() + durations.last()
    val easing: Easing = if (lift) StrokeEasing else LetterEasing

    fun written(index: Int, clock: Float): Float {
        val progress = ((clock - starts[index]) / durations[index]).coerceIn(0f, 1f)
        return lengths[index] * easing.transform(progress)
    }
}

private val StrokeEasing = CubicBezierEasing(0.3f, 0.15f, 0.35f, 1f)
private val LetterEasing = CubicBezierEasing(0.32f, 0.12f, 0.5f, 0.9f)
private const val InkWidth = 7f
private const val TeluguGreeting = "నమస్కారం"

private fun helloWord(): InkWord = InkWord(
    strokes = listOf(
        PathParser().parsePathString("M14,104 C34,92 56,62 58,38 C60,18 50,12 44,16 C36,22 34,60 33,104 C38,84 48,72 58,72 C68,72 70,82 70,92 C70,100 72,104 80,103").toPath(),
        PathParser().parsePathString("M80,103 C92,101 106,92 108,82 C110,72 100,68 94,72 C86,78 86,98 100,103 C112,107 124,98 132,86").toPath(),
        PathParser().parsePathString("M132,86 C142,70 152,48 152,32 C152,18 144,14 140,18 C134,26 132,64 134,90 C135,100 140,104 148,102").toPath(),
        PathParser().parsePathString("M148,102 C160,98 170,72 174,50 C177,32 172,16 166,18 C160,22 158,62 160,88 C161,100 168,104 176,100").toPath(),
        PathParser().parsePathString("M176,100 C184,96 186,84 196,76 C206,70 218,74 218,88 C218,100 206,106 198,102 C190,98 190,82 202,76 C212,72 222,76 232,70").toPath(),
    ),
    box = Rect(6f, 6f, 240f, 112f),
    lift = false,
)

private fun teluguWord(context: Context): InkWord {
    val typeface = ResourcesCompat.getFont(context, R.font.ntr_regular)
        ?: error("Bundled NTR Telugu font is missing; system font fallback is disabled.")

    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = 112f
        textScaleX = 1f
        textAlign = AndroidPaint.Align.LEFT
        isFakeBoldText = true
        style = AndroidPaint.Style.FILL
    }

    val outline = AndroidPath()
    paint.getTextPath(
        TeluguGreeting,
        0,
        TeluguGreeting.length,
        0f,
        112f,
        outline,
    )

    val bounds = RectF()
    outline.computeBounds(bounds, true)
    check(bounds.width() > 0f && bounds.height() > 0f) {
        "NTR font did not produce a drawable Telugu greeting."
    }

    val strokes = mutableListOf<Path>()
    val contourMeasure = AndroidPathMeasure(outline, false)
    do {
        val length = contourMeasure.length
        if (length > 0.5f) {
            val contour = AndroidPath()
            contourMeasure.getSegment(0f, length, contour, true)
            strokes += contour.asComposePath()
        }
    } while (contourMeasure.nextContour())

    check(strokes.isNotEmpty()) {
        "Unable to create Telugu drawing paths from the bundled NTR font."
    }

    return InkWord(
        strokes = strokes,
        box = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom),
        lift = true,
        fillPath = outline.asComposePath(),
    )
}

private fun strokeBounce(time: Float, amount: Float): Float =
    if (time < 0f) 0f else amount * exp(-time / 150f) * sin(time / 46f)

private fun wordBounce(time: Float): Float =
    if (time < 0f) 0f else 0.045f * exp(-time / 210f) * sin(time / 62f)

@Composable
internal fun HandwrittenGreeting(
    color: Color,
    modifier: Modifier = Modifier,
    startDelay: Long = 0L,
) {
    val context = LocalContext.current
    val words = remember(context) {
        listOf(helloWord(), teluguWord(context))
    }
    val haptics = rememberMochiHaptics()
    var index by remember { mutableIntStateOf(0) }
    val clock = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(words) {
        delay(650L + startDelay)
        while (true) {
            for (wordIndex in words.indices) {
                val word = words[wordIndex]
                index = wordIndex
                fade.snapTo(1f)
                clock.snapTo(0f)

                for (strokeIndex in word.strokes.indices) {
                    val end = word.starts[strokeIndex] + word.durations[strokeIndex]
                    clock.animateTo(
                        end,
                        tween(word.durations[strokeIndex].toInt(), easing = LinearEasing),
                    )

                    if (word.lift || strokeIndex == word.strokes.lastIndex) {
                        haptics.tick()
                    }

                    if (word.lift && strokeIndex < word.strokes.lastIndex) {
                        clock.animateTo(
                            end + word.gap,
                            tween(word.gap.toInt(), easing = LinearEasing),
                        )
                    }
                }

                clock.animateTo(
                    word.end + 1500f,
                    tween(1500, easing = LinearEasing),
                )
                fade.animateTo(
                    0f,
                    tween(460, easing = FastOutSlowInEasing),
                )
                delay(180L)
            }
        }
    }

    val word = words[index]
    val measure = remember { PathMeasure() }
    val segment = remember { Path() }

    Canvas(
        modifier
            .graphicsLayer {
                mochiBlurAlpha(
                    fade.value,
                    10.dp * (1f - fade.value),
                    continuous = true,
                )
                val bounce = 1f + wordBounce(clock.value - word.end)
                scaleX = bounce
                scaleY = bounce
            }
            .mochiBlur(continuous = true) {
                10.dp * (1f - fade.value)
            },
    ) {
        val currentTime = clock.value
        val fitScale = minOf(size.width / word.box.width, size.height / word.box.height)
        val offsetX = (size.width - word.box.width * fitScale) / 2f - word.box.left * fitScale
        val offsetY = (size.height - word.box.height * fitScale) / 2f - word.box.top * fitScale

        translate(offsetX, offsetY) {
            withTransform({ scale(fitScale, fitScale, Offset.Zero) }) {
                for (strokeIndex in word.strokes.indices) {
                    val length = word.written(strokeIndex, currentTime)
                    if (length <= 0f) break

                    measure.setPath(word.strokes[strokeIndex], false)
                    segment.reset()
                    measure.getSegment(0f, length, segment, true)

                    val doneAt = word.starts[strokeIndex] + word.durations[strokeIndex]
                    val width = InkWidth * (
                        1f + strokeBounce(
                            currentTime - doneAt,
                            if (word.lift) 0.1f else 0.3f,
                        )
                    )

                    drawPath(
                        segment,
                        color,
                        style = Stroke(
                            width = width,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                if (word.fillPath != null && currentTime >= word.end) {
                    drawPath(word.fillPath, color)
                }
            }
        }
    }
}
