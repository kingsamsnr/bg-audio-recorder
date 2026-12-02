package com.bgaudio.recorder

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

object FloatingOverlayController {

    private var overlayView: View? = null
    private var windowManager: WindowManager? = null
    private var collectJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var currentMode: RecordingMode = RecordingMode.INTERNAL_ONLY
    private var autoPauseEnabled: Boolean = false

    fun isShowing(): Boolean = overlayView != null

    @SuppressLint("ClickableViewAccessibility")
    fun show(context: Context, initialMode: RecordingMode, autoPauseOnSilence: Boolean = false) {
        val appContext = context.applicationContext
        if (!Settings.canDrawOverlays(appContext)) return
        autoPauseEnabled = autoPauseOnSilence
        if (overlayView != null) {
            currentMode = initialMode
            updateModeLabel()
            return
        }

        currentMode = initialMode
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val view = LayoutInflater.from(appContext).inflate(R.layout.overlay_floating_recorder, null)
        overlayView = view

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 200
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        val dragListener = View.OnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    wm.updateViewLayout(view, params)
                    true
                }
                else -> false
            }
        }

        view.setOnTouchListener(dragListener)
        view.findViewById<View>(R.id.tvDragHandle).setOnTouchListener(dragListener)

        val signalDot = view.findViewById<View>(R.id.vSignalDot)
        val tvMode = view.findViewById<TextView>(R.id.tvOverlayMode)
        val tvTimer = view.findViewById<TextView>(R.id.tvOverlayTimer)
        val btnMuteMic = view.findViewById<TextView>(R.id.btnOverlayMuteMic)
        val btnPause = view.findViewById<Button>(R.id.btnOverlayPause)
        val btnToggle = view.findViewById<Button>(R.id.btnOverlayToggle)
        val btnClose = view.findViewById<TextView>(R.id.btnOverlayClose)

        tvMode.setOnClickListener {
            if (!RecordingService.uiState.value.isRecording) {
                currentMode = when (currentMode) {
                    RecordingMode.INTERNAL_ONLY -> RecordingMode.BOTH
                    RecordingMode.BOTH -> RecordingMode.MIC_ONLY
                    RecordingMode.MIC_ONLY -> RecordingMode.INTERNAL_ONLY
                }
                updateModeLabel()
            }
        }

        btnMuteMic.setOnClickListener {
            if (RecordingService.uiState.value.isRecording) {
                appContext.startService(Intent(appContext, RecordingService::class.java).apply {
                    action = RecordingService.ACTION_TOGGLE_MIC_MUTE
                })
            }
        }

        btnPause.setOnClickListener {
            val state = RecordingService.uiState.value
            if (!state.isRecording) return@setOnClickListener
            val action = if (state.isPaused) {
                RecordingService.ACTION_RESUME
            } else {
                RecordingService.ACTION_PAUSE
            }
            appContext.startService(Intent(appContext, RecordingService::class.java).apply {
                this.action = action
            })
        }

        btnToggle.setOnClickListener {
            if (RecordingService.uiState.value.isRecording) {
                val stopIntent = Intent(appContext, RecordingService::class.java).apply {
                    action = RecordingService.ACTION_STOP
                }
                appContext.startService(stopIntent)
            } else {
                startFromOverlay(appContext)
            }
        }

        btnClose.setOnClickListener {
            hide()
        }

        wm.addView(view, params)
        updateModeLabel()

        collectJob?.cancel()
        collectJob = scope.launch {
            RecordingService.uiState.collect { state ->
                val mins = state.elapsedSeconds / 60
                val secs = state.elapsedSeconds % 60
                tvTimer.text = String.format(Locale.US, "%02d:%02d", mins, secs)

                val dotDrawable = signalDot.background as? GradientDrawable
                val dotColor = when {
                    !state.isRecording -> Color.parseColor("#757575")
                    state.isPaused || state.isAutoPaused -> Color.parseColor("#FFB300")
                    state.isSignalActive -> Color.parseColor("#4CAF50")
                    else -> Color.parseColor("#EF5350")
                }
                dotDrawable?.setColor(dotColor)

                val showMute = state.isRecording && state.activeMode != RecordingMode.INTERNAL_ONLY
                btnMuteMic.visibility = if (showMute) View.VISIBLE else View.GONE
                btnMuteMic.text = if (state.isMicMuted) "🔇" else "🎙"

                btnPause.visibility = if (state.isRecording) View.VISIBLE else View.GONE
                btnPause.setText(
                    if (state.isPaused) R.string.resume_recording else R.string.pause_recording
                )
                btnToggle.setText(
                    if (state.isRecording) R.string.overlay_stop else R.string.overlay_start
                )
            }
        }
    }

    fun hide() {
        collectJob?.cancel()
        collectJob = null
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        windowManager = null
    }

    private fun updateModeLabel() {
        val tvMode = overlayView?.findViewById<TextView>(R.id.tvOverlayMode) ?: return
        tvMode.text = when (currentMode) {
            RecordingMode.BOTH -> "BOTH"
            RecordingMode.MIC_ONLY -> "MIC"
            RecordingMode.INTERNAL_ONLY -> "INT"
        }
    }

    private fun startFromOverlay(appContext: Context) {
        if (currentMode == RecordingMode.MIC_ONLY) {
            val intent = Intent(appContext, RecordingService::class.java).apply {
                action = RecordingService.ACTION_START
                putExtra(RecordingService.EXTRA_MODE, RecordingMode.MIC_ONLY.name)
                putExtra(RecordingService.EXTRA_AUTO_PAUSE, autoPauseEnabled)
            }
            ContextCompat.startForegroundService(appContext, intent)
        } else {
            Handler(Looper.getMainLooper()).post {
                val promptIntent = Intent(appContext, ProjectionPromptActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(ProjectionPromptActivity.EXTRA_MODE, currentMode.name)
                    putExtra(ProjectionPromptActivity.EXTRA_AUTO_PAUSE, autoPauseEnabled)
                }
                appContext.startActivity(promptIntent)
            }
        }
    }
}
