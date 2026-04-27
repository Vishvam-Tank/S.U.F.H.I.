package com.sufhi.shield

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

class VoiceTriggerManager(private val context: Context) : RecognitionListener {

    private val TAG = "SUFHI_CORE_VOICE"
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private val mainHandler = Handler(Looper.getMainLooper())
    
    // The Safe-Word
    private val SAFE_WORD = "code red"

    fun startListening() {
        if (!PermissionManager.hasCorePermissions(context)) {
            Log.e(TAG, "Missing audio permission for Voice Trigger.")
            return
        }

        // Ensure we initialize on the main thread as required by SpeechRecognizer
        mainHandler.post {
            initRecognizer()
        }
    }

    private fun initRecognizer() {
        if (speechRecognizer != null) {
            speechRecognizer?.destroy()
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer?.setRecognitionListener(this)

        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true) // Force offline edge processing
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        Log.d(TAG, "Starting Offline Voice Trigger Listener...")
        isListening = true
        speechRecognizer?.startListening(recognizerIntent)
    }

    fun stopListening() {
        Log.d(TAG, "Stopping Voice Trigger Listener.")
        isListening = false
        mainHandler.post {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    // --- RecognitionListener Callbacks ---

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}

    override fun onError(error: Int) {
        val errorMessage = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No match"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "RecognitionService busy"
            SpeechRecognizer.ERROR_SERVER -> "Error from server"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Didn't understand, please try again."
        }
        
        // Log.d(TAG, "SpeechRecognizer Error: $errorMessage ($error)")

        // Continuous Loop: Restart immediately if it times out or finds no match
        if (isListening && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_CLIENT)) {
            mainHandler.postDelayed({
                if (isListening) initRecognizer()
            }, 500) // Small delay to prevent runaway loops
        }
    }

    override fun onResults(results: Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            val spokenText = matches[0].lowercase()
            Log.d(TAG, "Heard: $spokenText")

            if (spokenText.contains(SAFE_WORD)) {
                Log.w(TAG, "SAFE-WORD DETECTED! ('$SAFE_WORD')")
                triggerSosDispatcher("VOICE_TRIGGER")
            }
        }

        // Continuous Loop: Restart after processing results
        if (isListening) {
            mainHandler.postDelayed({
                initRecognizer()
            }, 500)
        }
    }

    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "Dispatching SOS from $source")
        // Trigger SOS logic in Phase 4
    }
}
