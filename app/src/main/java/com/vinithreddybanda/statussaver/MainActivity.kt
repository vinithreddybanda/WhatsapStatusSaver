package com.vinithreddybanda.statussaver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.media3.common.util.UnstableApi
import androidx.activity.compose.setContent
import ui.feice.mochi.utils.mochiEnableEdgeToEdge

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        mochiEnableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { StatusSaverApp() }
    }
}
