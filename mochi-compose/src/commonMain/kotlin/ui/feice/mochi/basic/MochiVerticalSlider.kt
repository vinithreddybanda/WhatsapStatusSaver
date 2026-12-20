// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ui.feice.mochi.utils.MochiHapticProfile

/** 纵向滑块的默认尺寸。 */
public object MochiVerticalSliderDefaults {
    /** 纵向滑块的默认轨道总高度。 */
    public val Height: Dp = 180.dp

    /** 纵向滑块的默认触控宽度。 */
    public val Width: Dp = 44.dp
}

/**
 * 上推增大、下拉减小。用 [Modifier.height] 设定轨道长度。
 * 与 [MochiSlider] 共用相对拖动、吸附、触感和无障碍调节。
 */
@Composable
public fun MochiVerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    origin: Float? = null,
    detents: List<Float> = emptyList(),
    onValueChangeFinished: (() -> Unit)? = null,
    colors: MochiSliderColors = MochiSliderDefaults.colors(),
    gel: Float = 0.6f,
    hapticProfile: MochiHapticProfile = MochiHapticProfile.IosLike,
) {
    // 旋转整套局部坐标，拖动方向判断、点击范围和拇指用同一条轴。竖向的大小方向与文字方向无关。
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, LocalMochiHostControls provides null) {
        MochiSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .width(MochiVerticalSliderDefaults.Width)
                .height(MochiVerticalSliderDefaults.Height)
                .layout { measurable, constraints ->
                    val child = measurable.measure(Constraints.fixed(constraints.maxHeight, constraints.maxWidth))
                    layout(child.height, child.width) {
                        child.placeWithLayer(0, child.width) {
                            transformOrigin = TransformOrigin(0f, 0f)
                            rotationZ = -90f
                        }
                    }
                },
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            origin = origin,
            detents = detents,
            onValueChangeFinished = onValueChangeFinished,
            colors = colors,
            gel = gel,
            hapticProfile = hapticProfile,
        )
    }
}
