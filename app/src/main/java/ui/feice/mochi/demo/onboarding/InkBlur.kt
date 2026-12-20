// Copyright 2026, Mochi Compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.demo.onboarding

import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import ui.feice.mochi.theme.MochiGraphics

/** Exact blur fallback used by Mochi v0.6.6's onboarding ink shader. */
internal fun inkBlur(radius: Float): BlurEffect? {
    val scaled = radius * MochiGraphics.blurScale
    return if (scaled > 0.5f && MochiGraphics.blur) {
        BlurEffect(scaled, scaled, TileMode.Decal)
    } else {
        null
    }
}
