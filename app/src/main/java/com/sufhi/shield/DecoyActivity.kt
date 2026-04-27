package com.sufhi.shield

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DecoyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(android.graphics.Color.WHITE)
        }

        // Looks like a basic blank notes app or calculator
        val decoyText = TextView(this).apply {
            text = "Calculator\n0"
            textSize = 48f
            setTextColor(android.graphics.Color.BLACK)
        }
        layout.addView(decoyText)

        setContentView(layout)
    }
}
