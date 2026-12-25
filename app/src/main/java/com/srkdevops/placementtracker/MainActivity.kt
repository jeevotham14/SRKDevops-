package com.srkdevops.placementtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.srkdevops.placementtracker.ui.navigation.PlacementApp
import com.srkdevops.placementtracker.ui.theme.PlacementTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PlacementTrackerTheme {
                PlacementApp()
            }
        }
    }
}
