package com.vinithreddybanda.whatsapstatus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.effect.content.mochiBlur
import ui.feice.mochi.effect.content.mochiBlurAlpha
import ui.feice.mochi.effect.content.mochiBlurReveal
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.rememberMochiHaptics

@Composable
internal fun OnboardingScreen() {
    val open = remember { Animatable(0f) }
    val entrance = remember { Animatable(0f) }
    val buttonScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberMochiHaptics()

    LaunchedEffect(Unit) {
        open.animateTo(
            1f,
            spring(dampingRatio = 0.68f, stiffness = 230f),
        )
    }

    LaunchedEffect(Unit) {
        delay(700L)
        entrance.animateTo(
            1f,
            tween(1300, easing = LinearEasing),
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val progress = open.value
                val scale = 0.92f + 0.08f * progress
                scaleX = scale
                scaleY = scale
                mochiBlurAlpha(
                    progress.coerceIn(0f, 1f),
                    24.dp * (1f - progress),
                    continuous = true,
                )
                val moving = progress < 0.999f
                clip = moving
                if (moving) {
                    shape = MochiRoundedRectangle(
                        ((1f - progress).coerceIn(0f, 1f) * 44f).dp,
                    )
                }
            }
            .mochiBlur(continuous = true) {
                24.dp * (1f - open.value)
            }
            .background(MochiDefaults.groupedBackground()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    GlassDownloadMark(
                        modifier = Modifier.size(168.dp),
                        startDelay = 700L,
                        color = MochiTheme.colorScheme.primary,
                    )

                    Spacer(Modifier.height(20.dp))

                    HandwrittenGreeting(
                        color = MochiTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        startDelay = 700L,
                    )

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Welcome to Status Saver",
                        style = LocalTextStyle.current.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            textAlign = TextAlign.Center,
                        ),
                        modifier = Modifier.mochiBlurReveal(
                            { rise(entrance.value, 2) },
                            blur = 10.dp,
                            rise = 22.dp,
                        ),
                    )
                }
            }

            MochiButton(
                onClick = {
                    haptics.tick()
                    scope.launch {
                        buttonScale.animateTo(
                            0.97f,
                            spring(dampingRatio = 1f, stiffness = 1600f),
                        )
                        buttonScale.animateTo(
                            1f,
                            spring(dampingRatio = 0.32f, stiffness = 420f),
                        )
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        scaleX = buttonScale.value
                        scaleY = buttonScale.value
                    }
                    .mochiBlurReveal(
                        { rise(entrance.value, 3) },
                        blur = 10.dp,
                        rise = 22.dp,
                    ),
                minHeight = 54.dp,
            ) {
                Text(
                    text = "Start",
                    style = LocalTextStyle.current.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    ),
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun rise(progress: Float, index: Int): Float {
    val value = ((progress * 1300f - index * 70f) / 480f).coerceIn(0f, 1f)
    return 1f - (1f - value) * (1f - value) * (1f - value)
}
