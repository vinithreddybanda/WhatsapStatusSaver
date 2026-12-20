package com.vinithreddybanda.whatsapstatus

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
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

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Keep legacy devices on Mochi's adaptive frosted fallback instead of full refraction.
        MochiGraphics.legacyFullLiquidGlass = false

        setContent {
            val frosted = MochiGlass(style = MochiGlassStyle.Frosted)
            MochiIosTheme(
                isDark = true,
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
                    LocalContentColor provides Color(0xFFF5F5F7),
                    LocalMochiSymbolWeight provides FontWeight.Bold,
                ) {
                    ProvideTextStyle(
                        TextStyle(
                            color = Color(0xFFF5F5F7),
                            fontWeight = FontWeight.Bold,
                        ),
                    ) {
                        GalleryScreen()
                    }
                }
            }
        }
    }
}
