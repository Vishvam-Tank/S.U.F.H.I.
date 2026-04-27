package com.sufhi.shield

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import java.util.UUID

class BleMeshBroadcaster(private val context: Context) {
    private val TAG = "SUFHI_CORE_BLE_TX"
    
    companion object {
        val MESH_SERVICE_UUID: ParcelUuid = ParcelUuid(UUID.fromString("0000181A-0000-1000-8000-00805f9b34fb")) // Standard ESS or custom
    }

    private var advertiseCallback: AdvertiseCallback? = null

    @SuppressLint("MissingPermission")
    fun startBroadcasting(payload: String) {
        if (!PermissionManager.hasBluetoothPermissions(context)) {
            Log.e(TAG, "BLE permissions not granted. Cannot broadcast.")
            return
        }

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter
        
        if (adapter == null || !adapter.isEnabled) {
            Log.e(TAG, "Bluetooth not enabled or not supported.")
            return
        }

        val advertiser = adapter.bluetoothLeAdvertiser
        if (advertiser == null) {
            Log.e(TAG, "BLE Advertising not supported on this device.")
            return
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(MESH_SERVICE_UUID)
            .addServiceData(MESH_SERVICE_UUID, payload.toByteArray(Charsets.UTF_8))
            .build()

        advertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                Log.d(TAG, "BLE Mesh Broadcast Started. Payload: $payload")
            }

            override fun onStartFailure(errorCode: Int) {
                Log.e(TAG, "BLE Mesh Broadcast Failed. Error Code: $errorCode")
            }
        }

        Log.d(TAG, "Starting BLE Advertisement...")
        advertiser.startAdvertising(settings, data, advertiseCallback)
    }

    @SuppressLint("MissingPermission")
    fun stopBroadcasting() {
        if (advertiseCallback == null) return
        
        try {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val advertiser = bluetoothManager.adapter?.bluetoothLeAdvertiser
            advertiser?.stopAdvertising(advertiseCallback)
            Log.d(TAG, "BLE Mesh Broadcast Stopped.")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping broadcast", e)
        }
        advertiseCallback = null
    }
}
