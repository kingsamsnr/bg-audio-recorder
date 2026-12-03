package com.bgaudio.recorder

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityFunBinding

class FunActivity : AppCompatActivity() {

    private data class QuizItem(
        val question: String,
        val options: List<String>,
        val correctIndex: Int
    )

    private lateinit var binding: ActivityFunBinding
    private val questions = listOf(
        QuizItem("I speak without a mouth and hear without ears. I have nobody, but I come alive with wind. What am I?", listOf("Shadow", "Echo", "Cloud", "Whisper"), 1),
        QuizItem("The more of this there is, the less you see. What is it?", listOf("Fog", "Darkness", "Smoke", "Glass"), 1),
        QuizItem("What has keys that open no locks, space but no room, and allows you to enter but not go inside?", listOf("Piano", "Keyboard", "Map", "Book"), 1),
        QuizItem("Which planet is known as the Red Planet?", listOf("Venus", "Jupiter", "Mars", "Saturn"), 2),
        QuizItem("What gets wetter the more it dries?", listOf("Sponge", "Towel", "Sun", "Rain"), 1),
        QuizItem("I have cities, but no houses; mountains, but no trees; and water, but no fish. What am I?", listOf("Globe", "Map", "Desert", "Painting"), 1),
        QuizItem("What can travel around the world while staying in a corner?", listOf("Airplane", "Stamp", "Shadow", "Signal"), 1),
        QuizItem("Which ocean is the largest on Earth?", listOf("Atlantic", "Indian", "Pacific", "Arctic"), 2),
        QuizItem("What has hands but cannot clap?", listOf("Clock", "Robot", "Statue", "Tree"), 0),
        QuizItem("If you drop a yellow hat in the Red Sea, what does it become?", listOf("Red", "Purple", "Wet", "Lost"), 2),
        QuizItem("What has a neck without a head?", listOf("Guitar", "Bottle", "Shirt", "All of these"), 3),
        QuizItem("Which gas do plants absorb from the atmosphere?", listOf("Oxygen", "Nitrogen", "Carbon Dioxide", "Helium"), 2)
    ).shuffled()

    private var quizIdx = 0
    private var quizScore = 0
    private var quizStreak = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFunBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePadding = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.funRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.fun_title)

        binding.btnGameNaija.setOnClickListener { showMode(0) }
        binding.btnGameJumper.setOnClickListener { showMode(1) }
        binding.btnGameQuiz.setOnClickListener { showMode(2) }

        val optButtons = listOf(binding.btnOpt0, binding.btnOpt1, binding.btnOpt2, binding.btnOpt3)
        optButtons.forEachIndexed { idx, btn ->
            btn.setOnClickListener { answerQuiz(idx) }
        }

        loadQuestion()
        showMode(0)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun showMode(mode: Int) {
        binding.naijaDriverView.visibility = if (mode == 0) View.VISIBLE else View.GONE
        binding.superJumperView.visibility = if (mode == 1) View.VISIBLE else View.GONE
        binding.quizContainer.visibility = if (mode == 2) View.VISIBLE else View.GONE
        if (mode == 0) binding.naijaDriverView.invalidate()
        if (mode == 1) binding.superJumperView.invalidate()
    }

    private fun loadQuestion() {
        val q = questions[quizIdx % questions.size]
        binding.tvQuizStats.text = "Score: $quizScore  •  Streak: $quizStreak"
        binding.tvQuizQuestion.text = q.question
        binding.btnOpt0.text = q.options[0]
        binding.btnOpt1.text = q.options[1]
        binding.btnOpt2.text = q.options[2]
        binding.btnOpt3.text = q.options[3]
    }

    private fun answerQuiz(chosen: Int) {
        val q = questions[quizIdx % questions.size]
        if (chosen == q.correctIndex) {
            quizScore += 10
            quizStreak++
            binding.tvQuizFeedback.text = "Correct! +10 pts"
        } else {
            quizStreak = 0
            binding.tvQuizFeedback.text = "Oops! Answer: ${q.options[q.correctIndex]}"
        }
        quizIdx++
        loadQuestion()
    }
}
