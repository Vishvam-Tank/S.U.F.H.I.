package com.sufhi.shield

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

class StealthOverlayManager(private val context: Context) {

    private val TAG = "SUFHI_CORE_OVERLAY"
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    
    private var strokeCount = 0
    private var lastStrokeTime = 0L
    private val SOS_STROKE_TIMEOUT = 3000L // 3 seconds to complete S-O-S

    fun showOverlay() {
        if (!PermissionManager.canDrawOverlays(context)) {
            Log.e(TAG, "Cannot draw overlay. Permission denied.")
            return
        }

        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        overlayView = View(context).apply {
            setBackgroundColor(Color.parseColor("#E6000000")) // Deep translucent black
            
            setOnTouchListener { _, event ->
                handleTouch(event)
                true
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) 
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY 
            else 
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or 
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.TOP or Gravity.START

        try {
            windowManager?.addView(overlayView, layoutParams)
            Log.d(TAG, "Stealth Overlay Active")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add overlay", e)
        }
    }

    private fun handleTouch(event: MotionEvent) {
        val currentTime = System.currentTimeMillis()
        
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (currentTime - lastStrokeTime > SOS_STROKE_TIMEOUT) {
                strokeCount = 0
            }
            strokeCount++
            lastStrokeTime = currentTime
            
            Log.d(TAG, "Overlay Touch detected. Stroke count: $strokeCount")
            
            // Basic detection: 3 strokes (S-O-S approximation for now)
            if (strokeCount >= 3) {
                Log.d(TAG, "STEALTH SOS GESTURE DETECTED!")
                triggerSosDispatcher("STEALTH_OVERLAY_SOS")
                strokeCount = 0
                hideOverlay()
            }
        }
    }

    fun hideOverlay() {
        try {
            if (overlayView != null) {
                windowManager?.removeView(overlayView)
                overlayView = null
                Log.d(TAG, "Stealth Overlay Removed")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove overlay", e)
        }
    }

    private fun triggerSosDispatcher(source: String) {
        Log.d(TAG, "Dispatching SOS from $source")
        // Trigger SOS logic in Phase 4
    }
}
