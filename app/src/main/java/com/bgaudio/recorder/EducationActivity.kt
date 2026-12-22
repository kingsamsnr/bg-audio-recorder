package com.bgaudio.recorder

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityEducationBinding

class EducationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEducationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEducationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val basePadding = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.educationRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Education"

        binding.cardEducationWordBuilder.setOnClickListener {
            openLearningMode(FunActivity.MODE_WORD_BUILDER)
        }
        binding.cardEducationTrivia.setOnClickListener { openLearningMode(FunActivity.MODE_TRIVIA) }
        binding.cardEducationRiddles.setOnClickListener { openLearningMode(FunActivity.MODE_RIDDLES) }
        binding.cardEducationFacts.setOnClickListener { openLearningMode(FunActivity.MODE_FACTS) }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun openLearningMode(mode: Int) {
        startActivity(
            Intent(this, FunActivity::class.java)
                .putExtra(FunActivity.EXTRA_INITIAL_MODE, mode)
                .putExtra(FunActivity.EXTRA_FROM_EDUCATION, true)
        )
    }
}
