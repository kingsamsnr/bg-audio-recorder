package com.bgaudio.recorder

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityBibleBinding

class BibleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBibleBinding
    private var currentTopic: BibleTopic? = null
    private var verseIdx = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBibleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val basePad = (12 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.bibleRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad + bars.bottom
            )
            insets
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Bible Verses"

        buildTopicGrid("")

        binding.etBibleSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                buildTopicGrid(s?.toString()?.trim().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnBibleBackTopics.setOnClickListener { showTopicLobby() }
        binding.btnBiblePrev.setOnClickListener {
            val topic = currentTopic
            if (topic != null) {
                val list = topic.verses
                verseIdx = if (verseIdx <= 0) list.lastIndex else verseIdx - 1
                renderCurrentVerse()
            }
        }
        binding.btnBibleNext.setOnClickListener {
            val topic = currentTopic
            if (topic != null) {
                val list = topic.verses
                verseIdx = (verseIdx + 1) % list.size
                renderCurrentVerse()
            }
        }
        binding.btnBibleShare.setOnClickListener {
            val topic = currentTopic ?: return@setOnClickListener
            val verse = topic.verses.getOrNull(verseIdx) ?: return@setOnClickListener
            val shareText = "${verse.reference}\n\"${verse.text}\"\n— ${topic.title}"
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }, "Share Bible Verse"))
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bibleReaderContainer.visibility == View.VISIBLE) {
                    showTopicLobby()
                } else {
                    finish()
                }
            }
        })
    }

    override fun onSupportNavigateUp(): Boolean {
        if (binding.bibleReaderContainer.visibility == View.VISIBLE) {
            showTopicLobby()
        } else {
            finish()
        }
        return true
    }

    private fun showTopicLobby() {
        binding.bibleReaderContainer.visibility = View.GONE
        binding.bibleTopicLobby.visibility = View.VISIBLE
        buildTopicGrid("")
    }

    private fun openTopic(topic: BibleTopic) {
        currentTopic = topic
        verseIdx = 0
        binding.bibleTopicLobby.visibility = View.GONE
        binding.bibleReaderContainer.visibility = View.VISIBLE
        renderCurrentVerse()
    }

    private fun renderCurrentVerse() {
        val topic = currentTopic ?: return
        val verse = topic.verses[verseIdx]
        binding.tvBibleReaderTopic.text = "${topic.emoji} ${topic.title}"
        binding.tvBibleReaderCount.text = "Verse ${verseIdx + 1} of ${topic.verses.size}"
        binding.tvBibleReaderRef.text = verse.reference
        binding.tvBibleReaderText.text = "\"${verse.text}\""
    }

    private fun buildTopicGrid(query: String) {
        binding.bibleTopicGrid.removeAllViews()
        if (query.isEmpty()) {
            addMenuCard("⚔️ Warfare Prayer Manual", "Expanded scripture index and declarations", "#AD1457") {
                openPrayerManual()
            }
        }
        val filtered = if (query.isEmpty()) {
            BibleVersesBank.topics
        } else {
            BibleVersesBank.topics.filter { topic ->
                topic.title.contains(query, ignoreCase = true) ||
                    topic.verses.any {
                        it.text.contains(query, ignoreCase = true) ||
                            it.reference.contains(query, ignoreCase = true)
                    }
            }
        }

        val colors = listOf(
            "#CC4A148C", "#CC00695C", "#CC1565C0", "#CCAD1457",
            "#CC2E7D32", "#CCE65100", "#CC283593", "#CC6A1B9A"
        )
        val dp = resources.displayMetrics.density
        val margin = (5 * dp).toInt()
        val cardHeight = (108 * dp).toInt()

        for (i in filtered.indices step 2) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    cardHeight
                ).apply { topMargin = (6 * dp).toInt() }
            }

            for (col in 0..1) {
                val idx = i + col
                if (idx < filtered.size) {
                    val topic = filtered[idx]
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setBackgroundColor(Color.parseColor(colors[idx % colors.size]))
                        setPadding((10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt(), (8 * dp).toInt())
                        isClickable = true
                        isFocusable = true
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                        ).apply { setMargins(margin, 0, margin, 0) }
                        setOnClickListener { openTopic(topic) }
                    }

                    val tvEmoji = TextView(this).apply {
                        text = topic.emoji
                        textSize = 26f
                        gravity = Gravity.CENTER
                    }
                    val tvTitle = TextView(this).apply {
                        text = topic.title
                        setTextColor(Color.WHITE)
                        textSize = 14f
                        setTypeface(null, android.graphics.Typeface.BOLD)
                        gravity = Gravity.CENTER
                    }
                    val tvCount = TextView(this).apply {
                        text = "${topic.verses.size} verses"
                        setTextColor(Color.parseColor("#FFE082"))
                        textSize = 11f
                        gravity = Gravity.CENTER
                    }

                    card.addView(tvEmoji)
                    card.addView(tvTitle)
                    card.addView(tvCount)
                    row.addView(card)
                } else {
                    val spacer = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(0, 1, 1f).apply {
                            setMargins(margin, 0, margin, 0)
                        }
                    }
                    row.addView(spacer)
                }
            }
            binding.bibleTopicGrid.addView(row)
        }
    }

    private fun addMenuCard(title: String, subtitle: String, color: String, listener: () -> Unit) {
        val dp = resources.displayMetrics.density
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor(color))
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (108 * dp).toInt()
            ).apply {
                setMargins((5 * dp).toInt(), (5 * dp).toInt(), (5 * dp).toInt(), (5 * dp).toInt())
            }
            setOnClickListener { listener() }
        }
        card.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        card.addView(TextView(this).apply {
            text = subtitle
            setTextColor(Color.parseColor("#E3F2FD"))
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(0, (5 * dp).toInt(), 0, 0)
        })
        binding.bibleTopicGrid.addView(card)
    }

    private fun openPrayerManual() {
        binding.bibleTopicGrid.removeAllViews()
        val sections = mutableListOf<PrayerSection>()
        sections += WarManualBank.morningDeclarations
        sections += WarManualBank.nightDeclarations
        sections += WarManualBank.specialPrayers
        sections.forEach { section ->
            val card = TextView(this).apply {
                text = "${section.title}\n${section.scripture}\n\n${section.text}"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#CC4A148C"))
                textSize = 14f
                setPadding(16, 16, 16, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6, 6, 6, 6) }
            }
            binding.bibleTopicGrid.addView(card)
        }
        WarScriptureBank.groups.forEach { group ->
            val heading = TextView(this).apply {
                text = group.title
                setTextColor(Color.parseColor("#FFE082"))
                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(10, 18, 10, 8)
            }
            binding.bibleTopicGrid.addView(heading)
            val refs = TextView(this).apply {
                text = group.references.joinToString("\n") { "• $it" }
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#38202020"))
                textSize = 14f
                setPadding(16, 14, 16, 14)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6, 0, 6, 8) }
            }
            binding.bibleTopicGrid.addView(refs)
        }
        binding.bibleTopicGrid.addView(TextView(this).apply {
            text = "MY COVENANT DECLARATION OF VICTORY\n\nI belong to God, and my life is in His hands. The Lord is my refuge, my fortress, my shield and my defender. No weapon formed against me shall prosper. Every tongue that rises against me in judgment shall be answered by truth. When I pass through the waters, He will be with me. When I walk through the fire, I shall not be consumed. When I fall, I shall arise. I am more than a conqueror through Jesus Christ."
            setTextColor(Color.parseColor("#FFE082"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(16, 20, 16, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6, 6, 6, 6) }
        })
    }

}
