package com.vinithreddybanda.whatsapstatus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ui.feice.mochi.effect.content.MochiThemeRevealHost
import ui.feice.mochi.effect.content.rememberMochiThemeRevealState
import ui.feice.mochi.effect.content.revealIfShadeChanges
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.theme.LocalMochiSymbolWeight
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle
import ui.feice.mochi.theme.MochiScrollEdge
import ui.feice.mochi.theme.MochiTopBarStyle
import ui.feice.mochi.theme.mochiGlassMaterials
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

class MainActivity : ComponentActivity() {
    private val preferences by lazy {
        getSharedPreferences("app_preferences", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val themeReveal = rememberMochiThemeRevealState()
            var themeMode by remember {
                mutableStateOf(preferences.getString("theme_mode", "System") ?: "System")
            }
            val systemDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                "Light" -> false
                "Dark" -> true
                else -> systemDark
            }

            val poppins = remember {
                FontFamily(Font(R.font.poppins_semibold, FontWeight.SemiBold))
            }
            val frosted = remember { MochiGlass(style = MochiGlassStyle.Frosted) }

            MochiThemeRevealHost(themeReveal, Modifier.fillMaxSize()) {
                MochiIosTheme(
                    isDark = dark,
                    pureBlackDark = true,
                    glass = true,
                    blur = true,
                    glassMaterial = frosted,
                    materials = mochiGlassMaterials(
                        glass = frosted,
                        scrollEdge = MochiScrollEdge.of(MochiTopBarStyle.GradientBlur),
                    ),
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides if (dark) Color(0xFFF5F5F7) else Color(0xFF17171A),
                        LocalMochiSymbolWeight provides FontWeight.Bold,
                    ) {
                        ProvideTextStyle(
                            TextStyle(
                                color = if (dark) Color(0xFFF5F5F7) else Color(0xFF17171A),
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = poppins,
                            ),
                        ) {
                            GalleryScreen(
                                themeMode = themeMode,
                                onThemeModeChange = { mode ->
                                    val nextDark = when (mode) {
                                        "Light" -> false
                                        "Dark" -> true
                                        else -> systemDark
                                    }
                                    themeReveal.revealIfShadeChanges(dark, nextDark) {
                                        themeMode = mode
                                        preferences.edit().putString("theme_mode", mode).apply()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
