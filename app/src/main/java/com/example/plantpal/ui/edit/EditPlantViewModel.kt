package com.example.plantpal.ui.edit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.plantpal.data.LightNeed
import com.example.plantpal.data.Plant
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.domain.PlantValidator
import com.example.plantpal.ui.navigation.Routes
import com.example.plantpal.util.PhotoFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditPlantUiState(
    val name: String = "",
    val intervalText: String = "7",
    val fertilizingText: String = "30",
    val lightNeed: LightNeed = LightNeed.MEDIUM,
    val photoPath: String? = null,
    val nameError: String? = null,
    val intervalError: String? = null,
    val fertilizingError: String? = null,
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isFinished: Boolean = false
)

class EditPlantViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = PlantRepository.create(application)

    // null = "add" mode, otherwise the id of the plant being edited
    private val plantId: Long? = savedStateHandle.get<Long>(Routes.ARG_PLANT_ID)
    private var existingPlant: Plant? = null

    // Photos taken while this form was open. Unused ones are deleted when the form closes.
    private val photosTakenHere = mutableSetOf<String>()
    private var finished = false

    private val _uiState = MutableStateFlow(
        EditPlantUiState(isEditing = plantId != null, isLoading = plantId != null)
    )
    val uiState: StateFlow<EditPlantUiState> = _uiState.asStateFlow()

    init {
        plantId?.let { loadPlant(it) }
    }

    private fun loadPlant(id: Long) {
        viewModelScope.launch {
            val plant = repository.getPlant(id)
            if (plant == null) {
                _uiState.update { it.copy(isLoading = false, isFinished = true) }
                return@launch
            }
            existingPlant = plant
            _uiState.update {
                it.copy(
                    name = plant.name,
                    intervalText = plant.wateringIntervalDays.toString(),
                    fertilizingText = plant.fertilizingIntervalDays.toString(),
                    lightNeed = plant.lightNeed,
                    // A photo taken before loading finished wins over the stored one.
                    photoPath = it.photoPath ?: plant.photoPath,
                    isLoading = false
                )
            }
        }
    }

    /** Called when the camera screen returns a new photo. */
    fun onPhotoTaken(path: String) {
        photosTakenHere.add(path)
        _uiState.update { it.copy(photoPath = path) }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onIntervalChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(intervalText = digitsOnly, intervalError = null) }
    }

    fun onFertilizingChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(fertilizingText = digitsOnly, fertilizingError = null) }
    }

    fun onLightNeedChange(value: LightNeed) {
        _uiState.update { it.copy(lightNeed = value) }
    }

    fun save() {
        val state = _uiState.value
        // Ignore taps while a save is running, so one tap can never create two plants.
        if (state.isSaving || state.isLoading) return

        val nameError = PlantValidator.validateName(state.name)
        val intervalError = PlantValidator.validateInterval(state.intervalText)
        val fertilizingError = PlantValidator.validateInterval(state.fertilizingText)
        if (nameError != null || intervalError != null || fertilizingError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    intervalError = intervalError,
                    fertilizingError = fertilizingError
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val name = state.name.trim()
            val waterDays = state.intervalText.trim().toInt()
            val fertilizeDays = state.fertilizingText.trim().toInt()
            val finalPhoto = state.photoPath
            val existing = existingPlant

            if (existing == null) {
                repository.addPlant(
                    Plant(
                        name = name,
                        wateringIntervalDays = waterDays,
                        lightNeed = state.lightNeed,
                        fertilizingIntervalDays = fertilizeDays,
                        photoPath = finalPhoto
                    )
                )
            } else {
                repository.updatePlant(
                    existing.copy(
                        name = name,
                        wateringIntervalDays = waterDays,
                        lightNeed = state.lightNeed,
                        fertilizingIntervalDays = fertilizeDays,
                        photoPath = finalPhoto
                    )
                )
            }

            // The plant is saved: now it is safe to remove photo files that are no longer used.
            finished = true
            val oldPhoto = existing?.photoPath
            withContext(Dispatchers.IO) {
                if (oldPhoto != null && oldPhoto != finalPhoto) PhotoFileHelper.delete(oldPhoto)
                photosTakenHere.filter { it != finalPhoto }.forEach { PhotoFileHelper.delete(it) }
            }

            _uiState.update { it.copy(isSaving = false, isFinished = true) }
        }
    }

    fun delete() {
        val plant = existingPlant ?: return
        if (_uiState.value.isSaving) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.deletePlant(plant)
            finished = true
            withContext(Dispatchers.IO) {
                PhotoFileHelper.delete(plant.photoPath)
                photosTakenHere.forEach { PhotoFileHelper.delete(it) }
            }
            _uiState.update { it.copy(isSaving = false, isFinished = true) }
        }
    }

    override fun onCleared() {
        // The form was closed without saving: delete photos taken for it.
        if (!finished) {
            photosTakenHere.forEach { PhotoFileHelper.delete(it) }
        }
        super.onCleared()
    }
}