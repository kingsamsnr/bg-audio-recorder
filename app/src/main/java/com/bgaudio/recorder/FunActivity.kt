package com.bgaudio.recorder

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityFunBinding

class FunActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFunBinding

    private val quizzes = FunContentBank.quizzes.shuffled()
    private val riddles = FunContentBank.riddles.shuffled()
    private val facts = FunContentBank.facts.shuffled()

    private var quizIdx = 0
    private var quizScore = 0
    private var quizStreak = 0

    private var riddleIdx = 0
    private var factIdx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFunBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePadding = (14 * resources.displayMetrics.density).toInt()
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

        binding.cardNaijaDriver.setOnClickListener { openGame(0) }
        binding.cardBrickBreaker.setOnClickListener { openGame(1) }
        binding.cardSnake.setOnClickListener { openGame(2) }
        binding.cardQuiz.setOnClickListener { openGame(3) }
        binding.cardRiddles.setOnClickListener { openGame(4) }
        binding.cardFacts.setOnClickListener { openGame(5) }
        binding.btnBackToGames.setOnClickListener { showMenu() }

        val optButtons = listOf(binding.btnOpt0, binding.btnOpt1, binding.btnOpt2, binding.btnOpt3)
        optButtons.forEachIndexed { idx, btn ->
            btn.setOnClickListener { answerQuiz(idx) }
        }

        binding.btnRiddleHint.setOnClickListener {
            binding.tvRiddleHint.visibility = View.VISIBLE
        }
        binding.btnRiddleReveal.setOnClickListener {
            binding.tvRiddleAnswer.visibility = View.VISIBLE
        }
        binding.btnRiddleNext.setOnClickListener {
            riddleIdx++
            loadRiddle()
        }

        binding.btnFactNext.setOnClickListener {
            factIdx++
            loadFact()
        }
        binding.btnFactShare.setOnClickListener {
            val fact = facts[factIdx % facts.size]
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Do You Know? $fact\n— via RECDIO APP")
            }, getString(R.string.action_share)))
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.activeGameContainer.visibility == View.VISIBLE) {
                    showMenu()
                } else {
                    finish()
                }
            }
        })

        loadQuiz()
        loadRiddle()
        loadFact()
        showMenu()
    }

    override fun onSupportNavigateUp(): Boolean {
        if (binding.activeGameContainer.visibility == View.VISIBLE) {
            showMenu()
        } else {
            finish()
        }
        return true
    }

    private fun showMenu() {
        binding.funMenuContainer.visibility = View.VISIBLE
        binding.activeGameContainer.visibility = View.GONE
        binding.naijaDriverView.visibility = View.GONE
        binding.brickBreakerView.visibility = View.GONE
        binding.snakeGameView.visibility = View.GONE
        binding.quizContainer.visibility = View.GONE
        binding.riddlesContainer.visibility = View.GONE
        binding.factsContainer.visibility = View.GONE
    }

    private fun openGame(mode: Int) {
        binding.funMenuContainer.visibility = View.GONE
        binding.activeGameContainer.visibility = View.VISIBLE
        binding.naijaDriverView.visibility = if (mode == 0) View.VISIBLE else View.GONE
        binding.brickBreakerView.visibility = if (mode == 1) View.VISIBLE else View.GONE
        binding.snakeGameView.visibility = if (mode == 2) View.VISIBLE else View.GONE
        binding.quizContainer.visibility = if (mode == 3) View.VISIBLE else View.GONE
        binding.riddlesContainer.visibility = if (mode == 4) View.VISIBLE else View.GONE
        binding.factsContainer.visibility = if (mode == 5) View.VISIBLE else View.GONE
    }

    private fun loadQuiz() {
        val pos = (quizIdx % quizzes.size) + 1
        val q = quizzes[quizIdx % quizzes.size]
        binding.tvQuizStats.text = "Q $pos/${quizzes.size}  •  Score: $quizScore  •  Streak: $quizStreak"
        binding.tvQuizQuestion.text = q.question
        binding.btnOpt0.text = q.options[0]
        binding.btnOpt1.text = q.options[1]
        binding.btnOpt2.text = q.options[2]
        binding.btnOpt3.text = q.options[3]
    }

    private fun answerQuiz(chosen: Int) {
        val q = quizzes[quizIdx % quizzes.size]
        if (chosen == q.correctIndex) {
            quizScore += 10
            quizStreak++
            binding.tvQuizFeedback.text = "Correct! +10 pts"
        } else {
            quizStreak = 0
            binding.tvQuizFeedback.text = "Wrong! Answer: ${q.options[q.correctIndex]}"
        }
        quizIdx++
        loadQuiz()
    }

    private fun loadRiddle() {
        val pos = (riddleIdx % riddles.size) + 1
        val r = riddles[riddleIdx % riddles.size]
        binding.tvRiddleCounter.text = "Riddle $pos / ${riddles.size}"
        binding.tvRiddleText.text = r.riddle
        binding.tvRiddleHint.text = "Hint: ${r.hint}"
        binding.tvRiddleAnswer.text = "Answer: ${r.answer}"
        binding.tvRiddleHint.visibility = View.GONE
        binding.tvRiddleAnswer.visibility = View.GONE
    }

    private fun loadFact() {
        val pos = (factIdx % facts.size) + 1
        val f = facts[factIdx % facts.size]
        binding.tvFactCounter.text = "💡 Do You Know? #$pos / ${facts.size}"
        binding.tvFactText.text = f
    }
}
