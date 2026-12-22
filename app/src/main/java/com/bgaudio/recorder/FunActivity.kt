package com.bgaudio.recorder

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityFunBinding

class FunActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_INITIAL_MODE = "extra_initial_mode"
        const val EXTRA_FROM_EDUCATION = "extra_from_education"
        const val MODE_TRIVIA = 3
        const val MODE_RIDDLES = 4
        const val MODE_FACTS = 5
        const val MODE_WORD_BUILDER = 6
    }

    private lateinit var binding: ActivityFunBinding
    private val launchedFromEducation: Boolean
        get() = intent.getBooleanExtra(EXTRA_FROM_EDUCATION, false)

    private val quizzes by lazy {
        TriviaQuestionBank.load(this, FunContentBank.quizzes).shuffled()
    }
    private val riddles = FunContentBank.riddles.shuffled()
    private val facts by lazy {
        DidYouKnowBank.load(this, FunContentBank.facts).shuffled()
    }

    private var quizIdx = 0
    private var quizScore = 0
    private var quizStreak = 0
    private var riddleIdx = 0
    private var factIdx = 0

    private var wordLevelIdx = 0
    private var wordIdx = 0

    private var bibleCatIdx = 0
    private var bibleVerseIdx = 0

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
        supportActionBar?.title =
            if (launchedFromEducation) "Education" else getString(R.string.fun_title)

        binding.cardNaijaDriver.setOnClickListener { openMode(0) }
        binding.cardBrickBreaker.setOnClickListener { openMode(1) }
        binding.cardNeonAdventure.setOnClickListener { openMode(2) }
        binding.cardBuildingBlocks.setOnClickListener { openMode(7) }
        binding.btnBackToGames.text =
            if (launchedFromEducation) "← Education Menu" else "← All Games"
        binding.btnBackToGames.setOnClickListener {
            if (launchedFromEducation) finish() else showMenu()
        }

        // Building Blocks (drag left/right on board; ▲ Shape & ▼ Drop buttons)
        binding.btnBlockRotate.setOnClickListener { binding.buildingBlocksView.rotateShape() }
        binding.btnBlockDrop.setOnClickListener { binding.buildingBlocksView.dropDown() }

        val optButtons = listOf(binding.btnOpt0, binding.btnOpt1, binding.btnOpt2, binding.btnOpt3)
        optButtons.forEachIndexed { idx, btn ->
            btn.setOnClickListener { answerQuiz(idx) }
        }

        binding.btnRiddleHint.setOnClickListener { binding.tvRiddleHint.visibility = View.VISIBLE }
        binding.btnRiddleReveal.setOnClickListener { binding.tvRiddleAnswer.visibility = View.VISIBLE }
        binding.btnRiddleNext.setOnClickListener { riddleIdx++; loadRiddle() }

        binding.btnFactNext.setOnClickListener { factIdx++; loadFact() }
        binding.btnFactShare.setOnClickListener {
            val fact = facts[factIdx % facts.size]
            shareText("Do You Know? $fact\n— via RECDIO APP")
        }

        // Word Builder
        binding.btnWordBeginner.setOnClickListener { wordLevelIdx = 0; wordIdx = 0; loadWord() }
        binding.btnWordMid.setOnClickListener { wordLevelIdx = 1; wordIdx = 0; loadWord() }
        binding.btnWordAdv.setOnClickListener { wordLevelIdx = 2; wordIdx = 0; loadWord() }
        binding.btnWordLongest.setOnClickListener { wordLevelIdx = 3; wordIdx = 0; loadWord() }
        binding.btnWordPrev.setOnClickListener {
            val list = WordBuilderBank.levels[wordLevelIdx].second
            wordIdx = if (wordIdx > 0) wordIdx - 1 else list.lastIndex
            loadWord()
        }
        binding.btnWordNext.setOnClickListener {
            val list = WordBuilderBank.levels[wordLevelIdx].second
            wordIdx = (wordIdx + 1) % list.size
            loadWord()
        }
        binding.btnWordGames.setOnClickListener { showWordGamesMenu() }
        binding.tvWordLevelInfo.setOnClickListener { pickWordFromLevel() }

        // Bible Verses (also available as a dedicated Home Menu!)
        binding.btnBibleCategory.setOnClickListener { pickBibleCategory() }
        binding.btnBibleNext.setOnClickListener {
            val verses = BibleVersesBank.topics[bibleCatIdx].verses
            bibleVerseIdx = (bibleVerseIdx + 1) % verses.size
            loadBibleVerse()
        }
        binding.btnBibleShare.setOnClickListener {
            val v = BibleVersesBank.topics[bibleCatIdx].verses[bibleVerseIdx]
            shareText("${v.reference}: \"${v.text}\"\n— via RECDIO APP")
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.activeGameContainer.visibility == View.VISIBLE) {
                    if (launchedFromEducation) finish() else showMenu()
                } else {
                    finish()
                }
            }
        })

        loadQuiz()
        loadRiddle()
        loadFact()
        loadWord()
        loadBibleVerse()

        val initialMode = intent.getIntExtra(EXTRA_INITIAL_MODE, -1)
        if (initialMode >= 0) {
            openMode(initialMode)
        } else {
            showMenu()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        if (binding.activeGameContainer.visibility == View.VISIBLE) {
            if (launchedFromEducation) finish() else showMenu()
        } else {
            finish()
        }
        return true
    }

    private fun showMenu() {
        binding.funMenuContainer.visibility = View.VISIBLE
        binding.activeGameContainer.visibility = View.GONE
        hideAllModes()
    }

    private fun hideAllModes() {
        binding.naijaDriverView.visibility = View.GONE
        binding.brickBreakerView.visibility = View.GONE
        binding.platformerGameView.visibility = View.GONE
        binding.quizContainer.visibility = View.GONE
        binding.riddlesContainer.visibility = View.GONE
        binding.factsContainer.visibility = View.GONE
        binding.wordBuilderContainer.visibility = View.GONE
        binding.buildingBlocksContainer.visibility = View.GONE
        binding.bibleContainer.visibility = View.GONE
    }

    private fun openMode(mode: Int) {
        binding.funMenuContainer.visibility = View.GONE
        binding.activeGameContainer.visibility = View.VISIBLE
        hideAllModes()
        when (mode) {
            0 -> binding.naijaDriverView.visibility = View.VISIBLE
            1 -> binding.brickBreakerView.visibility = View.VISIBLE
            2 -> binding.platformerGameView.visibility = View.VISIBLE
            3 -> binding.quizContainer.visibility = View.VISIBLE
            4 -> binding.riddlesContainer.visibility = View.VISIBLE
            5 -> binding.factsContainer.visibility = View.VISIBLE
            6 -> binding.wordBuilderContainer.visibility = View.VISIBLE
            7 -> binding.buildingBlocksContainer.visibility = View.VISIBLE
            8 -> binding.bibleContainer.visibility = View.VISIBLE
        }
    }

    private var quizLocked = false

    private fun loadQuiz() {
        quizLocked = false
        val pos = (quizIdx % quizzes.size) + 1
        val q = quizzes[quizIdx % quizzes.size]
        binding.tvQuizStats.text = "Q $pos/${quizzes.size}  •  Score: $quizScore  •  Streak: $quizStreak"
        binding.tvQuizQuestion.text = q.question
        val opts = listOf(binding.btnOpt0, binding.btnOpt1, binding.btnOpt2, binding.btnOpt3)
        val defaultTint = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#1E3A8A"))
        opts.forEachIndexed { idx, btn ->
            btn.text = q.options[idx]
            btn.backgroundTintList = defaultTint
            btn.isEnabled = true
        }
    }

    private fun answerQuiz(chosen: Int) {
        if (quizLocked) return
        quizLocked = true
        val q = quizzes[quizIdx % quizzes.size]
        val opts = listOf(binding.btnOpt0, binding.btnOpt1, binding.btnOpt2, binding.btnOpt3)
        opts.forEach { it.isEnabled = false }

        val greenTint = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#2E7D32"))
        val redTint = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#C62828"))

        if (chosen == q.correctIndex) {
            quizScore += 10
            quizStreak++
            opts[chosen].backgroundTintList = greenTint
            binding.tvQuizFeedback.text = "✅ Correct! +10 pts"
        } else {
            quizStreak = 0
            opts[chosen].backgroundTintList = redTint
            opts[q.correctIndex].backgroundTintList = greenTint
            binding.tvQuizFeedback.text = "❌ Wrong! Correct Answer: ${q.options[q.correctIndex]}"
        }

        binding.tvQuizFeedback.postDelayed({
            if (!isFinishing && !isDestroyed) {
                quizIdx++
                binding.tvQuizFeedback.text = ""
                loadQuiz()
            }
        }, 1400L)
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

    private fun loadWord() {
        val (levelName, list) = WordBuilderBank.levels[wordLevelIdx]
        val entry = list[wordIdx % list.size]
        val (meaningsText, examplesText) = WordBuilderBank.formatMeaningsAndExamples(entry)
        binding.tvWordLevelInfo.text = "$levelName  •  Word ${(wordIdx % list.size) + 1}/${list.size}  ▼"
        binding.tvWordTitle.text = entry.word
        binding.tvWordMeaning.text = meaningsText
        binding.tvWordExample.text = examplesText
    }

    private fun pickWordFromLevel() {
        val (levelName, list) = WordBuilderBank.levels[wordLevelIdx]
        val names = list.mapIndexed { i, e -> "${i + 1}. ${e.word}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("$levelName (${list.size} words)")
            .setSingleChoiceItems(names, wordIdx % list.size) { dialog, which ->
                wordIdx = which
                loadWord()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showWordGamesMenu() {
        val games = arrayOf(
            "🎯 Word Quiz (Match the Meaning)",
            "🐝 Spell It! (Pick the Right Spelling)",
            "🔀 Word Scramble (Unscramble the Word)"
        )
        AlertDialog.Builder(this)
            .setTitle("Merriam-Webster Style Word Games")
            .setItems(games) { _, which ->
                when (which) {
                    0 -> playVocabQuiz(score = 0, streak = 0)
                    1 -> playSpellIt(score = 0, streak = 0)
                    2 -> playWordScramble(score = 0)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun playVocabQuiz(score: Int, streak: Int) {
        val pool = WordBuilderBank.allPlayableWords
        val target = pool.random()
        val distractors = pool.filter { it.word != target.word }.shuffled().take(3)
        val options = (listOf(target) + distractors).shuffled()
        val labels = options.map { it.meaning.substringBefore(";") }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("🎯 Word Quiz • Score: $score (Streak: $streak)\n\nWhat does \"${target.word}\" mean?")
            .setItems(labels) { _, which ->
                val picked = options[which]
                if (picked.word == target.word) {
                    Toast.makeText(this, "✅ Correct! ${target.word}", Toast.LENGTH_SHORT).show()
                    playVocabQuiz(score + 10, streak + 1)
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("❌ Not quite!")
                        .setMessage("${target.word} means:\n${target.meaning}\n\nExample: ${target.example}")
                        .setPositiveButton("Next Word →") { _, _ -> playVocabQuiz(score, 0) }
                        .setNegativeButton("Exit", null)
                        .show()
                }
            }
            .setNegativeButton("Back", null)
            .show()
    }

    private fun playSpellIt(score: Int, streak: Int) {
        val pool = WordBuilderBank.allPlayableWords.filter { it.word.length >= 6 }
        val target = pool.random()
        val correct = target.word
        val fake1 = correct.replaceFirstChar { it }.let {
            if (it.length > 3) it.substring(0, 2) + it[3] + it[2] + it.substring(4) else it + "e"
        }
        val fake2 = if (correct.contains("e")) correct.replaceFirst("e", "a") else correct + "s"
        val fake3 = if (correct.contains("i")) correct.replaceFirst("i", "e") else correct.dropLast(1) + "a"
        val options = listOf(correct, fake1, fake2, fake3).distinct().shuffled().toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("🐝 Spell It! • Score: $score (Streak: $streak)\n\nClue: ${target.meaning.substringBefore(";")}")
            .setItems(options) { _, which ->
                if (options[which] == correct) {
                    Toast.makeText(this, "✅ Spelled it! $correct", Toast.LENGTH_SHORT).show()
                    playSpellIt(score + 10, streak + 1)
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("❌ Misspelled!")
                        .setMessage("Correct spelling: $correct\n\nExample: ${target.example}")
                        .setPositiveButton("Next Word →") { _, _ -> playSpellIt(score, 0) }
                        .setNegativeButton("Exit", null)
                        .show()
                }
            }
            .setNegativeButton("Back", null)
            .show()
    }

    private fun playWordScramble(score: Int) {
        val pool = WordBuilderBank.allPlayableWords.filter { it.word.length in 4..9 }
        val target = pool.random()
        val scrambled = target.word.uppercase().toCharArray().apply { shuffle() }.concatToString()
        val input = android.widget.EditText(this).apply {
            hint = "Type the unscrambled word..."
            isSingleLine = true
        }
        AlertDialog.Builder(this)
            .setTitle("🔀 Word Scramble • Score: $score")
            .setMessage("Letters: $scrambled\n\nHint: ${target.meaning.substringBefore(";")}")
            .setView(input)
            .setPositiveButton("Check") { _, _ ->
                val guess = input.text.toString().trim()
                if (guess.equals(target.word, ignoreCase = true)) {
                    Toast.makeText(this, "✅ Brilliant! ${target.word}", Toast.LENGTH_SHORT).show()
                    playWordScramble(score + 15)
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("❌ Answer: ${target.word}")
                        .setMessage("${target.meaning}\n\nExample: ${target.example}")
                        .setPositiveButton("Next Word →") { _, _ -> playWordScramble(score) }
                        .setNegativeButton("Exit", null)
                        .show()
                }
            }
            .setNegativeButton("Exit", null)
            .show()
    }

    private fun pickBibleCategory() {
        val names = BibleVersesBank.topics.map { "${it.emoji} ${it.title}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Select Bible Verse Topic")
            .setItems(names) { _, which ->
                bibleCatIdx = which
                bibleVerseIdx = 0
                loadBibleVerse()
            }
            .show()
    }

    private fun loadBibleVerse() {
        val topic = BibleVersesBank.topics[bibleCatIdx]
        val verses = topic.verses
        val verse = verses[bibleVerseIdx % verses.size]
        binding.btnBibleCategory.text = "Topic: ${topic.title} (${bibleVerseIdx + 1}/${verses.size}) ▼"
        binding.tvBibleRef.text = verse.reference
        binding.tvBibleText.text = "\"${verse.text}\""
    }

    private fun shareText(text: String) {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }, getString(R.string.action_share)))
    }
}
