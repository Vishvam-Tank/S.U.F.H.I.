package com.sufhi.shield

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val requestCorePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            checkAndRequestLocationPermissions()
        } else {
            Toast.makeText(this, "Core permissions required for shield operation.", Toast.LENGTH_LONG).show()
        }
    }

    private val requestForegroundLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            checkAndRequestBackgroundLocation()
        } else {
            Toast.makeText(this, "Foreground location required.", Toast.LENGTH_LONG).show()
        }
    }

    private val requestBackgroundLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            checkSystemSettings()
        } else {
            Toast.makeText(this, "Background location required for 24/7 tracking.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No UI needed currently, it's a stealth background app.
        // Just start the permission flow.
        
        startPermissionFlow()
    }

    override fun onResume() {
        super.onResume()
        // Re-check system settings in case user returns from Settings page
        if (PermissionManager.hasCorePermissions(this) && 
            PermissionManager.hasForegroundLocationPermission(this)) {
            
            val hasBgLocation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                PermissionManager.hasBackgroundLocationPermission(this)
            } else true
            
            if (hasBgLocation && PermissionManager.isBatteryOptimizationIgnored(this)) {
                SafetyForegroundService.startService(this)
            }
        }
    }

    private fun startPermissionFlow() {
        if (!PermissionManager.hasCorePermissions(this)) {
            requestCorePermissionsLauncher.launch(PermissionManager.CORE_PERMISSIONS)
        } else {
            checkAndRequestLocationPermissions()
        }
    }

    private fun checkAndRequestLocationPermissions() {
        if (!PermissionManager.hasForegroundLocationPermission(this)) {
            requestForegroundLocationLauncher.launch(PermissionManager.FOREGROUND_LOCATION_PERMISSIONS)
        } else {
            checkAndRequestBackgroundLocation()
        }
    }

    private fun checkAndRequestBackgroundLocation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (!PermissionManager.hasBackgroundLocationPermission(this)) {
                // The Location Trap: Foreground must be granted before Background is requested
                requestBackgroundLocationLauncher.launch(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                checkSystemSettings()
            }
        } else {
            checkSystemSettings()
        }
    }

    private fun checkSystemSettings() {
        if (!PermissionManager.isBatteryOptimizationIgnored(this)) {
            Toast.makeText(this, "Please disable battery optimization for this app.", Toast.LENGTH_LONG).show()
            PermissionManager.requestIgnoreBatteryOptimizations(this)
            return
        }
        
        // Let's launch the Immortal Core
        SafetyForegroundService.startService(this)
    }
}
