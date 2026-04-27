package com.sufhi.shield

import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import android.view.MotionEvent
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HoldSafeActivity : AppCompatActivity() {

    private val TAG = "SUFHI_CORE_HOLD"
    private lateinit var statusText: TextView
    private lateinit var holdButton: Button
    private var countDownTimer: CountDownTimer? = null
    private var isTimerRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Dynamic layout to avoid needing XML right now
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        statusText = TextView(this).apply {
            text = "HOLD TO STAY SAFE"
            setTextColor(android.graphics.Color.WHITE)
            textSize = 24f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, 100)
        }
        layout.addView(statusText)

        holdButton = Button(this).apply {
            text = "HOLD"
            textSize = 32f
            setBackgroundColor(android.graphics.Color.DKGRAY)
            setTextColor(android.graphics.Color.WHITE)
        }
        
        val buttonParams = android.widget.LinearLayout.LayoutParams(600, 600)
        layout.addView(holdButton, buttonParams)

        setContentView(layout)

        setupTouchListener()
    }

    private fun setupTouchListener() {
        holdButton.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    Log.d(TAG, "Finger Held. User is safe.")
                    statusText.text = "SAFE - DO NOT LET GO"
                    statusText.setTextColor(android.graphics.Color.GREEN)
                    cancelTimer()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    Log.d(TAG, "Finger Released! Starting 5-second countdown.")
                    statusText.text = "WARNING - SOS IN 5s"
                    statusText.setTextColor(android.graphics.Color.RED)
                    startTimer()
                    true
                }
                else -> false
            }
        }
    }

    private fun startTimer() {
        if (isTimerRunning) return
        
        countDownTimer = object : CountDownTimer(5000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                statusText.text = "WARNING - SOS IN ${seconds}s\nTap anywhere to authenticate"
            }

            override fun onFinish() {
                isTimerRunning = false
                Log.d(TAG, "TIMER EXPIRED - TRIGGERING SOS!")
                statusText.text = "SOS DISPATCHED"
                triggerSosDispatcher("HOLD_SAFE_RELEASED")
            }
        }.start()
        isTimerRunning = true
    }

    private fun cancelTimer() {
        countDownTimer?.cancel()
        isTimerRunning = false
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "Dispatching SOS from $source")
        // Trigger SOS logic in Phase 4
        Toast.makeText(this, "SOS TRIGGERED!", Toast.LENGTH_LONG).show()
    }
}
