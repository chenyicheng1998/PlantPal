package com.example.plantpal.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

sealed interface ThermometerState {
    data object Idle : ThermometerState
    data object Scanning : ThermometerState
    data object Connecting : ThermometerState

    /** Connected; [reading] is null until the first notification arrives. */
    data class Connected(val reading: ThermometerReading?) : ThermometerState

    data class Failed(val message: String) : ThermometerState
}

/**
 * Reads a Xiaomi LYWSD03MMC (stock firmware): scan for the device, connect over GATT
 * and subscribe to the notifications of characteristic ebe0ccc1. No pairing is needed.
 * The caller must hold the Bluetooth permissions before calling [start].
 */
@SuppressLint("MissingPermission")
class ThermometerClient(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<ThermometerState>(ThermometerState.Idle)
    val state: StateFlow<ThermometerState> = _state.asStateFlow()

    private var gatt: BluetoothGatt? = null
    private var scanner: BluetoothLeScanner? = null
    private var isScanning = false

    private val scanTimeout = Runnable {
        fail("Sensor not found. Close the Mi Home app, hold the phone next to the sensor and try again.")
    }

    fun start() {
        when (_state.value) {
            ThermometerState.Scanning, ThermometerState.Connecting, is ThermometerState.Connected -> return
            else -> Unit
        }
        try {
            val adapter = appContext.getSystemService(BluetoothManager::class.java)?.adapter
            if (adapter == null || !adapter.isEnabled) {
                _state.value = ThermometerState.Failed("Bluetooth is off. Turn it on and try again.")
                return
            }
            val leScanner = adapter.bluetoothLeScanner
            if (leScanner == null) {
                _state.value = ThermometerState.Failed("Bluetooth is not available right now.")
                return
            }
            scanner = leScanner
            _state.value = ThermometerState.Scanning
            isScanning = true
            leScanner.startScan(
                null,
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                scanCallback
            )
            mainHandler.postDelayed(scanTimeout, SCAN_TIMEOUT_MS)
        } catch (e: SecurityException) {
            fail("Bluetooth permission is missing.")
        }
    }

    /** Stops scanning and closes the connection. */
    fun stop() {
        mainHandler.removeCallbacks(scanTimeout)
        stopScan()
        _state.value = ThermometerState.Idle
        closeGatt()
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (!isScanning) return
            val name = result.scanRecord?.deviceName ?: result.device.name
            if (name?.startsWith(SENSOR_NAME) != true) return
            mainHandler.removeCallbacks(scanTimeout)
            stopScan()
            connect(result.device)
        }

        override fun onScanFailed(errorCode: Int) {
            fail("Scanning failed (error $errorCode).")
        }
    }

    private fun connect(device: BluetoothDevice) {
        _state.value = ThermometerState.Connecting
        gatt = device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                fail("Connection lost. Make sure the Mi Home app is closed and try again.")
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val characteristic = gatt.getService(SERVICE_UUID)?.getCharacteristic(DATA_UUID)
            val cccd = characteristic?.getDescriptor(CCCD_UUID)
            if (status != BluetoothGatt.GATT_SUCCESS || characteristic == null || cccd == null) {
                fail("This device does not provide temperature data.")
                return
            }
            gatt.setCharacteristicNotification(characteristic, true)
            writeCccd(gatt, cccd)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _state.value = ThermometerState.Connected(null)
            } else {
                fail("Could not subscribe to the sensor data.")
            }
        }

        // Android 13 and newer
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleData(value)
        }

        // Android 12 and older
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            characteristic.value?.let { handleData(it) }
        }
    }

    @Suppress("DEPRECATION")
    private fun writeCccd(gatt: BluetoothGatt, cccd: BluetoothGattDescriptor) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            gatt.writeDescriptor(cccd)
        }
    }

    private fun handleData(value: ByteArray) {
        ThermometerParser.parse(value)?.let { _state.value = ThermometerState.Connected(it) }
    }

    private fun stopScan() {
        if (isScanning) {
            isScanning = false
            runCatching { scanner?.stopScan(scanCallback) }
        }
    }

    private fun closeGatt() {
        gatt?.let {
            runCatching { it.disconnect() }
            runCatching { it.close() }
        }
        gatt = null
    }

    private fun fail(message: String) {
        mainHandler.removeCallbacks(scanTimeout)
        stopScan()
        closeGatt()
        _state.value = ThermometerState.Failed(message)
    }

    private companion object {
        const val SENSOR_NAME = "LYWSD03MMC"
        const val SCAN_TIMEOUT_MS = 15_000L
        val SERVICE_UUID: UUID = UUID.fromString("ebe0ccb0-7a0a-4b0c-8a1a-6ff2997da3a6")
        val DATA_UUID: UUID = UUID.fromString("ebe0ccc1-7a0a-4b0c-8a1a-6ff2997da3a6")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}