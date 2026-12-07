package com.example.plantpal.ui.doctor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.data.PlantWithCareLogs
import com.example.plantpal.domain.PlantDoctor
import com.example.plantpal.domain.Symptom
import com.example.plantpal.domain.SymptomDiagnosis
import com.example.plantpal.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

sealed interface DoctorUiState {
    data object Loading : DoctorUiState
    data object NotFound : DoctorUiState
    data class Content(
        val plantName: String,
        val selected: Set<Symptom>,
        val diagnoses: List<SymptomDiagnosis>
    ) : DoctorUiState
}

class PlantDoctorViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = PlantRepository.create(application)
    private val plantId: Long = savedStateHandle.get<Long>(Routes.ARG_PLANT_ID) ?: -1L
    private val selected = MutableStateFlow<Set<Symptom>>(emptySet())

    val uiState: StateFlow<DoctorUiState> =
        combine<List<PlantWithCareLogs>, Set<Symptom>, DoctorUiState>(
            repository.plantsWithLogs,
            selected
        ) { list, symptoms ->
            val entry = list.firstOrNull { it.plant.id == plantId }
            if (entry == null) {
                DoctorUiState.NotFound
            } else {
                val facts = PlantDoctor.careFacts(entry.plant, entry.careLogs, LocalDate.now())
                DoctorUiState.Content(
                    plantName = entry.plant.name,
                    selected = symptoms,
                    diagnoses = PlantDoctor.diagnose(symptoms, facts)
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DoctorUiState.Loading
        )

    fun toggle(symptom: Symptom) {
        selected.update { if (symptom in it) it - symptom else it + symptom }
    }
}