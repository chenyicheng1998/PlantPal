package com.example.plantpal.ui.list

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.plantpal.data.CareType
import com.example.plantpal.data.Plant
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.data.PlantWithCareLogs
import com.example.plantpal.domain.CareCalculator
import com.example.plantpal.domain.CareStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** One row of the plant list: the plant plus what the UI needs to show about watering. */
data class PlantListItem(
    val plant: Plant,
    val status: CareStatus,
    val lastWatered: LocalDate?,
    val wateredToday: Boolean
)

sealed interface PlantListUiState {
    data object Loading : PlantListUiState
    data class Success(val items: List<PlantListItem>) : PlantListUiState
}

class PlantListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlantRepository.create(application)

    // Plants that are being saved right now, so a double tap cannot create two log entries.
    private val wateringInProgress = mutableSetOf<Long>()

    val uiState: StateFlow<PlantListUiState> = repository.plantsWithLogs
        .map<List<PlantWithCareLogs>, PlantListUiState> { list ->
            PlantListUiState.Success(list.toItems(LocalDate.now()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlantListUiState.Loading
        )

    fun onWatered(plantId: Long) {
        if (!wateringInProgress.add(plantId)) return
        viewModelScope.launch {
            try {
                repository.logCare(plantId, CareType.WATER)
            } finally {
                wateringInProgress.remove(plantId)
            }
        }
    }
}

/** Plants that need water first (most overdue on top), then by name. */
private fun List<PlantWithCareLogs>.toItems(today: LocalDate): List<PlantListItem> =
    map { entry ->
        val lastWatered = CareCalculator.lastCareDate(entry.careLogs, CareType.WATER)
        PlantListItem(
            plant = entry.plant,
            status = CareCalculator.statusFor(
                type = CareType.WATER,
                createdDate = entry.plant.createdDate,
                intervalDays = entry.plant.wateringIntervalDays,
                logs = entry.careLogs,
                today = today
            ),
            lastWatered = lastWatered,
            wateredToday = lastWatered == today
        )
    }.sortedWith(
        compareBy<PlantListItem> { it.status.daysLeft }.thenBy { it.plant.name.lowercase() }
    )