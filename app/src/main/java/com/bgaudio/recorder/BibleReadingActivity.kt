package com.bgaudio.recorder

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private data class OfflineBook(
    val id: String,
    val name: String,
    val order: Int,
    val testament: String,
    val chapters: Int
)

private data class OfflineVerse(
    val number: Int,
    val text: String,
    val wordsOfJesus: Boolean
)

class BibleReadingActivity : AppCompatActivity() {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private var database: SQLiteDatabase? = null
    private var databaseLoading = false
    private var pendingDatabaseAction: (() -> Unit)? = null
    private var books: List<OfflineBook> = emptyList()
    private var translationId = "eng_kjv"
    private var activeBookIndex = -1
    private var activeChapter = 1
    private var previousScreen: (() -> Unit)? = null

    private val translationIds = listOf("eng_kjv", "ENGWEBP", "eng_bbe", "yor_bib")
    private val translationNames = listOf(
        "King James Version",
        "World English Bible",
        "Bible in Basic English",
        "Yoruba Bible"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        translationId = getSharedPreferences("bible_reading_plans", MODE_PRIVATE)
            .getString("translation", "eng_kjv") ?: "eng_kjv"
        if (translationId !in translationIds) translationId = "eng_kjv"
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(17, 24, 49))
        }

        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        supportActionBar?.title = "Bible Reading"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(14)
            setPadding(pad, pad, pad, pad)
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.MATCH_PARENT
        ))

        renderHome()
        loadOfflineBible()
    }

    private fun loadOfflineBible() {
        if (databaseLoading) return
        databaseLoading = true
        lifecycleScope.launch {
            var loaded: SQLiteDatabase? = null
            try {
                loaded = withContext(Dispatchers.IO) {
                    BibleOfflineDatabase.open(applicationContext)
                }
                database = loaded
                books = queryBooks()
                if (books.size != 66) {
                    throw SQLiteException("The selected offline Bible version is incomplete.")
                }
                databaseLoading = false
                renderHome()
                val pendingAction = pendingDatabaseAction
                pendingDatabaseAction = null
                pendingAction?.invoke()
            } catch (error: IOException) {
                loaded?.close()
                database = null
                databaseLoading = false
                showDatabaseError(error)
            } catch (error: android.database.SQLException) {
                loaded?.close()
                database = null
                databaseLoading = false
                showDatabaseError(error)
            } catch (error: IllegalStateException) {
                loaded?.close()
                database = null
                databaseLoading = false
                showDatabaseError(error)
            }
        }
    }

    private fun translationName(): String =
        translationNames.getOrElse(translationIds.indexOf(translationId)) {
            translationNames.first()
        }

    private fun requireDatabase(): Boolean {
        if (database != null) return true
        val message = if (databaseLoading) {
            "The offline Bible is still opening. Please wait a moment."
        } else {
            "The offline Bible did not open. Close this screen and reopen it to retry."
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        return false
    }

    private fun showDatabaseError(error: Exception) {
        AlertDialog.Builder(this)
            .setTitle("Could not open the offline Bible")
            .setMessage(error.message ?: "An unknown error occurred while opening the bundled Bible.")
            .setPositiveButton("Retry") { _, _ -> loadOfflineBible() }
            .setNegativeButton("Close", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        goBack()
        return true
    }

    override fun onBackPressed() {
        goBack()
    }

    private fun goBack() {
        val back = previousScreen
        if (back != null) {
            back()
        } else {
            finish()
        }
    }

    private fun renderHome() {
        previousScreen = null
        content.removeAllViews()
        addTitle("📚 Bible Reading")
        addText("Read without internet. Choose a Bible version, read any chapter, or follow a tickable plan.")
        if (databaseLoading) addText("Preparing the verified offline Bible database…")
        addMenuCard("📖 Full Bible", "All 66 books, four offline versions") {
            runWhenDatabaseReady { renderBooks() }
        }
        addMenuCard("📆 Bible in 1 Year", "365 daily readings • progress saved") {
            runWhenDatabaseReady { renderPlan(false) }
        }
        addMenuCard("⏱️ New Testament in 30 Days", "Complete all 260 chapters • progress saved") {
            runWhenDatabaseReady { renderPlan(true) }
        }
        addText("Yoruba Bible (OYCB) © 2009, 2017 Biblica, Inc. The original work is available for free at www.biblica.com and open.bible. Used under CC BY-SA 4.0. This offline edition includes chapter indexing and red-letter display metadata; the text is unchanged.")
        addAction("Sources and translation licenses") {
            try {
                val licenses = assets.open("bible_translations_license.txt")
                    .bufferedReader()
                    .use { it.readText() }
                AlertDialog.Builder(this)
                    .setTitle("Bible Sources & Licenses")
                    .setMessage(licenses)
                    .setPositiveButton("Close", null)
                    .show()
            } catch (error: IOException) {
                Toast.makeText(
                    this,
                    "Could not read the Bible license information: ${error.message ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun runWhenDatabaseReady(action: () -> Unit) {
        if (database != null) {
            action()
        } else if (databaseLoading) {
            pendingDatabaseAction = action
            Toast.makeText(this, "Opening the offline Bible. This menu will appear when it is ready.", Toast.LENGTH_SHORT).show()
        } else {
            requireDatabase()
        }
    }

    private fun renderBooks() {
        if (!requireDatabase()) return
        previousScreen = { renderHome() }
        content.removeAllViews()
        addBackButton("← Bible Reading Menu") { renderHome() }
        addText("Selected version: ${translationName()} (offline)")
        addAction("Change Bible version") { chooseTranslation { renderBooks() } }
        addText("OLD TESTAMENT", accent = true)
        books.filter { it.testament == "OT" }.forEach { book -> addBookCard(book) }
        addText("NEW TESTAMENT", accent = true)
        books.filter { it.testament == "NT" }.forEach { book -> addBookCard(book) }
    }

    private fun addBookCard(book: OfflineBook) {
        val index = books.indexOfFirst { it.id == book.id }
        addAction("${book.name}  ·  ${book.chapters} chapters") {
            chooseChapter(index)
        }
    }

    private fun chooseChapter(bookIndex: Int, chapter: Int? = null) {
        if (bookIndex !in books.indices) return
        val book = books[bookIndex]
        if (chapter != null) {
            activeBookIndex = bookIndex
            activeChapter = chapter
            renderChapter()
            return
        }
        val choices = (1..book.chapters).map { "Chapter $it" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(book.name)
            .setItems(choices) { _, selected -> chooseChapter(bookIndex, selected + 1) }
            .show()
    }

    private fun renderChapter() {
        val book = books.getOrNull(activeBookIndex) ?: return
        previousScreen = { renderBooks() }
        val verses = mutableListOf<OfflineVerse>()
        database?.rawQuery(
            "SELECT verse, text, jesus FROM verse WHERE translation_id=? AND book_id=? AND chapter=? ORDER BY verse",
            arrayOf(translationId, book.id, activeChapter.toString())
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                verses += OfflineVerse(
                    cursor.getInt(0),
                    cursor.getString(1),
                    cursor.getInt(2) != 0
                )
            }
        }
        content.removeAllViews()
        addBackButton("← Books") { renderBooks() }
        addText("${translationName()} • ${book.name} $activeChapter", accent = true)
        addText("Words attributed to Jesus are shown in red.")
        addAction("Change Bible version") {
            chooseTranslation { renderChapter() }
        }
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        nav.addView(actionView("← Previous") { moveChapter(-1) }, weightedParams())
        nav.addView(actionView("Next →") { moveChapter(1) }, weightedParams())
        content.addView(nav)
        if (verses.isEmpty()) {
            addText("This chapter is not available in the offline database.")
        } else {
            val chapterText = SpannableStringBuilder()
            verses.forEach { verse ->
                chapterText.append("${verse.number}. ")
                val bodyStart = chapterText.length
                chapterText.append(verse.text)
                if (verse.wordsOfJesus) {
                    chapterText.setSpan(
                        ForegroundColorSpan(Color.rgb(239, 83, 80)),
                        bodyStart,
                        chapterText.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                chapterText.append("\n\n")
            }
            content.addView(TextView(this).apply {
                text = chapterText
                setTextColor(Color.WHITE)
                textSize = 21f
                setLineSpacing(dp(4).toFloat(), 1f)
                setPadding(dp(8), dp(12), dp(8), dp(24))
            })
        }
    }

    private fun moveChapter(delta: Int) {
        var bookIndex = activeBookIndex
        var chapter = activeChapter + delta
        if (bookIndex !in books.indices) return
        if (chapter < 1) {
            if (bookIndex == 0) return
            bookIndex--
            chapter = books[bookIndex].chapters
        } else if (chapter > books[bookIndex].chapters) {
            if (bookIndex >= books.lastIndex) return
            bookIndex++
            chapter = 1
        }
        activeBookIndex = bookIndex
        activeChapter = chapter
        renderChapter()
    }

    private fun renderPlan(newTestamentOnly: Boolean) {
        if (!requireDatabase()) return
        previousScreen = { renderHome() }
        content.removeAllViews()
        addBackButton("← Bible Reading Menu") { renderHome() }
        val days = if (newTestamentOnly) 30 else 365
        val planId = if (newTestamentOnly) "new_testament_30" else "whole_bible_365"
        addTitle(if (newTestamentOnly) "New Testament in 30 Days" else "Bible in 1 Year")
        addText("Tap Read to open that day's first chapter. Tick each day when you finish.")
        val planBooks = if (newTestamentOnly) books.filter { it.testament == "NT" } else books
        val chapters = planBooks.flatMap { book -> (1..book.chapters).map { book.id to it } }
        for (day in 0 until days) {
            val start = day * chapters.size / days
            val end = (day + 1) * chapters.size / days
            if (start >= end) continue
            val first = chapters[start]
            val last = chapters[end - 1]
            val firstBook = books.first { it.id == first.first }
            val lastBook = books.first { it.id == last.first }
            val range = if (first.first == last.first) {
                "${firstBook.name} ${first.second}" +
                    if (first.second != last.second) "–${last.second}" else ""
            } else {
                "${firstBook.name} ${first.second} – ${lastBook.name} ${last.second}"
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.rgb(35, 46, 75))
                setPadding(dp(12), dp(8), dp(12), dp(8))
            }
            val text = TextView(this).apply {
                this.text = "Day ${day + 1}\n$range"
                setTextColor(Color.WHITE)
                textSize = 16f
            }
            row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(actionView("Read") { chooseChapter(books.indexOfFirst { it.id == first.first }, first.second) })
            val checked = getSharedPreferences("bible_reading_plans", MODE_PRIVATE)
                .getBoolean("${planId}_$day", false)
            row.addView(CheckBox(this).apply {
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(128, 216, 255))
                isChecked = checked
                contentDescription = "Mark day ${day + 1} complete"
                setOnCheckedChangeListener { _, isChecked ->
                    getSharedPreferences("bible_reading_plans", MODE_PRIVATE).edit()
                        .putBoolean("${planId}_$day", isChecked)
                        .apply()
                }
            })
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            content.addView(row, params)
        }
    }

    private fun chooseTranslation(onChosen: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Offline Bible Version")
            .setItems(translationNames.toTypedArray()) { _, which ->
                translationId = translationIds[which]
                getSharedPreferences("bible_reading_plans", MODE_PRIVATE).edit()
                    .putString("translation", translationId)
                    .apply()
                books = queryBooks()
                onChosen()
            }
            .show()
    }

    private fun queryBooks(): List<OfflineBook> {
        val result = mutableListOf<OfflineBook>()
        database?.rawQuery(
            "SELECT id, name, book_order, testament, chapters FROM book WHERE translation_id=? ORDER BY book_order",
            arrayOf(translationId)
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                result += OfflineBook(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getInt(2),
                    cursor.getString(3),
                    cursor.getInt(4)
                )
            }
        }
        return result
    }

    private fun addTitle(text: String) {
        content.addView(TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 25f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(8))
        })
    }

    private fun addText(text: String, accent: Boolean = false) {
        content.addView(TextView(this).apply {
            this.text = text
            setTextColor(if (accent) Color.rgb(255, 224, 130) else Color.rgb(210, 216, 255))
            textSize = if (accent) 17f else 16f
            if (accent) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(4), dp(8), dp(4), dp(8))
        })
    }

    private fun addMenuCard(title: String, subtitle: String, listener: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(34, 52, 94))
            setPadding(dp(14), dp(16), dp(14), dp(16))
            isClickable = true
            isFocusable = true
            setOnClickListener { listener() }
        }
        card.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        })
        card.addView(TextView(this).apply {
            text = subtitle
            setTextColor(Color.rgb(210, 216, 255))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        })
        content.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })
    }

    private fun addAction(label: String, listener: () -> Unit) {
        content.addView(actionView(label, listener), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(7) })
    }

    private fun addBackButton(label: String, listener: () -> Unit) {
        addAction(label, listener)
    }

    private fun actionView(label: String, listener: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(35, 76, 130))
            gravity = Gravity.CENTER
            textSize = 16f
            setPadding(dp(12), dp(12), dp(12), dp(12))
            isClickable = true
            isFocusable = true
            setOnClickListener { listener() }
        }

    private fun weightedParams() = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f
    ).apply {
        setMargins(dp(4), dp(8), dp(4), dp(8))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        database?.close()
        database = null
        super.onDestroy()
    }
}
