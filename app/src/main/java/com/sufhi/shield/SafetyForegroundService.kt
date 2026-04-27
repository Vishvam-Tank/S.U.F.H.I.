package com.sufhi.shield

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlin.math.sqrt

class SafetyForegroundService : Service(), SensorEventListener {

    companion object {
        private const val TAG = "SUFHI_CORE"
        private const val CHANNEL_ID = "SafetyForegroundServiceChannel"
        private const val NOTIFICATION_ID = 1001
        
        fun startService(context: Context) {
            val startIntent = Intent(context, SafetyForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(startIntent)
            } else {
                context.startService(startIntent)
            }
        }
    }

    // Sensors
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var barometer: Sensor? = null

    // Shake Detection logic
    private var gravity = FloatArray(3)
    private var linearAcceleration = FloatArray(3)
    private val SHAKE_THRESHOLD = 15.0f // Heavy threshold to isolate violent shaking
    
    // Altitude Drop logic
    private var lastPressure = -1f
    private val PRESSURE_DROP_THRESHOLD = 0.5f // Change in hPa (millibars) indicating a sudden drop
    private val ZERO_G_THRESHOLD = 2.0f // Near zero gravity
    
    // Phase 4 - The Lifeline
    private lateinit var smsDispatcher: SmsDispatcher
    private lateinit var locationTracker: LocationAndFirebaseTracker
    private lateinit var silentMediaRecorder: SilentMediaRecorder
    private lateinit var routeMonitor: RouteMonitor

    // Phase 5 - Edge AI & Audio
    private lateinit var dangerAudioClassifier: DangerAudioClassifier
    private lateinit var voiceTriggerManager: VoiceTriggerManager

