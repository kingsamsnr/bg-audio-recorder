package com.bgaudio.recorder

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.bgaudio.recorder.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: RecordingsAdapter

    private var pendingModeAfterPermissions: RecordingMode? = null
    private var lastCompletedVersion = -1

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val mode = pendingModeAfterPermissions ?: return@registerForActivityResult
        pendingModeAfterPermissions = null

        val needsMic = mode == RecordingMode.MIC_ONLY || mode == RecordingMode.BOTH
        val micGranted = !needsMic ||
            results[Manifest.permission.RECORD_AUDIO] == true ||
            hasPermission(Manifest.permission.RECORD_AUDIO)

        if (!micGranted) {
            showError(getString(R.string.err_mic_permission))
            return@registerForActivityResult
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = results[Manifest.permission.POST_NOTIFICATIONS] == true ||
                hasPermission(Manifest.permission.POST_NOTIFICATIONS)
            if (!notifGranted) {
                showError(getString(R.string.err_notification_permission))
                return@registerForActivityResult
            }
        }

        proceedAfterPermissions(mode)
    }

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val mode = selectedMode()
        if (result.resultCode == RESULT_OK && result.data != null) {
            startRecordingService(mode, result.resultCode, result.data)
        } else {
            showError(getString(R.string.err_projection_denied))
        }
    }

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(this)) {
            FloatingOverlayController.show(this, selectedMode(), binding.switchAutoPause.isChecked)
            moveTaskToBack(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isNight

        val basePadding = resources.displayMetrics.density.let { (20 * it).toInt() }
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }

        binding.switchInternal.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked && !binding.switchMic.isChecked) {
                binding.switchMic.isChecked = true
            }
        }
        binding.switchMic.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked && !binding.switchInternal.isChecked) {
                binding.switchInternal.isChecked = true
            }
        }

        adapter = RecordingsAdapter(
            onPlay = { item -> openRecording(item) },
            onShare = { item -> shareRecording(item) },
            onRename = { item -> promptRenameRecording(item) },
            onDelete = { item -> promptDeleteRecording(item) }
        )
        binding.rvRecordings.layoutManager = LinearLayoutManager(this)
        binding.rvRecordings.adapter = adapter

        binding.btnRecordToggle.setOnClickListener {
            if (RecordingService.uiState.value.isRecording) {
                stopRecordingService()
            } else {
                beginStartFlow(selectedMode())
            }
        }

        binding.btnPauseResume.setOnClickListener {
            val state = RecordingService.uiState.value
            if (!state.isRecording) return@setOnClickListener
            val action = if (state.isPaused) {
                RecordingService.ACTION_RESUME
            } else {
                RecordingService.ACTION_PAUSE
            }
            startService(Intent(this, RecordingService::class.java).apply { this.action = action })
        }

        binding.btnFloatOverApps.setOnClickListener {
            launchFloatingOverlay()
        }

        binding.btnOpenLibrary.setOnClickListener {
            startActivity(Intent(this, AudioLibraryActivity::class.java))
        }

        binding.btnOpenWebHub.setOnClickListener {
            startActivity(Intent(this, WebHubActivity::class.java))
        }

        observeServiceState()
        refreshRecordingsList()
    }

    override fun onResume() {
        super.onResume()
        refreshRecordingsList()
    }

    private fun observeServiceState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RecordingService.uiState.collect { state ->
                    updateUiForState(state)
                }
            }
        }
    }

    private fun updateUiForState(state: RecordingUiState) {
        binding.btnRecordToggle.setText(
            if (state.isRecording) R.string.stop_recording else R.string.start_recording
        )
        binding.btnPauseResume.visibility = if (state.isRecording) View.VISIBLE else View.GONE
        binding.btnPauseResume.setText(
            if (state.isPaused) R.string.resume_recording else R.string.pause_recording
        )
        setModeChipsEnabled(!state.isRecording)

        val mins = state.elapsedSeconds / 60
        val secs = state.elapsedSeconds % 60
        binding.tvTimer.text = String.format(Locale.US, "%02d:%02d", mins, secs)

        if (!state.errorMessage.isNullOrBlank()) {
            showError(state.errorMessage)
        }

        if (lastCompletedVersion != state.completedVersion) {
            lastCompletedVersion = state.completedVersion
            refreshRecordingsList()
        }
    }

    private fun setModeChipsEnabled(enabled: Boolean) {
        binding.switchInternal.isEnabled = enabled
        binding.switchMic.isEnabled = enabled
        binding.switchAutoPause.isEnabled = enabled
    }

    private fun selectedMode(): RecordingMode {
        val useInternal = binding.switchInternal.isChecked
        val useMic = binding.switchMic.isChecked
        return when {
            useInternal && useMic -> RecordingMode.BOTH
            useInternal -> RecordingMode.INTERNAL_ONLY
            else -> RecordingMode.MIC_ONLY
        }
    }

    private fun beginStartFlow(mode: RecordingMode) {
        clearError()
        val missing = mutableListOf<String>()

        if ((mode == RecordingMode.MIC_ONLY || mode == RecordingMode.BOTH) &&
            !hasPermission(Manifest.permission.RECORD_AUDIO)
        ) {
            missing.add(Manifest.permission.RECORD_AUDIO)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (missing.isNotEmpty()) {
            pendingModeAfterPermissions = mode
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            proceedAfterPermissions(mode)
        }
    }

    private fun proceedAfterPermissions(mode: RecordingMode) {
        if (mode == RecordingMode.INTERNAL_ONLY || mode == RecordingMode.BOTH) {
            val projectionManager =
                getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projectionLauncher.launch(projectionManager.createScreenCaptureIntent())
        } else {
            startRecordingService(mode, RESULT_CANCELED, null)
        }
    }

    private fun startRecordingService(mode: RecordingMode, resultCode: Int, data: Intent?) {
        val intent = Intent(this, RecordingService::class.java).apply {
            action = RecordingService.ACTION_START
            putExtra(RecordingService.EXTRA_MODE, mode.name)
            putExtra(RecordingService.EXTRA_AUTO_PAUSE, binding.switchAutoPause.isChecked)
            putExtra(RecordingService.EXTRA_RESULT_CODE, resultCode)
            if (data != null) {
                putExtra(RecordingService.EXTRA_DATA_INTENT, data)
            }
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopRecordingService() {
        val intent = Intent(this, RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP
        }
        startService(intent)
    }

    private fun refreshRecordingsList() {
        lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                MediaStoreAudioHelper.querySavedRecordings(applicationContext)
            }
            adapter.submitList(items)
            binding.tvEmptyList.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun openRecording(item: RecordingItem) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_AUDIO_URI, item.uri.toString())
            putExtra(PlayerActivity.EXTRA_AUDIO_NAME, item.displayName)
        }
        startActivity(intent)
    }

    private fun shareRecording(item: RecordingItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)))
    }

    private fun promptRenameRecording(item: RecordingItem) {
        val input = EditText(this).apply {
            setText(item.displayName.removeSuffix(".m4a"))
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.rename_title)
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val newName = input.text.toString()
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        MediaStoreAudioHelper.renameRecording(applicationContext, item.uri, newName)
                    }
                    if (ok) refreshRecordingsList()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun promptDeleteRecording(item: RecordingItem) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_confirm, item.displayName))
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        MediaStoreAudioHelper.deleteRecording(applicationContext, item.uri)
                    }
                    if (ok) refreshRecordingsList()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun showError(message: String) {
        binding.tvStatusError.text = message
        binding.tvStatusError.visibility = View.VISIBLE
        RecordingService.clearError()
    }

    private fun launchFloatingOverlay() {
        val mode = selectedMode()
        if ((mode == RecordingMode.MIC_ONLY || mode == RecordingMode.BOTH) &&
            !hasPermission(Manifest.permission.RECORD_AUDIO)
        ) {
            beginStartFlow(mode)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            beginStartFlow(mode)
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, R.string.overlay_permission_prompt, Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        } else {
            FloatingOverlayController.show(this, mode, binding.switchAutoPause.isChecked)
            moveTaskToBack(true)
        }
    }

    private fun clearError() {
        binding.tvStatusError.text = ""
        binding.tvStatusError.visibility = View.GONE
        RecordingService.clearError()
    }
}
