// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package com.vinithreddybanda.whatsapstatus

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.effect.content.mochiBlurReveal
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.emphasized
import ui.feice.mochi.navigation.MochiTitleBarDefaults
import ui.feice.mochi.utils.rememberMochiHaptics

private const val WelcomeLeadMillis = 700L
private const val StaggerMillis = 1300

@Composable
internal fun OnboardingScreen() {
    val entrance = remember { Animatable(0f) }
    val haptics = rememberMochiHaptics()

    LaunchedEffect(Unit) {
        delay(WelcomeLeadMillis)
        entrance.animateTo(1f, tween(StaggerMillis, easing = LinearEasing))
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MochiDefaults.groupedBackground())
            .systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(MochiTitleBarDefaults.Height))
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            CenteredWelcomePage {
                GlassDownloadMark(
                    Modifier.size(168.dp),
                    startDelay = WelcomeLeadMillis,
                )
                Spacer(Modifier.height(20.dp))
                HandwrittenGreeting(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp),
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

        MochiButton(
            onClick = { haptics.tick() },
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

/** Mochi v0.6.6 CenteredPage geometry and overscroll behavior. */
@Composable
private fun CenteredWelcomePage(content: @Composable ColumnScope.() -> Unit) {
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

@Composable
private fun GlassDownloadMark(
    modifier: Modifier = Modifier,
    startDelay: Long = 0L,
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
    val iconColor = MochiTheme.colorScheme.primary
    Box(
        modifier
            .graphicsLayer {
                val a = appear.value
                val scale = 0.7f + 0.3f * a
                scaleX = scale
                scaleY = scale
                alpha = (a * 2.2f).coerceIn(0f, 1f)
            }
            .downloadGlassInk(
                glass = { glass.value },
                glint = { size -> -10f * (size.width + size.height) },
                blur = { (1f - appear.value).coerceIn(0f, 1f) * blurPx },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                touched = true
                glassy = !glassy
                haptics.tick()
                scope.launch {
                    poke.animateTo(1f, spring(dampingRatio = 1f, stiffness = 1600f))
                    poke.animateTo(0f, spring(dampingRatio = 0.32f, stiffness = 420f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = poke.value
            val cx = size.width / 2f
            val cy = size.height / 2f
            val unit = size.minDimension / 168f
            val stroke = 7.5f * unit
            // Trace starts at the tray's bottom-left and finishes at the arrowhead's right endpoint.
            val iconPath = Path().apply {
                moveTo(cx - 31f * unit, cy + 51f * unit)
                lineTo(cx + 31f * unit, cy + 51f * unit)
                quadraticTo(cx + 39f * unit, cy + 51f * unit, cx + 39f * unit, cy + 43f * unit)
                lineTo(cx + 39f * unit, cy + 30f * unit)
                moveTo(cx - 39f * unit, cy + 30f * unit)
                lineTo(cx - 39f * unit, cy + 43f * unit)
                quadraticTo(cx - 39f * unit, cy + 51f * unit, cx - 31f * unit, cy + 51f * unit)
                moveTo(cx, cy + 22f * unit)
                lineTo(cx, cy - 35f * unit)
                moveTo(cx - 21f * unit, cy + 2f * unit)
                lineTo(cx, cy + 23f * unit)
                lineTo(cx + 21f * unit, cy + 2f * unit)
            }
            translate(left = 0f, top = -p * 1.5f * unit) {
                drawPath(
                    path = iconPath,
                    color = iconColor,
                    style = Stroke(
                        width = stroke * (1f + p * 0.08f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HandwrittenGreeting(modifier: Modifier = Modifier) {
    var showTelugu by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            showTelugu = false
            delay(4300)
            showTelugu = true
            delay(3600)
        }
    }

    if (!showTelugu) {
        HandwrittenHello(
            color = MochiTheme.colorScheme.primary,
            modifier = modifier,
            startDelay = 0L,
        )
    } else {
        val progress = remember { Animatable(0f) }
        LaunchedEffect(showTelugu) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1850, easing = LinearEasing))
        }
        Text(
            text = "నమస్కారం",
            fontFamily = FontFamily(Font(R.font.ntr_regular)),
            fontSize = 54.sp,
            lineHeight = 72.sp,
            color = MochiTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = modifier.drawWithContent {
                clipRect(right = size.width * progress.value) {
                    this@drawWithContent.drawContent()
                }
            },
        )
    }
}

private fun rise(progress: Float, index: Int): Float {
    val value = ((progress * StaggerMillis - index * 70f) / 480f).coerceIn(0f, 1f)
    return 1f - (1f - value) * (1f - value) * (1f - value)
}

private const val DownloadGlassShader = """
uniform shader content;
uniform float uGlass;
uniform float uGlint;
uniform float uR;
uniform float uSpec;
float A(float2 p) { return content.eval(p).a; }
half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a < 0.003) return half4(0.0);
    float r = uR;
    float r2 = uR * 2.2;
    float2 g = float2(A(p + float2(r, 0.0)) - A(p - float2(r, 0.0)), A(p + float2(0.0, r)) - A(p - float2(0.0, r)));
    g += 0.6 * float2(A(p + float2(r2, 0.0)) - A(p - float2(r2, 0.0)), A(p + float2(0.0, r2)) - A(p - float2(0.0, r2)));
    float3 n = normalize(float3(-g * 1.4, 1.0));
    float3 L = normalize(float3(-0.45, -0.75, 0.55));
    float3 H = normalize(L + float3(0.0, 0.0, 1.0));
    float diff = clamp(dot(n, L), 0.0, 1.0);
    float spec = pow(clamp(dot(n, H), 0.0, 1.0), 48.0) * uSpec;
    float fres = pow(1.0 - n.z, 1.6);
    float caus = pow(clamp(dot(n, normalize(float3(0.45, 0.75, 0.55))), 0.0, 1.0), 5.0);
    float3 base = float3(c.rgb) / max(float(c.a), 0.001);
    float d = (p.x + p.y * 0.55) - uGlint;
    float bw = uR * 6.0;
    float band = exp(-d * d / (2.0 * bw * bw));
    float3 body = mix(base, float3(1.0), 0.3 + 0.45 * fres) * (0.82 + 0.3 * diff) + base * caus * 0.55;
    float ga = 0.2 + 0.6 * fres + caus * 0.3 + band * 0.45 + spec * 0.8;
    float3 gcol = body + float3(band * 0.8 + spec * 1.1);
    ga = clamp(ga, 0.0, 1.0) * float(c.a);
    float3 glass = clamp(gcol, 0.0, 1.0) * ga;
    float gloss = (spec * 0.5 + band * 0.3) * float(c.a);
    float3 solid = clamp(float3(c.rgb) + float3(gloss), 0.0, float(c.a));
    float3 rgb = mix(solid, glass, uGlass);
    float a = mix(float(c.a), ga, uGlass);
    return half4(half3(rgb), half(a));
}
"""

@Composable
private fun Modifier.downloadGlassInk(
    glass: () -> Float,
    glint: (androidx.compose.ui.geometry.Size) -> Float,
    blur: () -> Float,
): Modifier {
    if (Build.VERSION.SDK_INT < 33) return this
    val shader = remember { RuntimeShader(DownloadGlassShader) }
    return graphicsLayer {
        shader.setFloatUniform("uGlass", glass().coerceIn(0f, 1f))
        shader.setFloatUniform("uGlint", glint(size))
        shader.setFloatUniform("uR", 3.5.dp.toPx().coerceAtLeast(0.5f))
        shader.setFloatUniform("uSpec", 1f)
        val effect = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content")
        val blurRadius = blur().coerceAtLeast(0f)
        renderEffect = if (blurRadius > 0.5f) {
            android.graphics.RenderEffect.createBlurEffect(
                blurRadius,
                blurRadius,
                effect,
                android.graphics.Shader.TileMode.DECAL,
            ).asComposeRenderEffect()
        } else {
            effect.asComposeRenderEffect()
        }
    }
}
