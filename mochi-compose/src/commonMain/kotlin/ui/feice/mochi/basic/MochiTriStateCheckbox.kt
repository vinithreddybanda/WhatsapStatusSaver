// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.MochiSpringState
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.basic.parts.controlAlpha
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.shape.LocalMochiPreviewOnly
import ui.feice.mochi.shape.MochiCapsule
import ui.feice.mochi.shape.mochiFocusRing
import ui.feice.mochi.theme.MochiTheme

/**
 * 三态勾选圈。未选显示空心圈，部分选中显示横线，全选显示对勾。
 * 调用方根据 [state] 决定 [onClick] 是选中全部还是清空选择。
 * 放在 `MochiListRow` 行尾且整行可操作时，给行传 `onClick`、`toggleableState` 与 `role = Role.Checkbox`，此处传 `onClick = null`。
 */
@Composable
public fun MochiTriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MochiCheckboxColors = MochiCheckboxDefaults.colors(),
) {
    val motion = rememberTriStateCheckMotion(state)
    val target = MochiTriStateCheckboxDefaults.TouchSize
    val previewOnly = LocalMochiPreviewOnly.current
    val input = if (onClick == null) {
        Modifier
    } else {
        val area = Modifier.sizeIn(minWidth = target, minHeight = target)
        if (enabled && !previewOnly) {
            area
                .mochiFocusRing(MochiCapsule, inset = 4.dp)
                .triStateToggleable(
                    state = state,
                    interactionSource = null,
                    indication = mochiPressIndication(MochiTheme.shapes.full),
                    role = Role.Checkbox,
                    onClick = onClick,
                )
        } else {
            area.semantics {
                role = Role.Checkbox
                toggleableState = state
                disabled()
            }
        }
    }
    Box(modifier.then(input), contentAlignment = Alignment.Center) {
        MochiCheckCircle(
            progress = { motion.fill.value },
            colors = colors,
            modifier = Modifier.alpha(controlAlpha(enabled)),
            dash = { motion.dash.value },
        )
    }
}

internal class TriStateCheckMotion(initial: ToggleableState) {
    val fill = MochiSpringState(if (initial == ToggleableState.Off) 0f else 1f)
    val dash = MochiSpringState(if (initial == ToggleableState.Indeterminate) 1f else 0f)
}

/** 对勾与横线共用一条折线。全选与部分选中互换时，底色和半径保持不变。 */
@Composable
internal fun rememberTriStateCheckMotion(state: ToggleableState): TriStateCheckMotion {
    val motion = remember { TriStateCheckMotion(state) }
    val reduce = mochiReduceMotion()
    val fill = if (state == ToggleableState.Off) 0f else 1f
    LaunchedEffect(state, reduce) {
        val dash = when (state) {
            ToggleableState.On -> 0f
            ToggleableState.Indeterminate -> 1f
            ToggleableState.Off -> motion.dash.targetValue
        }
        // 收回时保留原来的笔形目标。完全消失后才可以直接准备下一次要画的笔形。
        if (reduce || (motion.fill.value == 0f && motion.fill.velocity == 0f)) {
            motion.dash.snapTo(dash)
        } else if (motion.dash.value != dash || motion.dash.velocity != 0f) {
            launch { motion.dash.animateTo(dash, MochiMotionTokens.Settle) }
        }
        if (reduce) {
            motion.fill.snapTo(fill)
        } else if (motion.fill.value != fill || motion.fill.velocity != 0f) {
            motion.fill.animateTo(fill, MochiMotionTokens.Settle)
        }
    }
    return motion
}
