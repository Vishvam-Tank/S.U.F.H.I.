package com.sufhi.shield

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class HardwareTriggerService : AccessibilityService() {

    private val TAG = "SUFHI_CORE"
    private var volumeSequence = mutableListOf<Int>()
    private var lastVolumeEventTime: Long = 0
    private val SEQUENCE_TIMEOUT_MS = 2000L // 2 seconds

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used, but required to override
    }

    override fun onInterrupt() {
        // Not used, but required to override
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return super.onKeyEvent(event)

        if (event.action == KeyEvent.ACTION_DOWN) {
            val currentTime = System.currentTimeMillis()
            
            // Clear sequence if timed out
            if (currentTime - lastVolumeEventTime > SEQUENCE_TIMEOUT_MS) {
                volumeSequence.clear()
            }
            
            lastVolumeEventTime = currentTime

            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    Log.d(TAG, "HardwareTriggerService: VOLUME_UP intercepted")
                    volumeSequence.add(KeyEvent.KEYCODE_VOLUME_UP)
                    checkSequence()
                    return true // Consume event
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    Log.d(TAG, "HardwareTriggerService: VOLUME_DOWN intercepted")
                    volumeSequence.add(KeyEvent.KEYCODE_VOLUME_DOWN)
                    checkSequence()
                    return true // Consume event
                }
            }
        }
        return super.onKeyEvent(event)
    }

    private fun checkSequence() {
        // Sequence: UP -> DOWN -> UP
        val targetSequence = listOf(
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_UP
        )

        // Only keep the last 3 events
        if (volumeSequence.size > 3) {
            volumeSequence.removeAt(0)
        }

        if (volumeSequence == targetSequence) {
            Log.d(TAG, "HardwareTriggerService: SOS SEQUENCE DETECTED (UP-DOWN-UP)!")
            triggerSosDispatcher("HARDWARE_SEQUENCE")
            volumeSequence.clear()
        }
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "HardwareTriggerService: Dispatching SOS from $source")
        // Trigger SOS logic - To be implemented in Phase 4
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "HardwareTriggerService: Accessibility Service Connected")
    }
}
