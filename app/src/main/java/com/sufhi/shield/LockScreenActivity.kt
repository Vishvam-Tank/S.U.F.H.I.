package com.sufhi.shield

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LockScreenActivity : AppCompatActivity() {

    private val TAG = "SUFHI_CORE_LOCK"
    private val MASTER_PIN = "1234"
    private val DURESS_PIN = "9999"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(50, 50, 50, 50)
        }

        val pinInput = EditText(this).apply {
            hint = "Enter PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            textSize = 24f
            gravity = android.view.Gravity.CENTER
        }
        layout.addView(pinInput)

        val unlockButton = Button(this).apply {
            text = "Unlock"
            setOnClickListener {
                val entered = pinInput.text.toString()
                when (entered) {
                    MASTER_PIN -> {
                        Log.d(TAG, "Master PIN entered. Unlocking settings.")
                        startActivity(Intent(this@LockScreenActivity, MainActivity::class.java))
                        finish()
                    }
                    DURESS_PIN -> {
                        Log.d(TAG, "DURESS PIN ENTERED! Launching decoy and dispatching SOS.")
                        triggerSosDispatcher("DURESS_PIN")
                        startActivity(Intent(this@LockScreenActivity, DecoyActivity::class.java))
                        finish()
                    }
                    else -> {
                        Toast.makeText(this@LockScreenActivity, "Invalid PIN", Toast.LENGTH_SHORT).show()
                        pinInput.text.clear()
                    }
                }
            }
        }
        layout.addView(unlockButton)

        setContentView(layout)
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "Dispatching SOS from $source")
        // Phase 4
    }
}
