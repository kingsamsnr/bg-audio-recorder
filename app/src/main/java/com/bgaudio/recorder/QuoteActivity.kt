package com.bgaudio.recorder

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class QuoteActivity : AppCompatActivity() {
    private lateinit var root: LinearLayout
    private lateinit var grid: LinearLayout
    private val expandedTopics = mutableSetOf<String>()
    private var currentQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#10162C"))
            setPadding(16, 16, 16, 16)
        }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(16 + bars.left, 16 + bars.top, 16 + bars.right, 16 + bars.bottom)
            insets
        }
        supportActionBar?.title = "Popular Quotes"

        val title = TextView(this).apply {
            text = "💬 Popular Quotes"
            setTextColor(Color.WHITE)
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val search = EditText(this).apply {
            hint = "Search quotes or authors..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#B0BEC5"))
            setBackgroundColor(Color.parseColor("#33FFFFFF"))
            setPadding(20, 18, 20, 18)
        }
        val scroll = android.widget.ScrollView(this)
        grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(grid)
        root.addView(title)
        root.addView(search)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ).apply { topMargin = 12 })
        render("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                render(s?.toString()?.trim().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun render(query: String) {
        currentQuery = query
        grid.removeAllViews()
        val topics = if (query.isEmpty()) QuoteBank.topics else {
            QuoteBank.topics.mapNotNull { topic ->
                val matches = topic.quotes.filter {
                    it.text.contains(query, ignoreCase = true) ||
                        it.author.contains(query, ignoreCase = true)
                }
                if (matches.isNotEmpty()) topic.copy(quotes = matches) else null
            }
        }
        if (topics.isEmpty()) {
            grid.addView(TextView(this).apply {
                text = "No quotes found"
                setTextColor(Color.parseColor("#B0BEC5"))
                gravity = Gravity.CENTER
                setPadding(20, 40, 20, 40)
            })
        }
        val colors = listOf("#CC1565C0", "#CC00695C", "#CC6A1B9A", "#CCAD1457", "#CC2E7D32")
        topics.forEachIndexed { topicIndex, topic ->
            val header = TextView(this).apply {
                val expanded = query.isNotEmpty() || topic.title in expandedTopics
                text = "${if (expanded) "▾" else "▸"}  ${topic.emoji} ${topic.title}  (${topic.quotes.size})"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(colors[topicIndex % colors.size]))
                textSize = 18f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(14, 14, 14, 14)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (topic.title in expandedTopics) expandedTopics.remove(topic.title)
                    else expandedTopics.add(topic.title)
                    render(currentQuery)
                }
            }
            grid.addView(header)
            if (query.isNotEmpty() || topic.title in expandedTopics) topic.quotes.forEach { quote ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.parseColor("#33404F"))
                    setPadding(18, 16, 18, 16)
                    setOnLongClickListener {
                        shareQuote(quote)
                        true
                    }
                }
                card.addView(TextView(this).apply {
                    text = "\"${quote.text}\""
                    setTextColor(Color.WHITE)
                    textSize = 24f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                })
                card.addView(TextView(this).apply {
                    text = "— ${quote.author}"
                    setTextColor(Color.parseColor("#FFE082"))
                    textSize = 18f
                    setPadding(0, 8, 0, 0)
                })
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = 10
                    rightMargin = 10
                    bottomMargin = 8
                }
                grid.addView(card, params)
            }
        }
    }

    private fun shareQuote(quote: Quote) {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "\"${quote.text}\" — ${quote.author}")
        }, "Share Quote"))
    }
}
