package com.example.plantpal.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.plantpal.data.CareLog
import com.example.plantpal.data.CareType
import com.example.plantpal.data.Plant
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.data.PlantWithCareLogs
import com.example.plantpal.data.remote.CareInfoResult
import com.example.plantpal.data.remote.WikipediaRepository
import com.example.plantpal.domain.CareCalculator
import com.example.plantpal.domain.CareStatus
import com.example.plantpal.ui.navigation.Routes
import com.example.plantpal.util.PhotoFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed interface PlantDetailUiState {
    data object Loading : PlantDetailUiState

    /** The plant does not exist (any more), for example after deleting it. */
    data object NotFound : PlantDetailUiState

    data class Content(
        val plant: Plant,
        val waterStatus: CareStatus,
        val fertilizeStatus: CareStatus,
        /** Newest first. */
        val history: List<CareLog>
    ) : PlantDetailUiState
}

class PlantDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = PlantRepository.create(application)
    private val wikipedia = WikipediaRepository()

    private val plantId: Long = savedStateHandle.get<Long>(Routes.ARG_PLANT_ID) ?: -1L
    private var isDeleting = false

    val uiState: StateFlow<PlantDetailUiState> = repository.plantsWithLogs
        .map<List<PlantWithCareLogs>, PlantDetailUiState> { list ->
            val entry = list.firstOrNull { it.plant.id == plantId }
            if (entry == null) {
                PlantDetailUiState.NotFound
            } else {
                entry.toContent(LocalDate.now())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlantDetailUiState.Loading
        )

    // null = still loading
    private val _careInfo = MutableStateFlow<CareInfoResult?>(null)
    val careInfo: StateFlow<CareInfoResult?> = _careInfo.asStateFlow()

    private var careInfoJob: Job? = null
    private var loadedName: String? = null

    init {
        // Load the Wikipedia summary, and load it again if the plant is renamed.
        viewModelScope.launch {
            repository.plantsWithLogs
                .map { list -> list.firstOrNull { it.plant.id == plantId }?.plant?.name }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { name -> loadCareInfo(name) }
        }
    }

    fun retryCareInfo() {
        loadedName?.let { loadCareInfo(it) }
    }

    private fun loadCareInfo(name: String) {
        loadedName = name
        careInfoJob?.cancel()
        careInfoJob = viewModelScope.launch {
            _careInfo.value = null
            _careInfo.value = wikipedia.fetchSummary(name)
        }
    }

    fun delete() {
        val plant = (uiState.value as? PlantDetailUiState.Content)?.plant ?: return
        if (isDeleting) return
        isDeleting = true
        viewModelScope.launch {
            repository.deletePlant(plant)
            withContext(Dispatchers.IO) { PhotoFileHelper.delete(plant.photoPath) }
            // The list flow now reports "not found" and the screen closes itself.
        }
    }
}

private fun PlantWithCareLogs.toContent(today: LocalDate): PlantDetailUiState.Content =
    PlantDetailUiState.Content(
        plant = plant,
        waterStatus = CareCalculator.statusFor(
            type = CareType.WATER,
            createdDate = plant.createdDate,
            intervalDays = plant.wateringIntervalDays,
            logs = careLogs,
            today = today
        ),
        fertilizeStatus = CareCalculator.statusFor(
            type = CareType.FERTILIZE,
            createdDate = plant.createdDate,
            intervalDays = plant.fertilizingIntervalDays,
            logs = careLogs,
            today = today
        ),
        history = careLogs.sortedWith(
            compareByDescending<CareLog> { it.date }.thenByDescending { it.id }
        )
    )