// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiWidthClass
import ui.feice.mochi.theme.horizontalSafeInsets

/** 列表与详情并排时的默认尺寸。 */
public object MochiListDetailDefaults {
    /** 起始侧列表宽度。 */
    public val ListWidth: Dp = 320.dp
}

/**
 * 扣除左右安全区后，容器宽度达到 [MochiDefaults.ExpandedWidth] 时同时显示 [listPane] 和 [detailPane]。
 * 窄于该值时由 [showDetail] 选择显示详情或列表。调用方保存选择并处理返回，两栏各自管理滚动。
 * [listWidth] 和 [paneSpacing] 仅在并排时生效。列表最多占去间距之外的一半宽度。
 */
@Composable
public fun MochiListDetailScaffold(
    showDetail: Boolean,
    listPane: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    listWidth: Dp = MochiListDetailDefaults.ListWidth,
    paneSpacing: Dp = MochiDefaults.SectionSpacing,
    detailPane: @Composable () -> Unit,
) {
    require(listWidth > 0.dp && paneSpacing >= 0.dp)
    val panes = rememberSaveableStateHolder()
    BoxWithConstraints(modifier.fillMaxWidth().windowInsetsPadding(horizontalSafeInsets())) {
        val split = constraints.hasBoundedWidth && MochiDefaults.widthClass(maxWidth) == MochiWidthClass.Expanded
        val gap = if (split) minOf(paneSpacing, maxWidth / 3) else 0.dp
        val list = if (split) Modifier.width(minOf(listWidth, (maxWidth - gap) / 2)) else Modifier.fillMaxWidth()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            if (split || !showDetail) {
                Box(list, propagateMinConstraints = true) {
                    panes.SaveableStateProvider("list", listPane)
                }
            }
            if (split || showDetail) {
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                    panes.SaveableStateProvider("detail", detailPane)
                }
            }
        }
    }
}
