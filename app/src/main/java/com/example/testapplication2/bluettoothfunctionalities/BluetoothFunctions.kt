package com.example.testapplication2.bluettoothfunctionalities

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// Must match BleAdvertiserService exactly — same UUID, same encoding
// ─────────────────────────────────────────────────────────────────────────────

private val APP_SERVICE_UUID = ParcelUuid(
    UUID.fromString("550e8400-e29b-41d4-a716-446655440000")
)

private var activeScanCallback: ScanCallback? = null

/**
 * Starts a BLE scan looking for the teacher's broadcast from [BleAdvertiserService].
 */
@SuppressLint("MissingPermission")
fun startBleScanning(
    context: Context,
    onSessionCodeFound: (sessionCode: String) -> Unit
): Result<Unit> {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val adapter = manager?.adapter
        ?: return Result.failure(Exception("Bluetooth is not available on this device."))

    if (!adapter.isEnabled) {
        return Result.failure(Exception("Bluetooth is turned off. Please enable it to check in."))
    }

    val scanner = adapter.bluetoothLeScanner
        ?: return Result.failure(Exception("BLE scanning is not supported on this device."))

    stopBleScanning(context)

    val filter = ScanFilter.Builder()
        .setServiceData(APP_SERVICE_UUID, null)
        .build()

    val settings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .build()

    val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val bytes = result.scanRecord?.getServiceData(APP_SERVICE_UUID) ?: return
            val sessionCode = String(bytes, Charsets.UTF_8).trim()
            if (sessionCode.isNotBlank()) {
                onSessionCodeFound(sessionCode)
            }
        }
    }

    activeScanCallback = callback

    try {
        scanner.startScan(listOf(filter), settings, callback)
    } catch (_: SecurityException) {
        activeScanCallback = null
        return Result.failure(Exception("Missing Bluetooth permission"))
    }

    return Result.success(Unit)
}

/**
 * Stops the BLE scan.
 */
@SuppressLint("MissingPermission")
fun stopBleScanning(context: Context) {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    val scanner = manager?.adapter?.bluetoothLeScanner

    try {
        activeScanCallback?.let { scanner?.stopScan(it) }
    } catch (_: Exception) {
        // Renamed 'e' to '_' to fix "Parameter 'e' is never used" warning
    } finally {
        activeScanCallback = null
    }
}
