package com.example.plantpal.ui.detail

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.plantpal.ble.ThermometerState
import java.util.Locale

/** "Room climate": temperature and humidity from a Xiaomi LYWSD03MMC sensor. */
@Composable
fun ClimateSection(
    modifier: Modifier = Modifier,
    viewModel: ClimateViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            permissionDenied = false
            viewModel.connect()
        } else {
            permissionDenied = true
        }
    }

    // Do not keep the Bluetooth connection open while the app is in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.disconnect() }

    val onConnect: () -> Unit = {
        if (hasBluetoothPermissions(context)) {
            permissionDenied = false
            viewModel.connect()
        } else {
            permissionLauncher.launch(bluetoothPermissions())
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Room climate", style = MaterialTheme.typography.titleLarge)

        when (val current = state) {
            ThermometerState.Idle -> {
                Text(
                    text = "Read temperature and humidity from a Xiaomi LYWSD03MMC sensor. Close the Mi Home app first.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = onConnect, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Connect sensor")
                }
            }

            ThermometerState.Scanning, ThermometerState.Connecting -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (current == ThermometerState.Scanning) {
                            "Looking for the sensor…"
                        } else {
                            "Connecting…"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedButton(
                    onClick = viewModel::disconnect,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }

            is ThermometerState.Connected -> {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val reading = current.reading
                        if (reading == null) {
                            Text("Connected. Waiting for the first reading…")
                        } else {
                            Text(
                                text = String.format(Locale.ROOT, "%.1f °C", reading.temperatureC),
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "${reading.humidityPercent} % humidity",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = String.format(
                                    Locale.ROOT,
                                    "Sensor battery %.2f V",
                                    reading.batteryMillivolts / 1000.0
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = viewModel::disconnect,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Disconnect") }
            }

            is ThermometerState.Failed -> {
                Text(
                    text = current.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = onConnect, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Try again")
                }
            }
        }

        if (permissionDenied) {
            Text(
                text = "Bluetooth permission is needed to find the sensor. Allow it in the app settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun bluetoothPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

private fun hasBluetoothPermissions(context: Context): Boolean =
    bluetoothPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }