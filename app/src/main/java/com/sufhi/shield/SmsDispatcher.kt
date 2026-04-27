package com.sufhi.shield

import android.content.Context
import android.telephony.SmsManager
import android.util.Log

class SmsDispatcher {
    
    private val TAG = "SUFHI_CORE_SMS"

    fun dispatchSos(context: Context, latitude: Double?, longitude: Double?, batteryLevel: Int?) {
        if (!PermissionManager.hasCorePermissions(context)) {
            Log.e(TAG, "Cannot send SMS. Core permissions missing.")
            return
        }

        // Hardcoded contacts for Phase 4 testing
        val emergencyContacts = listOf("5551234567")

        val locationString = if (latitude != null && longitude != null) {
            "Live location: https://maps.google.com/?q=$latitude,$longitude"
        } else {
            "Location unavailable."
        }
        
        val batteryString = if (batteryLevel != null) {
            "Battery: $batteryLevel%"
        } else {
            "Battery: Unknown"
        }

        val message = "SOS! I am in danger. $locationString $batteryString"

        try {
            val smsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            for (contact in emergencyContacts) {
                smsManager.sendTextMessage(contact, null, message, null, null)
                Log.d(TAG, "SOS SMS dispatched silently to $contact")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SOS SMS", e)
        }
    }
}
