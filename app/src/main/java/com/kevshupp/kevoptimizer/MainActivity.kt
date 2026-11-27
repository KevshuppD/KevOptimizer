package com.kevshupp.kevoptimizer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kevshupp.kevoptimizer.ui.AppRoot
import com.kevshupp.kevoptimizer.ui.theme.KevOptimizerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { KevOptimizerTheme { AppRoot() } }
    }
}
