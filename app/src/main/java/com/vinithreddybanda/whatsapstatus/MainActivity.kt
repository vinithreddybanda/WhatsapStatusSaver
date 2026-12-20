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
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val poppins = remember {
                FontFamily(
                    Font(R.font.poppins_bold, FontWeight.Bold),
                    Font(R.font.ntr_regular, FontWeight.Normal),
                )
            }
            MochiTheme {
                CompositionLocalProvider(
                    LocalContentColor provides MochiTheme.colorScheme.onSurface,
                ) {
                    ProvideTextStyle(
                        TextStyle(
                            color = MochiTheme.colorScheme.onSurface,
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
