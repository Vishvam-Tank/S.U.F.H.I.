package com.sufhi.shield

import android.content.Context
import android.location.Location
import android.util.Log

class RouteMonitor(private val context: Context) {

    private val TAG = "SUFHI_CORE_ROUTE"
    
    // In a full implementation, these would be set via the UI by the user
    private var expectedDestinationLat: Double? = null
    private var expectedDestinationLng: Double? = null
    
    // Deviation threshold in meters
    private val DEVIATION_THRESHOLD = 500f
    
    fun setDestination(lat: Double, lng: Double) {
        expectedDestinationLat = lat
        expectedDestinationLng = lng
        Log.d(TAG, "Destination Set: $lat, $lng")
    }
    
    fun checkDeviation(currentLocation: Location) {
        val destLat = expectedDestinationLat ?: return
        val destLng = expectedDestinationLng ?: return

        val destinationLocation = Location("").apply {
            latitude = destLat
            longitude = destLng
        }

        val distanceToDestination = currentLocation.distanceTo(destinationLocation)
        
        Log.d(TAG, "Distance to destination: $distanceToDestination meters")

        // Extremely basic logic for Phase 4. If distance increases sharply or deviates
        // off the logical path, trigger the warning.
        // For now, if we deviate from an imaginary straight line, or if distance is just very far:
        if (distanceToDestination > DEVIATION_THRESHOLD) {
             Log.w(TAG, "ROUTE DEVIATION DETECTED! Triggering silent local warning.")
             triggerLocalWarning()
        }
    }

    private fun triggerLocalWarning() {
        // Trigger a 60-second silent notification to the user to confirm safety.
        // If unacknowledged, trigger SOS.
        Log.d(TAG, "Local Warning Sent. Awaiting user response...")
        
        // Mocking the 60-second timeout
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            Log.e(TAG, "Warning Timeout! Firing SOS Dispatcher.")
            triggerSosDispatcher("ROUTE_DEVIATION_TIMEOUT")
        }, 60000)
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "Dispatching SOS from $source")
        // Phase 4 execution
    }
}
