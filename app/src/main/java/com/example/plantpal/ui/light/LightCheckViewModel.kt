package com.example.plantpal.ui.light

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.plantpal.data.Plant
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.sensor.LightSensorSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class LightCheckViewModel(application: Application) : AndroidViewModel(application) {

    private val source = LightSensorSource(application)
    private val repository = PlantRepository.create(application)

    val isSensorAvailable: Boolean = source.isAvailable

    /** Latest lux value, or null until the first reading arrives. */
    val lux: StateFlow<Float?> = source.luxUpdates()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val plants: StateFlow<List<Plant>> = repository.plants
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _selectedPlantId = MutableStateFlow<Long?>(null)
    val selectedPlantId: StateFlow<Long?> = _selectedPlantId.asStateFlow()

    /** Tapping the selected plant again clears the selection. */
    fun onPlantSelected(plantId: Long) {
        _selectedPlantId.update { current -> if (current == plantId) null else plantId }
    }
}