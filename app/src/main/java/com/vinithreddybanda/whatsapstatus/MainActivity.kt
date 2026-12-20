package com.vinithreddybanda.whatsapstatus

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.theme.MochiScrollEdge
import ui.feice.mochi.theme.LocalMochiSymbolWeight
import ui.feice.mochi.theme.MochiTopBarStyle
import ui.feice.mochi.theme.mochiGlassMaterials
import ui.feice.mochi.utils.mochiEnableEdgeToEdge
import ui.feice.mochi.effect.content.MochiThemeRevealHost
import ui.feice.mochi.effect.content.rememberMochiThemeRevealState
import ui.feice.mochi.effect.content.revealIfShadeChanges

class MainActivity : AppCompatActivity() {
    private val preferences by lazy { getSharedPreferences("app_preferences", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Keep legacy devices on Mochi's adaptive frosted fallback instead of full refraction.
        MochiGraphics.legacyFullLiquidGlass = false

        var themeMode by mutableStateOf(preferences.getString("theme_mode", "System") ?: "System")
        setContent {
            val themeReveal = rememberMochiThemeRevealState()
            val poppins = FontFamily(Font(R.font.poppins_semibold, FontWeight.SemiBold))
            val systemDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                "Light" -> false
                "Dark" -> true
                else -> systemDark
            }
            val frosted = MochiGlass(style = MochiGlassStyle.Frosted)
            MochiThemeRevealHost(state = themeReveal) {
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
                androidx.compose.runtime.CompositionLocalProvider(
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
