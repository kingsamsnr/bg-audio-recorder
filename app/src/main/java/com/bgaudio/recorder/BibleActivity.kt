package com.bgaudio.recorder

import android.content.Intent
import android.database.SQLException
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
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
import androidx.lifecycle.lifecycleScope
import com.bgaudio.recorder.databinding.ActivityBibleBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class BibleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBibleBinding
    private var currentTopic: BibleTopic? = null
    private var verseIdx = 0
    private var warfareLoadId = 0
    private val referencePattern =
        Regex("""^(.+?)\s+(\d+)(?::(\d+)(?:[-–—](\d+))?)?$""")

    private data class WarfarePassageText(val reference: String, val text: String)
    private data class WarfareGroupText(
        val title: String,
        val passages: List<WarfarePassageText>,
        val declaration: String? = null
    )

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
        warfareLoadId++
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
                        textSize = 16f
                        setTypeface(null, android.graphics.Typeface.BOLD)
                        gravity = Gravity.CENTER
                    }
                    val tvCount = TextView(this).apply {
                        text = "${topic.verses.size} verses"
                        setTextColor(Color.parseColor("#FFE082"))
                        textSize = 13f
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
            textSize = 18f
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        card.addView(TextView(this).apply {
            text = subtitle
            setTextColor(Color.parseColor("#E3F2FD"))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, (5 * dp).toInt(), 0, 0)
        })
        binding.bibleTopicGrid.addView(card)
    }

    private fun openPrayerManual() {
        val requestId = ++warfareLoadId
        binding.bibleTopicGrid.removeAllViews()
        val back = TextView(this).apply {
            text = "← Bible Topics"
            setTextColor(Color.parseColor("#80D8FF"))
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(12, 14, 12, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { showTopicLobby() }
        }
        binding.bibleTopicGrid.addView(back)
        val loading = TextView(this).apply {
            text = "Loading full scripture passages from the offline King James Version…"
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(12, 16, 12, 16)
        }
        binding.bibleTopicGrid.addView(loading)
        lifecycleScope.launch {
            try {
                val groups = withContext(Dispatchers.IO) { loadWarfarePassages() }
                if (requestId == warfareLoadId && !isFinishing) {
                    renderWarfarePassages(groups)
                }
            } catch (error: IOException) {
                if (requestId == warfareLoadId && !isFinishing) {
                    showWarfareLoadError(error)
                }
            } catch (error: SQLException) {
                if (requestId == warfareLoadId && !isFinishing) {
                    showWarfareLoadError(error)
                }
            } catch (error: IllegalStateException) {
                if (requestId == warfareLoadId && !isFinishing) {
                    showWarfareLoadError(error)
                }
            }
        }
    }

    private fun loadWarfarePassages(): List<WarfareGroupText> {
        val database = BibleOfflineDatabase.open(applicationContext)
        try {
            val bookIds = mutableMapOf<String, String>()
            database.rawQuery(
                "SELECT id, name FROM book WHERE translation_id=? ORDER BY book_order",
                arrayOf("eng_kjv")
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    bookIds[normalizeBookName(cursor.getString(1))] = cursor.getString(0)
                }
            }

            fun loadReference(reference: String): WarfarePassageText {
                val match = referencePattern.matchEntire(reference)
                    ?: throw IllegalStateException("Could not read scripture reference: $reference")
                val bookName = normalizeBookName(match.groupValues[1])
                val bookId = bookIds[bookName]
                    ?: throw IllegalStateException("Book not found for scripture reference: $reference")
                val chapter = match.groupValues[2].toInt()
                val startVerse = match.groupValues[3].toIntOrNull() ?: 1
                val endVerse = match.groupValues[4].toIntOrNull()
                    ?: if (match.groupValues[3].isEmpty()) Int.MAX_VALUE else startVerse
                val text = mutableListOf<String>()
                database.rawQuery(
                    "SELECT verse, text FROM verse WHERE translation_id=? AND book_id=? AND chapter=? AND verse BETWEEN ? AND ? ORDER BY verse",
                    arrayOf("eng_kjv", bookId, chapter.toString(), startVerse.toString(), endVerse.toString())
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        text += "${cursor.getInt(0)}. ${cursor.getString(1)}"
                    }
                }
                if (text.isEmpty()) {
                    throw IllegalStateException("No offline verse text found for $reference")
                }
                return WarfarePassageText(reference, text.joinToString("\n"))
            }

            val declarations = listOf(
                "Morning Declarations" to WarManualBank.morningDeclarations,
                "Night Declarations" to WarManualBank.nightDeclarations,
                "Special Prayers" to WarManualBank.specialPrayers
            ).flatMap { (category, sections) ->
                sections.map { section ->
                    WarfareGroupText(
                        "$category • ${section.title}",
                        section.scripture.split(';').map { loadReference(it.trim()) },
                        section.text
                    )
                }
            }
            val scriptures = WarScriptureBank.groups.map { group ->
                WarfareGroupText(
                    group.title,
                    group.references.map { loadReference(it) }
                )
            }
            return declarations + scriptures
        } finally {
            database.close()
        }
    }

    private fun normalizeBookName(name: String): String {
        val normalized = name.trim().replace(Regex("""\s+"""), " ").lowercase()
        return if (normalized == "psalm") "psalms" else normalized
    }

    private fun renderWarfarePassages(groups: List<WarfareGroupText>) {
        binding.bibleTopicGrid.removeAllViews()
        val back = TextView(this).apply {
            text = "← Bible Topics"
            setTextColor(Color.parseColor("#80D8FF"))
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(12, 14, 12, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { showTopicLobby() }
        }
        binding.bibleTopicGrid.addView(back)
        val source = TextView(this).apply {
            text = "Full verse text • Offline King James Version"
            setTextColor(Color.parseColor("#FFE082"))
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(12, 8, 12, 12)
        }
        binding.bibleTopicGrid.addView(source)
        groups.forEach { group ->
            val heading = TextView(this).apply {
                text = group.title
                setTextColor(Color.parseColor("#FFE082"))
                textSize = 19f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(10, 20, 10, 10)
            }
            binding.bibleTopicGrid.addView(heading)
            val passageText = SpannableStringBuilder()
            group.passages.forEachIndexed { index, passage ->
                val referenceStart = passageText.length
                passageText.append("${passage.reference}\n")
                passageText.setSpan(
                    ForegroundColorSpan(Color.parseColor("#FFE082")),
                    referenceStart,
                    passageText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                passageText.setSpan(
                    StyleSpan(android.graphics.Typeface.BOLD),
                    referenceStart,
                    passageText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                passageText.append(passage.text)
                if (index != group.passages.lastIndex) passageText.append("\n\n")
            }
            group.declaration?.let {
                passageText.append("\n\n").append(it)
            }
            val card = TextView(this).apply {
                text = passageText
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#38202020"))
                textSize = 18f
                setLineSpacing((4 * resources.displayMetrics.density), 1f)
                setPadding(16, 16, 16, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6, 0, 6, 12) }
            }
            binding.bibleTopicGrid.addView(card)
        }
        binding.bibleTopicGrid.addView(TextView(this).apply {
            text = "MY COVENANT DECLARATION OF VICTORY\n\nI belong to God, and my life is in His hands. The Lord is my refuge, my fortress, my shield and my defender. No weapon formed against me shall prosper. Every tongue that rises against me in judgment shall be answered by truth. When I pass through the waters, He will be with me. When I walk through the fire, I shall not be consumed. When I fall, I shall arise. I am more than a conqueror through Jesus Christ."
            setTextColor(Color.parseColor("#FFE082"))
            textSize = 19f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(16, 20, 16, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6, 6, 6, 6) }
        })
    }

    private fun showWarfareLoadError(error: Exception) {
        binding.bibleTopicGrid.removeAllViews()
        binding.bibleTopicGrid.addView(TextView(this).apply {
            text = "Could not load full offline warfare scripture text: ${error.message ?: "unknown error"}"
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(16, 18, 16, 18)
        })
        binding.bibleTopicGrid.addView(TextView(this).apply {
            text = "← Bible Topics"
            setTextColor(Color.parseColor("#80D8FF"))
            textSize = 17f
            setPadding(12, 14, 12, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { showTopicLobby() }
        })
    }

}
