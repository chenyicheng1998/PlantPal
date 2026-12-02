package com.example.plantpal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.example.plantpal.ui.navigation.PlantPalNavHost
import com.example.plantpal.ui.theme.PlantPalTheme

class MainActivity : ComponentActivity() {

    // Set when the user taps a reminder notification; the NavHost opens that plant.
    private var openPlantId by mutableLongStateOf(NO_PLANT)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            openPlantId = intent.getLongExtra(EXTRA_PLANT_ID, NO_PLANT)
        }
        setContent {
            PlantPalTheme {
                PlantPalNavHost(
                    openPlantId = openPlantId,
                    onOpenPlantHandled = { openPlantId = NO_PLANT }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openPlantId = intent.getLongExtra(EXTRA_PLANT_ID, NO_PLANT)
    }

    companion object {
        const val EXTRA_PLANT_ID = "com.example.plantpal.EXTRA_PLANT_ID"
        private const val NO_PLANT = -1L
    }
}