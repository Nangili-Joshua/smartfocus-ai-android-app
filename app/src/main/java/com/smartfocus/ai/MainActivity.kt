package com.smartfocus.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smartfocus.ai.ui.SmartFocusApp
import com.smartfocus.ai.ui.theme.SmartFocusTheme

/** The app's only activity. Every screen is a Compose function shown inside it. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartFocusTheme {
                SmartFocusApp()
            }
        }
    }
}
