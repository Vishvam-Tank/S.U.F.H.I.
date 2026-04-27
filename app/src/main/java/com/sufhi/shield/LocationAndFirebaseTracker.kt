package com.sufhi.shield

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.database.FirebaseDatabase

class LocationAndFirebaseTracker(private val context: Context) {

    private val TAG = "SUFHI_CORE_LOC"
    private var fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
    private var locationCallback: LocationCallback? = null
    
    // Firebase Node
    private val database = FirebaseDatabase.getInstance().reference.child("sos_active_sessions")

    fun startTracking(sessionId: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Location permission not granted.")
            return
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(5000L)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    handleLocationUpdate(location, sessionId)
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback!!, Looper.getMainLooper())
        Log.d(TAG, "High-accuracy location tracking started. Pushing to Firebase node: sos_active_sessions/$sessionId")
    }

    private fun handleLocationUpdate(location: Location, sessionId: String) {
        val lat = location.latitude
        val lng = location.longitude
        Log.d(TAG, "Location Update: Lat: $lat, Lng: $lng")

        // Push to Firebase
        val timestamp = System.currentTimeMillis()
        val payload = mapOf(
            "latitude" to lat,
            "longitude" to lng,
            "timestamp" to timestamp
        )
        
        database.child(sessionId).child(timestamp.toString()).setValue(payload)
            .addOnSuccessListener { Log.d(TAG, "Firebase push successful.") }
            .addOnFailureListener { e -> Log.e(TAG, "Firebase push failed", e) }
    }

    fun stopTracking() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            Log.d(TAG, "Location tracking stopped.")
        }
    }
}
