package com.example.plantpal.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.plantpal.ble.ThermometerClient
import com.example.plantpal.ble.ThermometerState
import kotlinx.coroutines.flow.StateFlow

class ClimateViewModel(application: Application) : AndroidViewModel(application) {

    private val client = ThermometerClient(application)

    val state: StateFlow<ThermometerState> = client.state

    fun connect() = client.start()

    fun disconnect() = client.stop()

    override fun onCleared() {
        client.stop()
        super.onCleared()
    }
}