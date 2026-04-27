package com.sufhi.shield

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.database.FirebaseDatabase

class BleMeshScanner(private val context: Context) {
    private val TAG = "SUFHI_CORE_BLE_RX"
    private var scanCallback: ScanCallback? = null

    @SuppressLint("MissingPermission")
    fun startScanning() {
        if (!PermissionManager.hasBluetoothPermissions(context)) {
            Log.e(TAG, "BLE permissions not granted. Cannot scan.")
            return
        }

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter
        
        if (adapter == null || !adapter.isEnabled) {
            Log.e(TAG, "Bluetooth not enabled or not supported.")
            return
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            Log.e(TAG, "BLE Scanning not supported on this device.")
            return
        }

        val filter = ScanFilter.Builder()
            .setServiceUuid(BleMeshBroadcaster.MESH_SERVICE_UUID)
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()

        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val serviceData = result.scanRecord?.getServiceData(BleMeshBroadcaster.MESH_SERVICE_UUID)
                if (serviceData != null) {
                    val payloadStr = String(serviceData, Charsets.UTF_8)
                    Log.d(TAG, "Mesh Beacon Detected! Payload: $payloadStr")
                    handleReceivedBeacon(payloadStr)
                }
            }
            
            override fun onScanFailed(errorCode: Int) {
                Log.e(TAG, "BLE Scan Failed. Error Code: $errorCode")
            }
        }

        Log.d(TAG, "Starting BLE Mesh Relay Scanner...")
        scanner.startScan(listOf(filter), settings, scanCallback)
    }

    private fun handleReceivedBeacon(payloadStr: String) {
        val parsed = PayloadCompressor.decompressPayload(payloadStr)
        if (parsed != null) {
            Log.d(TAG, "Parsed Payload: $parsed")
            if (isNetworkAvailable()) {
                Log.d(TAG, "Internet active. Relaying beacon to Firebase...")
                val deviceId = parsed["deviceId"] as Int
                val database = FirebaseDatabase.getInstance().reference.child("mesh_relays").child(deviceId.toString())
                
                val relayData = parsed.toMutableMap()
                relayData["relayTimestamp"] = System.currentTimeMillis()
                
                database.push().setValue(relayData)
            } else {
                Log.d(TAG, "No internet. Cannot relay beacon.")
            }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val actNw = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            else -> false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScanning() {
        if (scanCallback == null) return
        
        try {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val scanner = bluetoothManager.adapter?.bluetoothLeScanner
            scanner?.stopScan(scanCallback)
            Log.d(TAG, "BLE Mesh Scanner Stopped.")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping scan", e)
        }
        scanCallback = null
    }
}
