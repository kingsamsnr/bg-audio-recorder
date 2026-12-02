package com.bgaudio.recorder

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class ProjectionPromptActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_AUTO_PAUSE = "extra_auto_pause"
    }

    private var requestedMode: RecordingMode = RecordingMode.BOTH
    private var autoPauseOnSilence: Boolean = false

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val intent = Intent(this, RecordingService::class.java).apply {
                action = RecordingService.ACTION_START
                putExtra(RecordingService.EXTRA_MODE, requestedMode.name)
                putExtra(RecordingService.EXTRA_AUTO_PAUSE, autoPauseOnSilence)
                putExtra(RecordingService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(RecordingService.EXTRA_DATA_INTENT, result.data)
            }
            ContextCompat.startForegroundService(this, intent)
        } else {
            Toast.makeText(this, R.string.err_projection_denied, Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val modeName = intent.getStringExtra(EXTRA_MODE) ?: RecordingMode.BOTH.name
        requestedMode = runCatching { RecordingMode.valueOf(modeName) }.getOrDefault(RecordingMode.BOTH)
        autoPauseOnSilence = intent.getBooleanExtra(EXTRA_AUTO_PAUSE, false)

        val projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }
}
