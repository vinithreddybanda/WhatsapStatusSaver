// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ui.feice.mochi.effect.content.MochiBlurCrossfade
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.effect.overscroll.mochiContainedScroll
import ui.feice.mochi.effect.overscroll.rememberMochiOverscrollEffect
import ui.feice.mochi.effect.scroll.mochiScrollIndicator
import ui.feice.mochi.list.LocalMochiListItemSpacing
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.mochiListSection

/**
 * 聚焦时在输入框下方显示 [suggestions]。调用方负责筛选和排序，空列表不占空间。
 *
 * 点选或用方向键和回车选择时调用 [onSuggestionSelect]，默认把候选写回输入框。
 * 输入法搜索键将原文交给 [onSearch]。两种操作都会收起候选并清除焦点。
 * [maxHeight] 限制候选列表的高度，多出的行在列表内滚动。
 */
@Composable
public fun MochiSuggestionField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: ImmutableList<String>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "",
    onSuggestionSelect: (String) -> Unit = onValueChange,
    onSearch: (String) -> Unit = {},
    maxHeight: Dp = MochiSuggestionFieldDefaults.MaxHeight,
    colors: MochiTextFieldColors = MochiTextFieldDefaults.colors(),
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    require(maxHeight.value.isFinite() && maxHeight > 0.dp) { "maxHeight must be finite and positive" }
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    val options = suggestions.takeIf { enabled && focused && it.isNotEmpty() }
    var highlight by remember(options, value) { mutableIntStateOf(-1) }

    fun select(item: String) {
        if (!focused || !enabled) return
        focus.clearFocus()
        onSuggestionSelect(item)
    }

    Column(modifier) {
        MochiTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.onPreviewKeyEvent { event ->
                if (options == null || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> highlight = (highlight + 1).coerceAtMost(options.lastIndex)
                    Key.DirectionUp -> if (highlight >= 0) highlight-- else return@onPreviewKeyEvent false
                    Key.Enter, Key.NumPadEnter -> select(options.getOrNull(highlight) ?: return@onPreviewKeyEvent false)
                    Key.Escape -> focus.clearFocus()
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
            placeholder = placeholder,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focus.clearFocus()
                    onSearch(value)
                },
            ),
            colors = colors,
            leading = leading,
            trailing = trailing,
            onFocusChange = { focused = it },
        )
        MochiBlurCrossfade(options, Modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.TopStart) { items ->
            if (items != null) {
                SuggestionRows(items, maxHeight, highlight, active = items == options, onSelect = ::select)
            }
        }
    }
}

@Composable
private fun SuggestionRows(items: ImmutableList<String>, maxHeight: Dp, highlight: Int, active: Boolean, onSelect: (String) -> Unit) {
    val state = rememberLazyListState()
    val overscroll = rememberMochiOverscrollEffect()
    LaunchedEffect(active, highlight) {
        if (active && highlight >= 0) {
            val layout = state.layoutInfo
            val row = layout.visibleItemsInfo.firstOrNull { it.index == highlight }
            if (row == null || row.offset < 0 || row.offset + row.size > layout.viewportEndOffset) {
                state.animateScrollToItem(highlight)
            }
        }
    }
    CompositionLocalProvider(LocalMochiListItemSpacing provides 0.dp) {
        LazyColumn(
            modifier = Modifier
                .padding(top = MochiSuggestionFieldDefaults.Gap)
                .heightIn(max = maxHeight)
                .clip(MochiSuggestionFieldDefaults.Shape)
                .mochiScrollIndicator(state, overscroll = overscroll, interactive = false)
                .mochiContainedScroll(overscroll),
            state = state,
            flingBehavior = MochiScrollDefaults.flingBehavior(),
            overscrollEffect = overscroll,
            userScrollEnabled = active,
        ) {
            mochiListSection("suggestions") {
                rows(items.size) { index ->
                    MochiListRow(
                        title = items[index],
                        checked = highlight == index,
                        onClick = if (active) ({ onSelect(items[index]) }) else null,
                    )
                }
            }
        }
    }
}
