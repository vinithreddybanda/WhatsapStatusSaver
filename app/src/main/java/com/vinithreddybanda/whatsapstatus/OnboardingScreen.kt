package com.vinithreddybanda.whatsapstatus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.effect.content.mochiBlurReveal
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.navigation.MochiButtonDefaults
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.emphasized
import ui.feice.mochi.utils.rememberMochiHaptics

private const val WelcomeLeadMillis = 700L
private const val StaggerMillis = 1300f

@Composable
internal fun OnboardingScreen() {
    val entrance = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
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
        // Same title-bar slot and dimensions as Mochi's onboarding shell.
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
            CenteredWelcomePage {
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

                Text(
                    text = "Welcome to Status Saver",
                    style = MochiTheme.textStyles.titleLarge.emphasized(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.mochiBlurReveal(
                        { rise(entrance.value, 2) },
                        blur = 10.dp,
                        rise = 22.dp,
                    ),
                )
            }
        }

        // Mochi reserves this page-control row on the welcome page, but hides its indicator.
        Box(Modifier.align(Alignment.CenterHorizontally)) {
            Spacer(Modifier.size(width = 24.dp, height = 8.dp))
        }

        Spacer(Modifier.height(12.dp))

        MochiButton(
            onClick = {
                scope.launch { haptics.tick() }
            },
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

/** Direct copy of Mochi's centered, constraint-aware welcome-page geometry. */
@Composable
private fun CenteredWelcomePage(content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(
                    scroll,
                    flingBehavior = MochiScrollDefaults.flingBehavior(),
                )
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

private fun rise(progress: Float, index: Int): Float {
    val value = ((progress * StaggerMillis - index * 70f) / 480f).coerceIn(0f, 1f)
    return 1f - (1f - value) * (1f - value) * (1f - value)
}
