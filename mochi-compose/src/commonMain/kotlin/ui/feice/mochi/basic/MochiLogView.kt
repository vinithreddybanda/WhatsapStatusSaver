// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import kotlinx.collections.immutable.ImmutableList
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.effect.overscroll.mochiContainedScroll
import ui.feice.mochi.effect.overscroll.rememberMochiOverscrollEffect
import ui.feice.mochi.effect.scroll.mochiScrollIndicator
import ui.feice.mochi.theme.MochiTheme

/**
 * 只读日志。按需排版 [lines]，长行自动换行，每条记录可单独选取文字。日志的保留数量由调用方控制。
 * 默认保留 [state] 的阅读位置。启用 [followTail] 后，记录数或末条内容变化时滚到末尾。
 */
@Composable
public fun MochiLogView(
    lines: ImmutableList<String>,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    followTail: Boolean = false,
    textStyle: TextStyle = MochiLogViewDefaults.textStyle(),
    colors: MochiLogViewColors = MochiLogViewDefaults.colors(),
    shape: Shape = MochiTheme.shapes.large,
    contentPadding: PaddingValues = MochiLogViewDefaults.ContentPadding,
) {
    val overscroll = rememberMochiOverscrollEffect()
    if (followTail && lines.isNotEmpty()) {
        LaunchedEffect(state, lines.size, lines.last()) {
            state.scrollToItem(lines.lastIndex)
            // 末条记录换行后可能比视口还高，定位到记录开头仍会漏掉末尾。
            val layout = state.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull() ?: return@LaunchedEffect
            val overflow = last.offset + last.size + layout.afterContentPadding - layout.viewportEndOffset
            if (overflow > 0) state.scrollBy(overflow.toFloat())
        }
    }
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = MochiLogViewDefaults.MaxHeight)
            .clip(shape)
            .background(colors.container)
            .mochiScrollIndicator(state, overscroll = overscroll, interactive = false)
            .mochiContainedScroll(overscroll),
        state = state,
        contentPadding = contentPadding,
        overscrollEffect = overscroll,
        flingBehavior = MochiScrollDefaults.flingBehavior(),
    ) {
        items(lines.size) { index ->
            SelectionContainer {
                Text(lines[index], color = colors.content, style = textStyle)
            }
        }
    }
}
