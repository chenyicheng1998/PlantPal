package com.example.plantpal.ui.chat

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.plantpal.BuildConfig
import com.example.plantpal.data.Plant
import com.example.plantpal.data.PlantRepository
import com.example.plantpal.data.ai.AiRepository
import com.example.plantpal.data.ai.AiResult
import com.example.plantpal.data.ai.ChatTurn
import com.example.plantpal.domain.CareFacts
import com.example.plantpal.domain.PlantDoctor
import com.example.plantpal.ui.navigation.Routes
import com.example.plantpal.util.ImageEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val hasImage: Boolean = false,
    val isError: Boolean = false
)

data class ChatUiState(
    val plantName: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val hasAttachment: Boolean = false,
    val canUsePlantPhoto: Boolean = false,
    val isSending: Boolean = false,
    val isEncodingImage: Boolean = false
)

class ChatViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val appContext: Application = application
    private val repository = PlantRepository.create(application)
    private val ai = AiRepository()
    private val plantId: Long = savedStateHandle.get<Long>(Routes.ARG_PLANT_ID) ?: -1L

    val hasApiKey: Boolean = BuildConfig.GEMINI_API_KEY.isNotBlank()

    // The conversation as it is sent to the AI.
    private val turns = mutableListOf<ChatTurn>()
    private var attachedImage: String? = null
    private var plantPhotoPath: String? = null
    private var plantContext: String? = null
    private var nextId = 1L

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { loadPlant() }
    }

    private suspend fun loadPlant() {
        val entry = repository.plantsWithLogs.first().firstOrNull { it.plant.id == plantId } ?: return
        val facts = PlantDoctor.careFacts(entry.plant, entry.careLogs, LocalDate.now())
        plantContext = buildContext(entry.plant, facts)
        plantPhotoPath = entry.plant.photoPath
        _uiState.update {
            it.copy(plantName = entry.plant.name, canUsePlantPhoto = entry.plant.photoPath != null)
        }
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value) }
    }

    fun attachFromUri(uri: Uri) = encodeAttachment { ImageEncoder.fromUri(appContext, uri) }

    fun attachPlantPhoto() {
        val path = plantPhotoPath ?: return
        encodeAttachment { ImageEncoder.fromFile(path) }
    }

    fun removeAttachment() {
        attachedImage = null
        _uiState.update { it.copy(hasAttachment = false) }
    }

    private fun encodeAttachment(block: () -> String?) {
        _uiState.update { it.copy(isEncodingImage = true) }
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) { block() }
            attachedImage = data
            _uiState.update { it.copy(isEncodingImage = false, hasAttachment = data != null) }
            if (data == null) {
                addMessage(ChatMessage(nextId++, fromUser = false, text = "Could not read that photo.", isError = true))
            }
        }
    }

    fun send() {
        val state = _uiState.value
        val text = state.input.trim()
        if (text.isEmpty() || state.isSending || state.isEncodingImage) return

        val image = attachedImage
        val turn = ChatTurn(role = "user", text = text, imageBase64 = image)
        turns.add(turn)
        attachedImage = null
        _uiState.update {
            it.copy(
                messages = it.messages + ChatMessage(nextId++, fromUser = true, text = text, hasImage = image != null),
                input = "",
                hasAttachment = false,
                isSending = true
            )
        }

        viewModelScope.launch {
            when (val result = ai.ask(turns.toList(), plantContext)) {
                is AiResult.Answer -> {
                    turns.add(ChatTurn(role = "assistant", text = result.text))
                    _uiState.update {
                        it.copy(
                            messages = it.messages + ChatMessage(nextId++, fromUser = false, text = result.text),
                            isSending = false
                        )
                    }
                }

                else -> {
                    // Take the failed question back, so the user can send it again.
                    turns.remove(turn)
                    attachedImage = image
                    val message = when (result) {
                        AiResult.NoKey -> "No API key found. Add GEMINI_API_KEY to local.properties and rebuild the app."
                        AiResult.Offline -> "You seem to be offline. Check your internet connection."
                        is AiResult.Failed -> result.message
                        is AiResult.Answer -> ""
                    }
                    _uiState.update {
                        it.copy(
                            messages = it.messages.dropLast(1) +
                                    ChatMessage(nextId++, fromUser = false, text = message, isError = true),
                            input = text,
                            hasAttachment = image != null,
                            isSending = false
                        )
                    }
                }
            }
        }
    }

    private fun addMessage(message: ChatMessage) {
        _uiState.update { it.copy(messages = it.messages + message) }
    }

    private fun buildContext(plant: Plant, facts: CareFacts): String = buildString {
        append("The user's plant is \"${plant.name}\" (light need: ${plant.lightNeed.name.lowercase()}). ")
        append("Watering plan: every ${facts.waterIntervalDays} days")
        append(if (facts.waterDaysOverdue > 0) ", currently ${facts.waterDaysOverdue} days overdue. " else ", on schedule. ")
        append("Fertilizing plan: every ${facts.fertilizeIntervalDays} days")
        append(if (facts.fertilizeDaysOverdue > 0) ", currently ${facts.fertilizeDaysOverdue} days overdue." else ", on schedule.")
    }
}