    // Phase 6 - BLE Mesh
    private lateinit var bleMeshScanner: BleMeshScanner
    private lateinit var bleMeshBroadcaster: BleMeshBroadcaster

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "SafetyForegroundService: onCreate() called")
        createNotificationChannel()
        
        // Initialize Sensors
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        barometer = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
        
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d(TAG, "SafetyForegroundService: Accelerometer registered")
        } else {
            Log.d(TAG, "SafetyForegroundService: Accelerometer NOT FOUND")
        }
        
        if (barometer != null) {
            sensorManager.registerListener(this, barometer, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d(TAG, "SafetyForegroundService: Barometer registered")
        } else {
            Log.d(TAG, "SafetyForegroundService: Barometer NOT FOUND")
        }

        // Initialize Phase 4 Components
        smsDispatcher = SmsDispatcher()
        locationTracker = LocationAndFirebaseTracker(this)
        silentMediaRecorder = SilentMediaRecorder(this)
        routeMonitor = RouteMonitor(this)

        // Initialize Phase 5 Components
        dangerAudioClassifier = DangerAudioClassifier(this)
        voiceTriggerManager = VoiceTriggerManager(this)

        // Initialize Phase 6 Components
        bleMeshScanner = BleMeshScanner(this)
        bleMeshBroadcaster = BleMeshBroadcaster(this)

        // Register Screen Toggle Receiver dynamically
        screenStateReceiver = ScreenStateReceiver()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenStateReceiver, filter)
        Log.d(TAG, "SafetyForegroundService: ScreenStateReceiver registered")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "SafetyForegroundService: onStartCommand() starting Immortal Core")
        
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE
        } else {
            0
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            pendingIntentFlags
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SUFHI Shield")
            .setContentText("Shield Active - Monitoring Environment")
            .setSmallIcon(android.R.drawable.ic_secure)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)

        // Start Phase 5 Audio Listeners
        dangerAudioClassifier.startListening()
        voiceTriggerManager.startListening()

        // Start Phase 6 BLE Mesh Relay Scanner (Always listening)
        bleMeshScanner.startScanning()

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "SafetyForegroundService: onDestroy() called")
        sensorManager.unregisterListener(this)
        unregisterReceiver(screenStateReceiver)
        
        // Stop Audio Listeners
        dangerAudioClassifier.stopListening()
        voiceTriggerManager.stopListening()
        
        // Stop BLE Mesh
        bleMeshScanner.stopScanning()
        bleMeshBroadcaster.stopBroadcasting()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    // --- SENSOR LOGIC ---

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> handleAccelerometer(event)
            Sensor.TYPE_PRESSURE -> handleBarometer(event)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed
    }

    private fun handleAccelerometer(event: SensorEvent) {
        // High-pass filter to isolate sudden, violent movements
        val alpha = 0.8f
        
        // Isolate gravity
        gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
        gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
        gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]

        // Remove gravity contribution to get pure linear acceleration
        linearAcceleration[0] = event.values[0] - gravity[0]
        linearAcceleration[1] = event.values[1] - gravity[1]
        linearAcceleration[2] = event.values[2] - gravity[2]

        val magnitude = sqrt(
            (linearAcceleration[0] * linearAcceleration[0] +
             linearAcceleration[1] * linearAcceleration[1] +
             linearAcceleration[2] * linearAcceleration[2]).toDouble()
        ).toFloat()

        if (magnitude > SHAKE_THRESHOLD) {
            Log.d(TAG, "SafetyForegroundService: VIOLENT SHAKE DETECTED! Magnitude: $magnitude")
            triggerSosDispatcher("VIOLENT_SHAKE")
        }
        
        // Zero-G Check for Freefall
        val totalGravity = sqrt(
            (event.values[0] * event.values[0] +
             event.values[1] * event.values[1] +
             event.values[2] * event.values[2]).toDouble()
        ).toFloat()
        
        if (totalGravity < ZERO_G_THRESHOLD) {
            Log.d(TAG, "SafetyForegroundService: ZERO-G DETECTED! Gravity: $totalGravity")
            // Fall needs to be confirmed by pressure drop or can trigger pre-warning
        }
    }

    private fun handleBarometer(event: SensorEvent) {
        val currentPressure = event.values[0]
        
        if (lastPressure == -1f) {
            lastPressure = currentPressure
            return
        }
        
        val pressureDiff = currentPressure - lastPressure
        if (pressureDiff > PRESSURE_DROP_THRESHOLD) {
            Log.d(TAG, "SafetyForegroundService: RAPID ALTITUDE DROP DETECTED! PressureDiff: $pressureDiff")
            triggerSosDispatcher("ALTITUDE_DROP")
        }
        
        // Smooth out pressure readings slightly
        lastPressure = (lastPressure * 0.9f) + (currentPressure * 0.1f)
    }

    // --- SCREEN STATE LOGIC ---
    
    inner class ScreenStateReceiver : BroadcastReceiver() {
        private var screenToggleCount = 0
        private var lastToggleTime = 0L
        private val TOGGLE_TIMEOUT_MS = 3000L // 3 seconds window

        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_SCREEN_OFF) {
                val currentTime = System.currentTimeMillis()
                
                if (currentTime - lastToggleTime > TOGGLE_TIMEOUT_MS) {
                    screenToggleCount = 0
                }
                
                screenToggleCount++
                lastToggleTime = currentTime
                
                Log.d(TAG, "SafetyForegroundService: Screen Toggled ($action). Count: $screenToggleCount")

                if (screenToggleCount >= 4) {
                    Log.d(TAG, "SafetyForegroundService: POWER BUTTON 4X DETECTED!")
                    triggerSosDispatcher("POWER_BUTTON_4X")
                    screenToggleCount = 0 // Reset
                }
            }
        }
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "SafetyForegroundService: *** DISPATCHING FULL SOS FROM $source ***")
        
        // Mock values for Lat, Lng, Battery, Device ID
        val mockLat = 40.7128
        val mockLng = -74.0060
        val mockBattery = 85
        val deviceId = 1234
        
        // Check internet connection
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        val hasInternet = capabilities?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        if (hasInternet) {
            Log.d(TAG, "Internet is active. Proceeding with standard dispatch.")
            // 1. Send Background SMS
            smsDispatcher.dispatchSos(this, mockLat, mockLng, mockBattery) 
            
            // 2. Start Live Firebase Tracking
            val sessionId = "SOS_" + System.currentTimeMillis()
            locationTracker.startTracking(sessionId)
        } else {
            Log.e(TAG, "CRITICAL: NO INTERNET CONNECTION! Activating BLE Mesh Beacon.")
            // Compress payload and broadcast via BLE
            val payload = PayloadCompressor.compressPayload(mockLat, mockLng, mockBattery, deviceId)
            bleMeshBroadcaster.startBroadcasting(payload)
            
            // Still attempt SMS as it uses cellular network, not strictly data
            smsDispatcher.dispatchSos(this, mockLat, mockLng, mockBattery)
        }
        
        // 3. Start Silent Evidence Recording (Local storage)
        silentMediaRecorder.startSilentRecording()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Safety Foreground Service Channel",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Keeps the SOS Shield active in the background."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(serviceChannel)
        }
    }
}
