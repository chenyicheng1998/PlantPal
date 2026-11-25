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

/** One row of the plant list: the plant plus what the UI needs to show about its care. */
data class PlantListItem(
    val plant: Plant,
    val waterStatus: CareStatus,
    val fertilizeStatus: CareStatus,
    val lastWatered: LocalDate?,
    val lastFertilized: LocalDate?,
    val wateredToday: Boolean,
    val fertilizedToday: Boolean
)

sealed interface PlantListUiState {
    data object Loading : PlantListUiState
    data class Success(val items: List<PlantListItem>) : PlantListUiState
}

class PlantListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PlantRepository.create(application)

    // Care actions that are being saved right now, so a double tap cannot create two log entries.
    private val careInProgress = mutableSetOf<Pair<Long, CareType>>()

    val uiState: StateFlow<PlantListUiState> = repository.plantsWithLogs
        .map<List<PlantWithCareLogs>, PlantListUiState> { list ->
            PlantListUiState.Success(list.toItems(LocalDate.now()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlantListUiState.Loading
        )

    fun onWatered(plantId: Long) = logCare(plantId, CareType.WATER)

    fun onFertilized(plantId: Long) = logCare(plantId, CareType.FERTILIZE)

    private fun logCare(plantId: Long, type: CareType) {
        val key = plantId to type
        if (!careInProgress.add(key)) return
        viewModelScope.launch {
            try {
                repository.logCare(plantId, type)
            } finally {
                careInProgress.remove(key)
            }
        }
    }
}

/** The plant that needs care first is on top (most overdue first), then by name. */
private fun List<PlantWithCareLogs>.toItems(today: LocalDate): List<PlantListItem> =
    map { entry ->
        val plant = entry.plant
        val lastWatered = CareCalculator.lastCareDate(entry.careLogs, CareType.WATER)
        val lastFertilized = CareCalculator.lastCareDate(entry.careLogs, CareType.FERTILIZE)
        PlantListItem(
            plant = plant,
            waterStatus = CareCalculator.statusFor(
                type = CareType.WATER,
                createdDate = plant.createdDate,
                intervalDays = plant.wateringIntervalDays,
                logs = entry.careLogs,
                today = today
            ),
            fertilizeStatus = CareCalculator.statusFor(
                type = CareType.FERTILIZE,
                createdDate = plant.createdDate,
                intervalDays = plant.fertilizingIntervalDays,
                logs = entry.careLogs,
                today = today
            ),
            lastWatered = lastWatered,
            lastFertilized = lastFertilized,
            wateredToday = lastWatered == today,
            fertilizedToday = lastFertilized == today
        )
    }.sortedWith(
        compareBy<PlantListItem> { minOf(it.waterStatus.daysLeft, it.fertilizeStatus.daysLeft) }
            .thenBy { it.plant.name.lowercase() }
    )