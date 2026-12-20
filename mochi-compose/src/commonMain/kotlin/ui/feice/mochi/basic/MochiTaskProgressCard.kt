// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ui.feice.mochi.effect.content.MochiBlurCrossfade
import ui.feice.mochi.effect.content.MochiCounterText
import ui.feice.mochi.effect.content.MochiMarqueeText
import ui.feice.mochi.theme.MochiTheme

/**
 * 单个传输、导出或同步任务。应用负责执行任务并更新 [progress]、[status] 和 [rate]。
 * [title] 过长时滚动一次。[progress] 为 null 表示总量未知，已知时取 0 到 1。
 * [rate] 由调用方提供带单位的文字。[action] 放置取消或重试等操作，按钮自行控制可用状态。
 */
@Composable
public fun MochiTaskProgressCard(
    title: String,
    progress: Float?,
    modifier: Modifier = Modifier,
    status: String? = null,
    rate: String? = null,
    colors: MochiTaskProgressCardColors = MochiTaskProgressCardDefaults.colors(),
    action: @Composable () -> Unit = {},
) {
    val gap = MochiTaskProgressCardDefaults.Spacing
    val styles = MochiTheme.textStyles
    MochiSurface(
        modifier = modifier.fillMaxWidth(),
        shape = MochiTheme.shapes.extraLarge,
        color = colors.container,
        contentColor = colors.title,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(MochiTaskProgressCardDefaults.Padding),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    MochiMarqueeText(title, style = styles.body, color = colors.title)
                    TaskDetail(status, colors)
                    TaskDetail(rate, colors)
                }
                action()
            }
            TaskProgress(progress, colors)
        }
    }
}

@Composable
private fun TaskDetail(text: String?, colors: MochiTaskProgressCardColors) {
    MochiBlurCrossfade(text?.takeIf { it.isNotBlank() }, contentAlignment = Alignment.CenterStart) { detail ->
        if (detail != null) {
            Text(
                detail,
                Modifier.padding(top = MochiTaskProgressCardDefaults.DetailSpacing),
                color = colors.detail,
                style = MochiTheme.textStyles.subhead,
            )
        }
    }
}

private class LastProgress(var value: Float)

@Composable
private fun TaskProgress(progress: Float?, colors: MochiTaskProgressCardColors) {
    val fraction = progress?.let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
    // 切回未知总量时，原进度条和百分比在上一个读数上退场。
    val last = remember { LastProgress(fraction ?: 0f) }
    if (fraction != null) SideEffect { last.value = fraction }
    MochiBlurCrossfade(fraction != null, Modifier.fillMaxWidth()) { known ->
        if (known) {
            val value = fraction ?: last.value
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MochiTaskProgressCardDefaults.Spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MochiProgressBar(value, Modifier.weight(1f), color = colors.progress, trackColor = colors.track)
                MochiCounterText(
                    // 完成前不显示 100%。
                    (value * 100f).toLong(),
                    color = colors.detail,
                    style = MochiTheme.textStyles.footnote,
                ) { "$it%" }
            }
        } else {
            MochiProgressBar(color = colors.progress, trackColor = colors.track)
        }
    }
}
