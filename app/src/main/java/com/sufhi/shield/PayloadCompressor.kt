package com.sufhi.shield

import android.util.Base64
import java.nio.ByteBuffer

object PayloadCompressor {
    // BLE Payload structure:
    // Format: "SOS:" + Base64(lat_float, lon_float, battery_byte, device_id_short)
    
    fun compressPayload(lat: Double, lon: Double, battery: Int, deviceId: Int): String {
        val buffer = ByteBuffer.allocate(11) // 4 (lat) + 4 (lon) + 1 (batt) + 2 (id)
        buffer.putFloat(lat.toFloat())
        buffer.putFloat(lon.toFloat())
        buffer.put(battery.toByte())
        buffer.putShort(deviceId.toShort())
        
        val base64 = Base64.encodeToString(buffer.array(), Base64.NO_WRAP or Base64.URL_SAFE)
        return "SOS:$base64"
    }
    
    fun decompressPayload(compressed: String): Map<String, Any>? {
        if (!compressed.startsWith("SOS:")) return null
        
        try {
            val base64Part = compressed.removePrefix("SOS:")
            val bytes = Base64.decode(base64Part, Base64.NO_WRAP or Base64.URL_SAFE)
            val buffer = ByteBuffer.wrap(bytes)
            
            val lat = buffer.float
            val lon = buffer.float
            val battery = buffer.get().toInt()
            val deviceId = buffer.short.toInt()
            
            return mapOf(
                "latitude" to lat,
                "longitude" to lon,
                "battery" to battery,
                "deviceId" to deviceId
            )
        } catch (e: Exception) {
            return null
        }
    }
}
