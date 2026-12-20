package com.vinithreddybanda.whatsapstatus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.theme.MochiTextStyles
import ui.feice.mochi.theme.defaultTextStyles
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val poppins = remember {
                FontFamily(Font(R.font.poppins_bold, FontWeight.Bold))
            }
            val textStyles = remember(poppins) {
                defaultTextStyles().withPoppins(poppins)
            }

            MochiIosTheme(
                textStyles = textStyles,
                pureBlackDark = true,
                glass = true,
                blur = true,
            ) {
                OnboardingScreen()
            }
        }
    }
}

private fun MochiTextStyles.withPoppins(fontFamily: FontFamily): MochiTextStyles {
    fun androidx.compose.ui.text.TextStyle.poppins() = copy(fontFamily = fontFamily)
    return copy(
        displayLarge = displayLarge.poppins(),
        displayMedium = displayMedium.poppins(),
        displaySmall = displaySmall.poppins(),
        headlineLarge = headlineLarge.poppins(),
        headlineMedium = headlineMedium.poppins(),
        headlineSmall = headlineSmall.poppins(),
        titleLarge = titleLarge.poppins(),
        titleMedium = titleMedium.poppins(),
        titleSmall = titleSmall.poppins(),
        bodyLarge = bodyLarge.poppins(),
        bodyMedium = bodyMedium.poppins(),
        bodySmall = bodySmall.poppins(),
        labelLarge = labelLarge.poppins(),
        labelMedium = labelMedium.poppins(),
        labelSmall = labelSmall.poppins(),
        largeTitle = largeTitle.poppins(),
        navTitle = navTitle.poppins(),
        body = body.poppins(),
        subhead = subhead.poppins(),
        footnote = footnote.poppins(),
    )
}
