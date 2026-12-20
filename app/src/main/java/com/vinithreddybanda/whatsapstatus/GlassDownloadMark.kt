package com.vinithreddybanda.whatsapstatus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.utils.rememberMochiHaptics

@Composable
internal fun GlassDownloadMark(
    modifier: Modifier = Modifier,
    startDelay: Long = 0L,
    color: Color,
) {
    val haptics = rememberMochiHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val appear = remember { Animatable(0f) }
    val glass = remember { Animatable(1f) }
    val poke = remember { Animatable(0f) }
    var glassy by rememberSaveable { mutableStateOf(true) }
    var touched by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(220L + startDelay)
        launch {
            appear.animateTo(
                1f,
                spring(dampingRatio = 0.55f, stiffness = 170f),
            )
        }
        delay(2700L)
        if (!touched) glassy = false
    }

    LaunchedEffect(glassy) {
        glass.animateTo(
            if (glassy) 1f else 0f,
            tween(
                if (glassy) 700 else 1000,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    val blurPx = with(density) { 14.dp.toPx() }

    Canvas(
        modifier
            .graphicsLayer {
                val progress = appear.value
                val scale = 0.7f + 0.3f * progress
                scaleX = scale
                scaleY = scale
                alpha = (progress * 2.2f).coerceIn(0f, 1f)
            }
            .glassInk(
                glass = { glass.value },
                glint = { size -> -10f * (size.width + size.height) },
                bevel = 3.5.dp,
                blur = { (1f - appear.value).coerceIn(0f, 1f) * blurPx },
            )
            .clipToBounds()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                touched = true
                glassy = !glassy
                haptics.tick()
                scope.launch {
                    poke.animateTo(
                        1f,
                        spring(dampingRatio = 1f, stiffness = 1600f),
                    )
                    poke.animateTo(
                        0f,
                        spring(dampingRatio = 0.32f, stiffness = 420f),
                    )
                }
            },
    ) {
        val unit = size.minDimension / 100f
        val p = poke.value
        translate(
            (size.width - 100f * unit) / 2f,
            (size.height - 100f * unit) / 2f,
        ) {
            scale(unit, unit, Offset.Zero) {
                val stroke = Stroke(
                    width = 5.2f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )

                val shaft = Path().apply {
                    moveTo(50f, 18f)
                    lineTo(50f, 61f + p * 2f)
                }
                drawPath(shaft, color, style = stroke)

                val arrow = Path().apply {
                    moveTo(31f, 44f)
                    lineTo(50f, 64f + p * 2f)
                    lineTo(69f, 44f)
                }
                drawPath(arrow, color, style = stroke)

                val tray = Path().apply {
                    moveTo(22f, 65f)
                    lineTo(22f, 76f)
                    quadraticTo(22f, 82f, 28f, 82f)
                    lineTo(72f, 82f)
                    quadraticTo(78f, 82f, 78f, 76f)
                    lineTo(78f, 65f)
                }
                drawPath(tray, color, style = stroke)
            }
        }
    }
}
