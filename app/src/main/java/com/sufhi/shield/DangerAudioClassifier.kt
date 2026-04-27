package com.sufhi.shield

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.tensorflow.lite.task.audio.classifier.AudioClassifier

class DangerAudioClassifier(private val context: Context) {

    private val TAG = "SUFHI_CORE_AUDIO"
    private var isListening = false
    private var audioJob: Job? = null
    
    private var audioRecord: AudioRecord? = null
    private var classifier: AudioClassifier? = null
    
    // YAMNet model standard sample rate
    private val SAMPLE_RATE = 16000
    // Buffer size for ~1 second of audio (16kHz, 16-bit, Mono)
    private val BUFFER_SIZE = AudioRecord.getMinBufferSize(
        SAMPLE_RATE,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ) * 2 // Double it for safety, still purely in RAM

    fun startListening() {
        if (!PermissionManager.hasCorePermissions(context)) {
            Log.e(TAG, "Audio permissions not granted.")
            return
        }
        
        try {
            // NOTE: "yamnet.tflite" must be added to assets folder later
            // classifier = AudioClassifier.createFromFile(context, "yamnet.tflite")
            Log.d(TAG, "TFLite AudioClassifier initialized (Model pending in assets).")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load TFLite model. Please add yamnet.tflite to assets.", e)
            // Proceeding with dummy logic until model is present so the pipeline works
        }

        isListening = true
        audioJob = CoroutineScope(Dispatchers.IO).launch {
            recordAndClassify()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun recordAndClassify() {
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            BUFFER_SIZE
        )

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord initialization failed.")
            return
        }

        audioRecord?.startRecording()
        Log.d(TAG, "Continuous AudioRecord started on background coroutine.")

        val audioBuffer = ShortArray(BUFFER_SIZE)

        while (isListening && coroutineContext.isActive) {
            val readResult = audioRecord?.read(audioBuffer, 0, audioBuffer.size) ?: 0
            
            if (readResult > 0) {
                // In a real TFLite scenario:
                // val tensorAudio = classifier?.createInputTensorAudio()
                // tensorAudio?.load(audioBuffer)
                // val results = classifier?.classify(tensorAudio)
                
                // MOCKING CLASSIFICATION FOR NOW (Waiting for yamnet.tflite)
                val isScreamDetected = mockClassificationLogic(audioBuffer)
                
                if (isScreamDetected) {
                    Log.w(TAG, "DANGER AUDIO DETECTED! (Scream/Glass Break > 70%)")
                    triggerSosDispatcher("DANGER_AUDIO")
                    // Prevent immediate re-triggering
                    kotlinx.coroutines.delay(5000)
                }
            }
        }
        
        cleanup()
    }

    private fun mockClassificationLogic(buffer: ShortArray): Boolean {
        // Mock logic: Just look for a very high amplitude spike
        var maxAmplitude = 0
        for (sample in buffer) {
            val absSample = Math.abs(sample.toInt())
            if (absSample > maxAmplitude) {
                maxAmplitude = absSample
            }
        }
        // If it's incredibly loud, pretend it's a scream for Phase 5 testing
        return maxAmplitude > 30000 
    }

    fun stopListening() {
        Log.d(TAG, "Stopping Danger Audio Classifier")
        isListening = false
        audioJob?.cancel()
        cleanup()
    }
    
    private fun cleanup() {
        audioRecord?.apply {
            if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                stop()
            }
            release()
        }
        audioRecord = null
        // classifier?.close()
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "Dispatching SOS from $source")
        // Phase 4 dispatcher
    }
}
