// Copyright 2026, Mochi Compose contributors
// SPDX-License-Identifier: Apache-2.0
//
// Modified from Mochi Compose v0.6.6 example onboarding scaffold:
// - kept the original centered-page geometry, reveal timing, Mochi haptics,
//   spring motion, blur reveal and glass shader pipeline;
// - reduced the onboarding host to its Welcome page only;
// - replaced the Dango artwork with a download mark and the demo copy with
//   Status Saver branding.

package com.vinithreddybanda.whatsapstatus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.effect.content.mochiBlur
import ui.feice.mochi.effect.content.mochiBlurAlpha
import ui.feice.mochi.effect.content.mochiBlurReveal
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.emphasized
import ui.feice.mochi.utils.rememberMochiHaptics
import ui.feice.mochi.demo.onboarding.DownloadMark
import ui.feice.mochi.demo.onboarding.HandwrittenGreeting
import ui.feice.mochi.demo.onboarding.glassInk

private const val WelcomeLeadMillis = 700L
private const val StaggerMillis = 1300f

@Composable
internal fun OnboardingScreen() {
    val entrance = remember { Animatable(0f) }
    val haptics = rememberMochiHaptics()

    LaunchedEffect(Unit) {
        delay(WelcomeLeadMillis)
        entrance.animateTo(
            1f,
            tween(StaggerMillis.toInt(), easing = LinearEasing),
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .systemBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(MochiTitleBarDefaults.Height)
                .padding(horizontal = MochiButtonDefaults.BarHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f))
            Spacer(Modifier.size(40.dp))
        }

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            CenteredPage {
                GlassDownloadMark(
                    modifier = Modifier.size(168.dp),
                    startDelay = WelcomeLeadMillis,
                    color = MochiTheme.colorScheme.primary,
                )

                Spacer(Modifier.height(20.dp))

                HandwrittenGreeting(
                    color = MochiTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    startDelay = WelcomeLeadMillis,
                )

                Spacer(Modifier.height(18.dp))

                ui.feice.mochi.basic.Text(
                    text = "Welcome to Status Saver",
                    style = MochiTheme.textStyles.titleLarge.emphasized(),
                    modifier = Modifier.mochiBlurReveal(
                        { rise(entrance.value, 2) },
                        blur = 10.dp,
                        rise = 22.dp,
                    ),
                )
            }
        }

        Box(Modifier.align(Alignment.CenterHorizontally)) {
            Spacer(Modifier.size(width = 24.dp, height = 8.dp))
        }

        Spacer(Modifier.height(12.dp))

        MochiButton(
            onClick = { haptics.confirm() },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 24.dp)
                .mochiBlurReveal(
                    { rise(entrance.value, 3) },
                    blur = 10.dp,
                    rise = 22.dp,
                ),
            minHeight = 54.dp,
        ) {
            MochiBlurText(
                "Start",
                style = MochiTheme.textStyles.bodyLarge.emphasized(),
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

/** Verbatim Mochi v0.6.6 centered-page geometry, extracted from Onboarding.kt. */
@Composable
private fun CenteredPage(content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll, flingBehavior = MochiScrollDefaults.flingBehavior())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

/** Verbatim Mochi v0.6.6 glass/press entrance, adapted only to draw DownloadMark. */
@Composable
private fun GlassDownloadMark(
    modifier: Modifier = Modifier,
    startDelay: Long = 0L,
    color: androidx.compose.ui.graphics.Color,
) {
    val haptics = rememberMochiHaptics()
    val scope = rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val appear = remember { Animatable(0f) }
    val glass = remember { Animatable(1f) }
    val poke = remember { Animatable(0f) }
    var glassy by rememberSaveable { mutableStateOf(true) }
    var touched by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(220 + startDelay)
        launch { appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 170f)) }
        delay(2700)
        if (!touched) glassy = false
    }
    LaunchedEffect(glassy) {
        glass.animateTo(
            if (glassy) 1f else 0f,
            tween(if (glassy) 700 else 1000, easing = FastOutSlowInEasing),
        )
    }

    val blurPx = with(density) { 14.dp.toPx() }
    Box(
        modifier
            .graphicsLayer {
                val a = appear.value
                val s = 0.7f + 0.3f * a
                scaleX = s
                scaleY = s
                alpha = (a * 2.2f).coerceIn(0f, 1f)
            }
            .glassInk(
                glass = { glass.value },
                glint = { size -> -10f * (size.width + size.height) },
                bevel = 3.5.dp,
                blur = { (1f - appear.value).coerceIn(0f, 1f) * blurPx },
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                touched = true
                glassy = !glassy
                haptics.tick()
                scope.launch {
                    poke.animateTo(1f, spring(dampingRatio = 1f, stiffness = 1600f))
                    poke.animateTo(0f, spring(dampingRatio = 0.32f, stiffness = 420f))
                }
            },
    ) {
        DownloadMark(
            modifier = Modifier.fillMaxSize(),
            color = color,
            poke = { poke.value },
            startDelay = startDelay,
        )
    }
}

/** Verbatim Mochi v0.6.6 ink blur policy. */
internal fun inkBlur(radius: Float): BlurEffect? {
    val r = radius * MochiGraphics.blurScale
    return if (r > 0.5f && MochiGraphics.blur) BlurEffect(r, r, TileMode.Decal) else null
}

/** Verbatim Mochi v0.6.6 staggered rise curve. */
private fun Modifier.rise(t: () -> Float, index: Int): Modifier = mochiBlurReveal({
    val value = ((t() * StaggerMillis - index * 70f) / 480f).coerceIn(0f, 1f)
    1f - (1f - value) * (1f - value) * (1f - value)
}, blur = 10.dp, rise = 22.dp)
