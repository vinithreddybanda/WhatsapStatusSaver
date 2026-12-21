// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.starter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiNavHost
import ui.feice.mochi.navigation.rememberMochiNavigator
import ui.feice.mochi.theme.ColorSchemeMode
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.ThemeController
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

/** Application entry point, ready to copy into a new project. */
class MochiAppStarterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { MochiAppStarter() }
    }
}

private const val Home = "home"
private const val Detail = "detail"

// Both pages share the same primary action navId so the toolbar buttons can morph together during a side push.
private const val PrimaryAction = "starter.primary"

/**
 * App skeleton containing only the wiring: root theme, overscroll, navigation stack,
 * shared toolbar, and cross-page toast host.
 *
 * Page content is intentionally left empty. Before building each page, define its primary
 * purpose, visual focus, and what it deliberately excludes (or use draft mode to create a draft).
 * Then choose and arrange components according to the app integration guidelines; do not copy
 * layouts from the demo screens.
 */
@Composable
fun MochiAppStarter(modifier: Modifier = Modifier) {
    val controller = remember { ThemeController(ColorSchemeMode.MonetSystem) }
    MochiTheme(controller = controller) {
        val nav = rememberMochiNavigator(Home)
        val toast = rememberMochiToastState()

        ProvideMochiOverscroll {
            MochiNavHost(nav, modifier.fillMaxSize()) { route ->
                val back: @Composable () -> Unit = { MochiBackButton(history = ::starterTitle) }
                // Use MochiLazyCompactTitleScaffold instead when the page has small section headings outside cards.
                when (route) {
                    Home -> MochiLazyLargeTitleScaffold(
                        title = starterTitle(Home),
                        actions = {
                            MochiBarIconButton(
                                onClick = { nav.push(Detail) },
                                modifier = Modifier.semantics { contentDescription = "New" },
                                navId = PrimaryAction,
                                contentKey = "plus",
                            ) { MochiLucideIcon("plus") }
                        },
                    ) {
                        // Page content
                    }

                    Detail -> MochiLazyLargeTitleScaffold(
                        title = starterTitle(Detail),
                        navigationIcon = back,
                        actions = {
                            MochiBarButton(
                                "Done",
                                onClick = {
                                    toast.show("Saved")
                                    nav.pop()
                                },
                                navId = PrimaryAction,
                            )
                        },
                    ) {
                        // Page content
                    }
                }
            }
            // Keep the toast host outside the NavHost so notifications remain visible during navigation.
            MochiToastHost(toast)
        }
    }
}

private fun starterTitle(route: String): String = when (route) {
    Home -> "Home"
    Detail -> "New"
    else -> route
}
