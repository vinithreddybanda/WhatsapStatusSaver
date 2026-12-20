package com.vinithreddybanda.whatsapstatus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.theme.LocalMochiSymbolWeight
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle
import ui.feice.mochi.theme.MochiScrollEdge
import ui.feice.mochi.theme.MochiTopBarStyle
import ui.feice.mochi.theme.mochiGlassMaterials
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val poppins = remember {
                FontFamily(Font(R.font.poppins_bold, FontWeight.Bold))
            }
            val frosted = remember {
                MochiGlass(style = MochiGlassStyle.Frosted)
            }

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
                CompositionLocalProvider(
                    LocalContentColor provides Color(0xFFF5F5F7),
                    LocalMochiSymbolWeight provides FontWeight.Bold,
                ) {
                    ProvideTextStyle(
                        TextStyle(
                            color = Color(0xFFF5F5F7),
                            fontWeight = FontWeight.Bold,
                            fontFamily = poppins,
                        ),
                    ) {
                        OnboardingScreen()
                    }
                }
            }
        }
    }
}
