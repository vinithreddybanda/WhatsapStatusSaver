// Copyright 2026, vinithreddybanda
// SPDX-License-Identifier: Apache-2.0
//
// Status Saver adaptation of the Mochi v0.6.6 DangoMark drawing slot.
// The host's glass shader, scale/spring entrance and press response are
// retained from the upstream Welcome page. The artwork is an app-specific
// download glyph, drawn progressively from the tray's bottom-left corner.

package ui.feice.mochi.demo.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val DownloadGlyphPaths = listOf(
    // Tray: the drawing starts at the tray's bottom-left corner.
    Path().apply {
        moveTo(22f, 74f)
        quadraticTo(22f, 82f, 30f, 82f)
        lineTo(70f, 82f)
        quadraticTo(78f, 82f, 78f, 74f)
        lineTo(78f, 65f)
    },
    // Downward arrow shaft.
    Path().apply {
        moveTo(50f, 18f)
        lineTo(50f, 60f)
    },
    // Arrow head.
    Path().apply {
        moveTo(34f, 44f)
        lineTo(50f, 60f)
        lineTo(66f, 44f)
    },
)

@Composable
internal fun DownloadMark(
    modifier: Modifier = Modifier,
    color: Color,
    poke: () -> Float = { 0f },
    startDelay: Long = 0L,
) {
    val progress = remember { Animatable(0f) }
    val measure = remember { PathMeasure() }
    val segment = remember { Path() }
    val lengths = remember {
        DownloadGlyphPaths.map { path ->
            PathMeasure().apply { setPath(path, false) }.length
        }
    }
    val totalLength = remember(lengths) { lengths.sum() }

    LaunchedEffect(Unit) {
        delay(220L + startDelay)
        progress.animateTo(
            1f,
            tween(1050, easing = LinearEasing),
        )
    }

    Canvas(modifier) {
        val unit = size.minDimension / 100f
        val drawn = totalLength * progress.value
        val squeeze = 1f - 0.10f * poke().coerceIn(0f, 1f)
        val stretch = 1f + 0.06f * poke().coerceIn(0f, 1f)

        translate(
            left = (size.width - 100f * unit) / 2f,
            top = (size.height - 100f * unit) / 2f,
        ) {
            scale(stretch, squeeze, pivot = Offset(50f * unit, 50f * unit)) {
                var remaining = drawn
                for (index in DownloadGlyphPaths.indices) {
                    val path = DownloadGlyphPaths[index]
                    val pathLength = lengths[index]
                    if (remaining <= 0f) break

                    measure.setPath(path, false)
                    segment.reset()
                    measure.getSegment(0f, remaining.coerceAtMost(pathLength), segment, true)
                    drawPath(
                        segment,
                        color,
                        style = Stroke(
                            width = 5.2f * unit,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    remaining -= pathLength
                }
            }
        }
    }
}
