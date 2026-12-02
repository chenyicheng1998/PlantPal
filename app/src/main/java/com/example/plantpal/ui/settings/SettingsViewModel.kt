package com.example.plantpal.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.plantpal.data.ReminderSettings
import com.example.plantpal.data.SettingsRepository
import com.example.plantpal.reminder.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    /** null until the saved settings have been read. */
    val settings: StateFlow<ReminderSettings?> = repository.reminderSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(enabled)
            applySchedule()
        }
    }

    fun setTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setTime(hour, minute)
            applySchedule()
        }
    }

    fun sendTestReminder() {
        ReminderScheduler.runNow(getApplication())
    }

    private suspend fun applySchedule() {
        ReminderScheduler.apply(getApplication(), repository.reminderSettings.first())
    }
}