package com.vinithreddybanda.whatsapstatus

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import ui.feice.mochi.theme.MochiGraphics

private interface InkShader {
    fun setFloatUniform(name: String, vararg values: Float)
    fun effect(blur: Float = 0f): RenderEffect
}

@Composable
internal fun Modifier.glassInk(
    glass: () -> Float,
    glint: (androidx.compose.ui.geometry.Size) -> Float,
    bevel: Dp,
    specular: Float = 1f,
    blur: () -> Float = { 0f },
): Modifier {
    val shader = remember { createInkShader(GLASS_AGSL) }

    return graphicsLayer {
        val blurRadius = blur()
        renderEffect = if (shader != null && MochiGraphics.shaders) {
            val radius = if (MochiGraphics.blur) {
                blurRadius * MochiGraphics.blurScale
            } else {
                0f
            }
            shader.setFloatUniform("uGlass", glass().coerceIn(0f, 1f))
            shader.setFloatUniform("uGlint", glint(size))
            shader.setFloatUniform("uR", bevel.toPx().coerceAtLeast(0.5f))
            shader.setFloatUniform("uSpec", specular)
            shader.effect(radius)
        } else {
            inkBlur(blurRadius)
        }
    }
}

private fun inkBlur(radius: Float): RenderEffect? {
    val scaled = radius * MochiGraphics.blurScale
    return if (scaled > 0.5f && MochiGraphics.blur) {
        BlurEffect(scaled, scaled, TileMode.Decal)
    } else {
        null
    }
}

private fun createInkShader(source: String): InkShader? {
    if (Build.VERSION.SDK_INT < 33) return null
    return runCatching { AndroidInkShader(RuntimeShader(source)) }.getOrNull()
}

@RequiresApi(33)
private class AndroidInkShader(
    private val shader: RuntimeShader,
) : InkShader {
    override fun setFloatUniform(name: String, vararg values: Float) {
        shader.setFloatUniform(name, values)
    }

    override fun effect(blur: Float): RenderEffect {
        val effect = AndroidRenderEffect
            .createRuntimeShaderEffect(shader, "content")
            .asComposeRenderEffect()

        if (blur <= 0.5f) return effect

        val filter = AndroidRenderEffect.createBlurEffect(
            blur,
            blur,
            Shader.TileMode.DECAL,
        )
        return AndroidRenderEffect
            .createChainEffect(filter, AndroidRenderEffect.createRuntimeShaderEffect(shader, "content"))
            .asComposeRenderEffect()
    }
}

private const val GLASS_AGSL = """
uniform shader content;
uniform float uGlass;
uniform float uGlint;
uniform float uR;
uniform float uSpec;

float A(float2 p) { return content.eval(p).a; }

half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a < 0.003) { return half4(0.0); }
    float r = uR;
    float r2 = uR * 2.2;
    float2 g = float2(
        A(p + float2(r, 0.0)) - A(p - float2(r, 0.0)),
        A(p + float2(0.0, r)) - A(p - float2(0.0, r))
    );
    g += 0.6 * float2(
        A(p + float2(r2, 0.0)) - A(p - float2(r2, 0.0)),
        A(p + float2(0.0, r2)) - A(p - float2(0.0, r2))
    );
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

    float3 body = mix(base, float3(1.0), 0.3 + 0.45 * fres)
        * (0.82 + 0.3 * diff) + base * caus * 0.55;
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
