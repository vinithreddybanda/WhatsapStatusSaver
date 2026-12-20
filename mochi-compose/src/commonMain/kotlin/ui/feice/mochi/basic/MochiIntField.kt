// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/**
 * 单行整数输入。只有值改变且落在 [valueRange] 内时才调用 [onValueChange]。
 *
 * 编辑时可以暂时清空、只写负号或越界。按完成、失焦、禁用或重建后恢复外部的 [value]。
 * 允许负数时请求 ASCII 键盘，以便输入负号。非负范围请求数字键盘。
 * [rangeError] 是越界时显示的文案，省略时显示上下限。其他插槽沿用 [MochiTextField]。
 */
@Composable
public fun MochiIntField(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: IntRange = MochiIntFieldDefaults.ValueRange,
    placeholder: String = "",
    rangeError: String? = null,
    supportingText: String? = null,
    selectAllOnFocus: Boolean = true,
    colors: MochiTextFieldColors = MochiTextFieldDefaults.colors(),
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    require(!valueRange.isEmpty()) { "valueRange must contain at least one integer" }
    val focus = LocalFocusManager.current
    var draft by remember(value, valueRange, enabled) { mutableStateOf<String?>(null) }
    val text = draft ?: value.toString()
    val incomplete = text.isEmpty() || text == "-"
    val invalid = !incomplete && text.toIntOrNull()?.let { it in valueRange } != true
    MochiTextField(
        value = text,
        onValueChange = { input ->
            val digits = if (valueRange.first < 0) input.removePrefix("-") else input
            if (digits.all { it in '0'..'9' }) {
                val number = input.toIntOrNull()
                if (number != null && number in valueRange && number != value) {
                    draft = null
                    onValueChange(number)
                } else {
                    draft = input
                }
            }
        },
        modifier = modifier,
        placeholder = placeholder,
        enabled = enabled,
        error = if (invalid) rangeError ?: "${valueRange.first} – ${valueRange.last}" else null,
        supportingText = supportingText,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (valueRange.first < 0) KeyboardType.Ascii else KeyboardType.Number,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        selectAllOnFocus = selectAllOnFocus,
        colors = colors,
        leading = leading,
        trailing = trailing,
        onFocusChange = { if (!it) draft = null },
    )
}
