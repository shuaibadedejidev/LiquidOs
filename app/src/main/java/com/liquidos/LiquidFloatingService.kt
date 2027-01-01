package com.liquidos

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class LiquidFloatingService : Service() {
    private var windowManager: WindowManager? = null
    private var orb: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            112,
            112,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 420
        }

        val view = TextView(this).apply {
            text = "L"
            textSize = 19f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(190, 30, 38, 58))
                setStroke(3, Color.argb(220, 255, 255, 255))
            }
            elevation = 18f
            setOnClickListener {
                val launchIntent = Intent(this@LiquidFloatingService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(launchIntent)
            }
        }

        var startX = 0
        var startY = 0
        var initialX = 0
        var initialY = 0
        var dragged = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX.toInt()
                    startY = event.rawY.toInt()
                    initialX = params.x
                    initialY = params.y
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX.toInt() - startX
                    val dy = event.rawY.toInt() - startY
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) dragged = true
                    params.x = initialX - dx
                    params.y = initialY + dy
                    windowManager?.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragged) view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    true
                }
                else -> false
            }
        }

        orb = view
        windowManager?.addView(view, params)
    }

    override fun onDestroy() {
        orb?.let { windowManager?.removeView(it) }
        orb = null
        windowManager = null
        super.onDestroy()
    }
}
