// Copyright 2026, vinithreddybanda
// SPDX-License-Identifier: Apache-2.0
//
// Telugu is rendered with the bundled NTR font and a progressive reveal.
// English delegates to Mochi v0.6.6's original HandwrittenHello animation.

package com.vinithreddybanda.whatsapstatus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.Text
import ui.feice.mochi.demo.onboarding.HandwrittenHello
import ui.feice.mochi.theme.MochiTheme

@Composable
internal fun HandwrittenGreeting(
    color: Color,
    modifier: Modifier = Modifier,
    startDelay: Long = 0L,
) {
    val ntr = remember { FontFamily(Font(R.font.ntr_regular, FontWeight.Normal)) }
    val reveal = remember { Animatable(0f) }
    var showEnglish by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(650L + startDelay)
        while (true) {
            delay(3400L)
            showEnglish = false
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(1450, easing = LinearOutSlowInEasing))
            delay(1450L)
            reveal.animateTo(0f, tween(320))
            showEnglish = true
        }
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        if (showEnglish) {
            HandwrittenHello(color = color, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "నమస్కారం",
                    color = color,
                    style = MochiTheme.textStyles.displaySmall.copy(
                        fontFamily = ntr,
                        fontWeight = FontWeight.Normal,
                        fontSize = 42.sp,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            clipRect(right = size.width * reveal.value) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
            }
        }
    }
}
