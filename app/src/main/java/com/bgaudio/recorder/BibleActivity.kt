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
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityBibleBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.lifecycle.lifecycleScope
import androidx.appcompat.app.AlertDialog

data class BibleBook(
    val id: String,
    val name: String,
    val chapters: Int,
    val testament: String
)

class BibleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBibleBinding
    private var currentTopic: BibleTopic? = null
    private var verseIdx = 0
    private var selectedTranslation = "eng_kjv"
    private var fullBook: BibleBook? = null
    private var fullChapter = 1

    private val bibleBooks = listOf(
        BibleBook("GEN","Genesis",50,"OT"), BibleBook("EXO","Exodus",40,"OT"),
        BibleBook("LEV","Leviticus",27,"OT"), BibleBook("NUM","Numbers",36,"OT"),
        BibleBook("DEU","Deuteronomy",34,"OT"), BibleBook("JOS","Joshua",24,"OT"),
        BibleBook("JDG","Judges",21,"OT"), BibleBook("RUT","Ruth",4,"OT"),
        BibleBook("1SA","1 Samuel",31,"OT"), BibleBook("2SA","2 Samuel",24,"OT"),
        BibleBook("1KI","1 Kings",22,"OT"), BibleBook("2KI","2 Kings",25,"OT"),
        BibleBook("1CH","1 Chronicles",29,"OT"), BibleBook("2CH","2 Chronicles",36,"OT"),
        BibleBook("EZR","Ezra",10,"OT"), BibleBook("NEH","Nehemiah",13,"OT"),
        BibleBook("EST","Esther",10,"OT"), BibleBook("JOB","Job",42,"OT"),
        BibleBook("PSA","Psalms",150,"OT"), BibleBook("PRO","Proverbs",31,"OT"),
        BibleBook("ECC","Ecclesiastes",12,"OT"), BibleBook("SNG","Song of Solomon",8,"OT"),
        BibleBook("ISA","Isaiah",66,"OT"), BibleBook("JER","Jeremiah",52,"OT"),
        BibleBook("LAM","Lamentations",5,"OT"), BibleBook("EZK","Ezekiel",48,"OT"),
        BibleBook("DAN","Daniel",12,"OT"), BibleBook("HOS","Hosea",14,"OT"),
        BibleBook("JOL","Joel",3,"OT"), BibleBook("AMO","Amos",9,"OT"),
        BibleBook("OBA","Obadiah",1,"OT"), BibleBook("JON","Jonah",4,"OT"),
        BibleBook("MIC","Micah",7,"OT"), BibleBook("NAM","Nahum",3,"OT"),
        BibleBook("HAB","Habakkuk",3,"OT"), BibleBook("ZEP","Zephaniah",3,"OT"),
        BibleBook("HAG","Haggai",2,"OT"), BibleBook("ZEC","Zechariah",14,"OT"),
        BibleBook("MAL","Malachi",4,"OT"),
        BibleBook("MAT","Matthew",28,"NT"), BibleBook("MRK","Mark",16,"NT"),
        BibleBook("LUK","Luke",24,"NT"), BibleBook("JHN","John",21,"NT"),
        BibleBook("ACT","Acts",28,"NT"), BibleBook("ROM","Romans",16,"NT"),
        BibleBook("1CO","1 Corinthians",16,"NT"), BibleBook("2CO","2 Corinthians",13,"NT"),
        BibleBook("GAL","Galatians",6,"NT"), BibleBook("EPH","Ephesians",6,"NT"),
        BibleBook("PHP","Philippians",4,"NT"), BibleBook("COL","Colossians",4,"NT"),
        BibleBook("1TH","1 Thessalonians",5,"NT"), BibleBook("2TH","2 Thessalonians",3,"NT"),
        BibleBook("1TI","1 Timothy",6,"NT"), BibleBook("2TI","2 Timothy",4,"NT"),
        BibleBook("TIT","Titus",3,"NT"), BibleBook("PHM","Philemon",1,"NT"),
        BibleBook("HEB","Hebrews",13,"NT"), BibleBook("JAS","James",5,"NT"),
        BibleBook("1PE","1 Peter",5,"NT"), BibleBook("2PE","2 Peter",3,"NT"),
        BibleBook("1JN","1 John",5,"NT"), BibleBook("2JN","2 John",1,"NT"),
        BibleBook("3JN","3 John",1,"NT"), BibleBook("JUD","Jude",1,"NT"),
        BibleBook("REV","Revelation",22,"NT")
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
            } else {
                navigateFullChapter(-1)
            }
        }
        binding.btnBibleNext.setOnClickListener {
            val topic = currentTopic
            if (topic != null) {
                val list = topic.verses
                verseIdx = (verseIdx + 1) % list.size
                renderCurrentVerse()
            } else {
                navigateFullChapter(1)
            }
        }
        binding.btnBibleShare.setOnClickListener {
            val shareText = if (currentTopic != null) {
                val topic = currentTopic ?: return@setOnClickListener
                val verse = topic.verses.getOrNull(verseIdx) ?: return@setOnClickListener
                "${verse.reference}\n\"${verse.text}\"\n— ${topic.title}"
            } else {
                "${binding.tvBibleReaderRef.text}\n${binding.tvBibleReaderText.text}"
            }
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
            addMenuCard("📚 Full Bible", "KJV • WEB • BBE • Yoruba", "#1565C0") { openFullBible() }
            addMenuCard("📆 Bible in 1 Year", "365 tickable days", "#00695C") { openYearPlan() }
            addMenuCard("⏱️ New Testament in 30 Days", "260 chapters divided by 30", "#6A1B9A") { openNewTestamentPlan() }
            addMenuCard("⚔️ Warfare Prayer Manual", "Declarations • 7-day programme", "#AD1457") { openPrayerManual() }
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
            ).apply { setMargins((5 * dp).toInt(), (5 * dp).toInt(), (5 * dp).toInt(), (5 * dp).toInt()) }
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

    private fun openFullBible() {
        binding.bibleTopicGrid.removeAllViews()
        val translations = arrayOf(
            "King James Version",
            "World English Bible",
            "Bible in Basic English",
            "Yoruba Bible"
        )
        val translationIds = arrayOf("eng_kjv", "ENGWEBP", "eng_bbe", "yor_bib")
        val selector = TextView(this).apply {
            text = "Version: ${translations[translationIds.indexOf(selectedTranslation).coerceAtLeast(0)]}"
            setTextColor(Color.parseColor("#FFE082"))
            textSize = 15f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(10, 8, 10, 8)
            setOnClickListener {
                AlertDialog.Builder(this@BibleActivity)
                    .setTitle("Choose Bible Version")
                    .setItems(translations) { _, which ->
                        selectedTranslation = translationIds[which]
                        openFullBible()
                    }
                    .show()
            }
        }
        binding.bibleTopicGrid.addView(selector)
        bibleBooks.forEach { book ->
            val card = TextView(this).apply {
                text = "${book.name}\n${book.chapters} chapters"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(if (book.testament == "OT") "#CC1565C0" else "#CC00695C"))
                gravity = Gravity.CENTER
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(12, 18, 12, 18)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6, 6, 6, 6) }
                setOnClickListener { chooseChapter(book) }
            }
            binding.bibleTopicGrid.addView(card)
        }
    }

    private fun chooseChapter(book: BibleBook) {
        val chapters = (1..book.chapters).map { "Chapter $it" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(book.name)
            .setItems(chapters) { _, which ->
                fullBook = book
                fullChapter = which + 1
                fetchChapter(book, fullChapter)
            }
            .show()
    }

    private fun navigateFullChapter(delta: Int) {
        val book = fullBook ?: return
        var nextBookIndex = bibleBooks.indexOf(book)
        var nextChapter = fullChapter + delta
        if (nextChapter < 1) {
            if (nextBookIndex > 0) {
                nextBookIndex--
                val previous = bibleBooks[nextBookIndex]
                nextChapter = previous.chapters
                fullBook = previous
                fetchChapter(previous, nextChapter)
            }
        } else if (nextChapter > book.chapters) {
            if (nextBookIndex < bibleBooks.lastIndex) {
                nextBookIndex++
                val next = bibleBooks[nextBookIndex]
                fullBook = next
                nextChapter = 1
                fetchChapter(next, nextChapter)
            }
        } else {
            fullChapter = nextChapter
            fetchChapter(book, nextChapter)
        }
    }

    private fun fetchChapter(book: BibleBook, chapter: Int) {
        lifecycleScope.launch {
            binding.bibleTopicLobby.visibility = View.GONE
            binding.bibleReaderContainer.visibility = View.VISIBLE
            binding.tvBibleReaderTopic.text = "📖 ${book.name}"
            binding.tvBibleReaderCount.text = "Loading chapter $chapter..."
            binding.tvBibleReaderRef.text = "${book.name} $chapter"
            binding.tvBibleReaderText.text = "Loading..."
            val result = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://bible.helloao.org/api/$selectedTranslation/${book.id}/$chapter.json")
                    val connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 15000
                    connection.readTimeout = 15000
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(text)
                    val content = json.optJSONObject("chapter")?.optJSONArray("content") ?: JSONArray()
                    buildString {
                        for (i in 0 until content.length()) {
                            val item = content.optJSONObject(i) ?: continue
                            if (item.optString("type") != "verse") continue
                            val number = item.optInt("number")
                            val parts = item.optJSONArray("content")
                            val verseText = StringBuilder()
                            if (parts != null) {
                                for (j in 0 until parts.length()) {
                                    val part = parts.opt(j)
                                    if (part is String) verseText.append(part)
                                    else if (part is JSONObject) verseText.append(part.optString("text"))
                                }
                            }
                            append(number).append(". ").append(verseText).append("\n\n")
                        }
                    }
                } catch (e: Exception) {
                    "Unable to load this chapter. Check your internet connection and try again.\n${e.message ?: ""}"
                }
            }
            currentTopic = null
            fullChapter = chapter
            binding.tvBibleReaderCount.text = "${translationName()} • ${book.name} $chapter"
            binding.tvBibleReaderText.text = result
        }
    }

    private fun translationName(): String = when (selectedTranslation) {
        "eng_kjv" -> "KJV"
        "ENGWEBP" -> "World English Bible"
        "eng_bbe" -> "Bible in Basic English"
        "yor_bib" -> "Yoruba Bible"
        else -> selectedTranslation
    }

    private fun openYearPlan() {
        binding.bibleTopicGrid.removeAllViews()
        val chapters = bibleBooks.flatMap { book -> (1..book.chapters).map { ChapterItem(book, it) } }
        val prefs = getSharedPreferences("bible_reading_plans", MODE_PRIVATE)
        val segments = mutableListOf<List<ChapterItem>>()
        var start = 0
        for (day in 0 until 365) {
            val remainingDays = 365 - day
            val remainingChapters = chapters.size - start
            val count = if (remainingChapters / remainingDays > 0) {
                remainingChapters / remainingDays + if (remainingChapters % remainingDays > 0) 1 else 0
            } else 1
            val end = (start + count).coerceAtMost(chapters.size)
            segments += chapters.subList(start, end)
            start = end
            if (start >= chapters.size) break
        }
        for (i in segments.indices) {
            val segment = segments[i]
            val first = segment.first()
            val last = segment.last()
            val done = prefs.getBoolean("year_$i", false)
            val label = if (first.book.id == last.book.id) {
                "${first.book.name} ${first.chapter}" + if (first.chapter != last.chapter) "-${last.chapter}" else ""
            } else "${first.book.name} ${first.chapter} — ${last.book.name} ${last.chapter}"
            val card = TextView(this).apply {
                text = "Day ${i + 1}${if (done) " ✓" else ""}\n$label"
                setTextColor(Color.WHITE)
                setBackgroundColor(if (done) Color.parseColor("#294A3A") else Color.parseColor("#222D4D"))
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(16, 16, 16, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6, 6, 6, 6) }
                setOnClickListener {
                    prefs.edit().putBoolean("year_$i", !prefs.getBoolean("year_$i", false)).apply()
                    openYearPlan()
                }
            }
            binding.bibleTopicGrid.addView(card)
        }
    }

    private fun openNewTestamentPlan() {
        binding.bibleTopicGrid.removeAllViews()
        val chapters = bibleBooks.filter { it.testament == "NT" }
            .flatMap { book -> (1..book.chapters).map { ChapterItem(book, it) } }
        val prefs = getSharedPreferences("bible_reading_plans", MODE_PRIVATE)
        var start = 0
        for (day in 0 until 30) {
            val remainingDays = 30 - day
            val remaining = chapters.size - start
            val count = remaining / remainingDays + if (remaining % remainingDays > 0) 1 else 0
            val end = (start + count).coerceAtMost(chapters.size)
            val segment = chapters.subList(start, end)
            start = end
            val first = segment.first()
            val last = segment.last()
            val done = prefs.getBoolean("nt_$day", false)
            val label = if (first.book.id == last.book.id) {
                "${first.book.name} ${first.chapter}" + if (first.chapter != last.chapter) "-${last.chapter}" else ""
            } else "${first.book.name} ${first.chapter} — ${last.book.name} ${last.chapter}"
            val card = TextView(this).apply {
                text = "Day ${day + 1}${if (done) " ✓" else ""}\n$label"
                setTextColor(Color.WHITE)
                setBackgroundColor(if (done) Color.parseColor("#294A3A") else Color.parseColor("#222D4D"))
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(16, 16, 16, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(6, 6, 6, 6) }
                setOnClickListener {
                    prefs.edit().putBoolean("nt_$day", !prefs.getBoolean("nt_$day", false)).apply()
                    openNewTestamentPlan()
                }
            }
            binding.bibleTopicGrid.addView(card)
            if (start >= chapters.size) break
        }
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
        val days = TextView(this).apply {
            text = "Seven-Day Prayer Programme\n\n" + WarManualBank.sevenDay.joinToString("\n\n")
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#CCAD1457"))
            textSize = 14f
            setPadding(16, 16, 16, 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(6, 10, 6, 6) }
        }
        binding.bibleTopicGrid.addView(days)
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

    data class ChapterItem(val book: BibleBook, val chapter: Int)
}
