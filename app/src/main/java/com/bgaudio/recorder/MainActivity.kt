package com.bgaudio.recorder

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bgaudio.recorder.databinding.ActivityMainBinding
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val credentialManager by lazy { CredentialManager.create(this) }
    private val firebaseAuth: FirebaseAuth? by lazy {
        if (BuildConfig.FIREBASE_CONFIGURED) FirebaseAuth.getInstance() else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("recdio_prefs", Context.MODE_PRIVATE)
        val isNight = prefs.getBoolean("night_mode", true)
        AppCompatDelegate.setDefaultNightMode(
            if (isNight) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        binding.btnNightMode.text = if (isNight) "☀ Day" else "🌙 Night"
        binding.btnNightMode.setOnClickListener {
            val next = !prefs.getBoolean("night_mode", true)
            prefs.edit().putBoolean("night_mode", next).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (next) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
        binding.btnGoogleSignIn.setOnClickListener {
            if (firebaseAuth?.currentUser == null) {
                signInWithGoogle()
            } else {
                signOutFromGoogle()
            }
        }
        updateGoogleAccountUi()

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val openRecorder = { startActivity(Intent(this, RecorderActivity::class.java)) }
        val openAudio = { startActivity(Intent(this, AudioLibraryActivity::class.java)) }
        val openVideo = { startActivity(Intent(this, VideoLibraryActivity::class.java)) }
        val openWeb = { startActivity(Intent(this, WebHubActivity::class.java)) }

        binding.cardRecorder.setOnClickListener { openRecorder() }
        binding.cardAudioPlayer.setOnClickListener { openAudio() }
        binding.cardVideoPlayer.setOnClickListener { openVideo() }
        binding.cardWebHub.setOnClickListener { openWeb() }
        binding.btnStorageCleaner.setOnClickListener {
            startActivity(Intent(this, StorageCleanerActivity::class.java))
        }
        binding.btnFunZone.setOnClickListener {
            startActivity(Intent(this, FunActivity::class.java))
        }
        binding.cardBibleVerses.setOnClickListener {
            startActivity(Intent(this, BibleActivity::class.java))
        }
        binding.cardBibleReading.setOnClickListener {
            startActivity(Intent(this, BibleReadingActivity::class.java))
        }
        binding.cardPdfReader.setOnClickListener {
            startActivity(Intent(this, PdfReaderActivity::class.java))
        }
        binding.cardEnglishYorubaVocabulary.setOnClickListener {
            startActivity(Intent(this, EnglishYorubaDictionaryActivity::class.java))
        }
        binding.cardWorldGeo.setOnClickListener {
            startActivity(Intent(this, WorldGeoActivity::class.java))
        }
        binding.cardEducation.setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }
        binding.cardDiscovery.setOnClickListener {
            startActivity(Intent(this, DiscoveryActivity::class.java))
        }
        binding.cardSpellRight.setOnClickListener {
            startActivity(Intent(this, SpellRightActivity::class.java))
        }
        binding.cardTaskPlanner.setOnClickListener {
            startActivity(Intent(this, TaskPlannerActivity::class.java))
        }
        binding.cardQuotes.setOnClickListener {
            startActivity(Intent(this, QuoteActivity::class.java))
        }

        binding.navAudio.setOnClickListener { openAudio() }
        binding.navVideo.setOnClickListener { openVideo() }
        binding.navWeb.setOnClickListener { openWeb() }
        binding.tvLiveStatusBanner.setOnClickListener { openRecorder() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RecordingService.uiState.collect { state ->
                    if (state.isRecording) {
                        val mins = state.elapsedSeconds / 60
                        val secs = state.elapsedSeconds % 60
                        val time = String.format(Locale.US, "%02d:%02d", mins, secs)
                        binding.tvLiveStatusBanner.visibility = View.VISIBLE
                        binding.tvLiveStatusBanner.text =
                            "● Recording in progress ($time) — Tap to open"
                    } else {
                        binding.tvLiveStatusBanner.visibility = View.GONE
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::binding.isInitialized) updateGoogleAccountUi()
    }

    private fun signInWithGoogle() {
        val auth = firebaseAuth
        if (!BuildConfig.FIREBASE_CONFIGURED || auth == null) {
            binding.tvGoogleAccountStatus.text = "Google sign-in needs Firebase setup."
            return
        }
        binding.btnGoogleSignIn.isEnabled = false
        binding.tvGoogleAccountStatus.text = "Connecting to Google…"
        lifecycleScope.launch {
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .setAutoSelectEnabled(true)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(
                    context = this@MainActivity,
                    request = request
                )
                val credential = result.credential
                if (
                    credential !is CustomCredential ||
                    credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    throw IllegalStateException("Google did not return a valid sign-in credential.")
                }

                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                val authResult = auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
                ).await()
                if (authResult.user == null) {
                    throw IllegalStateException("Firebase did not return a signed-in account.")
                }
                updateGoogleAccountUi()
                val message = if (authResult.additionalUserInfo?.isNewUser == true) {
                    "Your Google account was added to RECDIO."
                } else {
                    "Signed in to RECDIO with Google."
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
            } catch (cancelled: GetCredentialCancellationException) {
                binding.tvGoogleAccountStatus.text = "Google sign-in cancelled."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = error.message ?: "Please check your connection and Firebase setup."
                binding.tvGoogleAccountStatus.text = "Google sign-in failed: $message"
                Toast.makeText(
                    this@MainActivity,
                    "Google sign-in failed: $message",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.btnGoogleSignIn.isEnabled = true
            }
        }
    }

    private fun signOutFromGoogle() {
        val auth = firebaseAuth ?: return
        auth.signOut()
        updateGoogleAccountUi()
        lifecycleScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (error: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Signed out of RECDIO, but device sign-in state could not be cleared: " +
                        (error.message ?: "credential provider error"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun updateGoogleAccountUi() {
        if (!::binding.isInitialized) return
        val auth = firebaseAuth
        if (!BuildConfig.FIREBASE_CONFIGURED || auth == null) {
            binding.tvGoogleAccountStatus.text = "Google sign-in needs Firebase setup"
            binding.btnGoogleSignIn.text = "Google unavailable"
            binding.btnGoogleSignIn.isEnabled = false
            return
        }
        binding.btnGoogleSignIn.isEnabled = true
        val user = auth.currentUser
        if (user == null) {
            binding.tvGoogleAccountStatus.text = "Not signed in"
            binding.btnGoogleSignIn.text = "Continue with Google"
        } else {
            val label = user.displayName ?: user.email ?: "Google account"
            binding.tvGoogleAccountStatus.text = "Signed in as $label"
            binding.btnGoogleSignIn.text = "Sign out"
        }
    }
}
