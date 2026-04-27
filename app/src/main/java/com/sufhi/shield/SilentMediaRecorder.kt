package com.sufhi.shield

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executors

class SilentMediaRecorder(private val context: Context) : LifecycleOwner {

    private val TAG = "SUFHI_CORE_MEDIA"
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    
    init {
        // We act as our own LifecycleOwner to bind CameraX headlessly
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun startSilentRecording() {
        Log.d(TAG, "Preparing Silent Recording...")
        if (!PermissionManager.hasCorePermissions(context)) {
            Log.e(TAG, "Missing camera/audio permissions.")
            return
        }

        // Move lifecycle to STARTED to satisfy CameraX
        lifecycleRegistry.currentState = Lifecycle.State.STARTED

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.LOWEST)) // Lowest quality for stealth and size
                .build()

            videoCapture = VideoCapture.withOutput(recorder)

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    videoCapture
                )
                Log.d(TAG, "CameraX bound headlessly.")
                
                // Start the actual recording immediately
                executeRecording()

            } catch (e: Exception) {
                Log.e(TAG, "Use case binding failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @SuppressLint("MissingPermission")
    private fun executeRecording() {
        val videoCapture = this.videoCapture ?: return

        // Save securely in hidden internal storage
        val name = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US).format(System.currentTimeMillis())
        val videoFile = File(context.filesDir, "SOS_EVIDENCE_$name.mp4")
        
        val outputOptions = FileOutputOptions.Builder(videoFile).build()

        activeRecording = videoCapture.output
            .prepareRecording(context, outputOptions)
            .withAudioEnabled()
            .start(ContextCompat.getMainExecutor(context)) { recordEvent ->
                when (recordEvent) {
                    is VideoRecordEvent.Start -> {
                        Log.d(TAG, "Silent Recording Started successfully. Hidden at: ${videoFile.absolutePath}")
                        
                        // Automatically stop after 30 seconds
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            stopRecording()
                        }, 30000)
                    }
                    is VideoRecordEvent.Finalize -> {
                        if (!recordEvent.hasError()) {
                            Log.d(TAG, "Silent Recording Finalized successfully.")
                        } else {
                            Log.e(TAG, "Recording finalized with error: ${recordEvent.error}")
                        }
                    }
                }
            }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        Log.d(TAG, "Recording stopped and lifecycle destroyed.")
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry
}
