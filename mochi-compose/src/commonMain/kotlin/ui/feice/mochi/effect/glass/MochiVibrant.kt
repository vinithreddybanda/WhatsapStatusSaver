// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.effect.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.utils.supportsBlend

/**
 * 活力取色（vibrancy）：[content] 作为遮罩，内部填充背后内容经过高斯模糊 [blur] 与 4×5 色矩阵 [matrix] 处理后的颜色。
 *
 * [matrix] 或 [backdrop] 为 `null`、或 Android 10 以下时照常绘制 [content]。
 * 模糊不可用时仅对背景套用色矩阵。
 */
@Composable
public fun MochiVibrant(
    backdrop: MochiBackdrop?,
    matrix: List<Float>?,
    modifier: Modifier = Modifier,
    blur: Dp = 0.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    if (backdrop == null || matrix == null || !supportsBlend) {
        Box(modifier, contentAlignment, content = content)
        return
    }
    require(matrix.size == 20) { "matrix 要 4×5 = 20 个数" }
    val filter = remember(matrix) {
        ColorFilter.colorMatrix(ColorMatrix(FloatArray(20) { i -> if (i % 5 == 4) matrix[i] * 255f else matrix[i] }))
    }

    Box(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }, contentAlignment) {
        content()
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { blendMode = BlendMode.SrcIn }
                .then(MatrixLayerElement(filter))
                .mochiBackdropBlur(
                    backdrop = backdrop.layer,
                    sigma = blur,
                    padEdges = blur > 0.dp,
                ),
        )
    }
}

private data class MatrixLayerElement(val filter: ColorFilter) : ModifierNodeElement<MatrixLayerNode>() {
    override fun create(): MatrixLayerNode = MatrixLayerNode(filter)

    override fun update(node: MatrixLayerNode) {
        if (node.filter != filter) {
            node.filter = filter
            node.invalidateDraw()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "matrixLayer"
    }
}

private class MatrixLayerNode(filter: ColorFilter) :
    Modifier.Node(),
    DrawModifierNode {
    private val paint = Paint().also { it.colorFilter = filter }
    var filter: ColorFilter = filter
        set(v) {
            field = v
            paint.colorFilter = v
        }

    override fun ContentDrawScope.draw() {
        drawIntoCanvas { c ->
            c.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            c.restore()
        }
    }
}
