package com.example.plantpal.ui.light

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.plantpal.sensor.LightSensorSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class LightCheckViewModel(application: Application) : AndroidViewModel(application) {

    private val source = LightSensorSource(application)

    val isSensorAvailable: Boolean = source.isAvailable

    /** Latest lux value, or null until the first reading arrives. */
    val lux: StateFlow<Float?> = source.luxUpdates()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )
}