package com.vinithreddybanda.whatsapstatus

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import ui.feice.mochi.effect.glass.MochiGlass
import ui.feice.mochi.effect.glass.MochiGlassStyle
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MochiIosTheme(
                glass = true,
                blur = true,
                pureBlackDark = false,
                glassMaterial = MochiGlass(style = MochiGlassStyle.Frosted),
            ) {
                GalleryScreen()
            }
        }
    }
}
