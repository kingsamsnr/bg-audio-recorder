package com.bgaudio.recorder

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityEnglishYorubaDictionaryBinding
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

private data class DictionaryMeaning(
    val englishDefinition: String,
    val yorubaTranslation: String,
    val yorubaExplanation: String,
    val englishExample: String,
    val yorubaExample: String
)

private data class DictionaryEntry(
    val word: String,
    val partOfSpeech: String,
    val pronunciation: String,
    val meanings: List<DictionaryMeaning>
)

class EnglishYorubaDictionaryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEnglishYorubaDictionaryBinding
    private var entries: List<DictionaryEntry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnglishYorubaDictionaryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val basePadding = dp(12)
        ViewCompat.setOnApplyWindowInsetsListener(binding.dictionaryRoot) { view, insets ->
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
        supportActionBar?.title = "English–Yoruba Vocabulary"

        entries = try {
            loadEntries()
        } catch (error: IOException) {
            showLoadError(error.message ?: "The offline vocabulary file could not be read.")
            return
        } catch (error: JSONException) {
            showLoadError(error.message ?: "The offline vocabulary file is invalid.")
            return
        }

        renderEntries("")
        binding.etDictionarySearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderEntries(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadEntries(): List<DictionaryEntry> {
        val jsonText = assets.open(VOCABULARY_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val jsonEntries = JSONArray(jsonText)
        if (jsonEntries.length() == 0) {
            throw JSONException("The offline vocabulary file has no entries.")
        }

        val seenWords = HashSet<String>()
        return List(jsonEntries.length()) { index ->
            val item = jsonEntries.getJSONObject(index)
            val word = requiredString(item, "word", index)
            if (!seenWords.add(word.lowercase(Locale.ROOT))) {
                throw JSONException("The offline vocabulary contains a repeated word: $word")
            }
            val meaningsJson = item.getJSONArray("meanings")
            if (meaningsJson.length() == 0) {
                throw JSONException("The entry for $word has no meanings.")
            }

            val meanings = List(meaningsJson.length()) { meaningIndex ->
                val meaning = meaningsJson.getJSONObject(meaningIndex)
                val translation = optionalString(meaning, "yoruba_translation")
                if (translation.isEmpty()) {
                    throw JSONException("The entry for $word has no Yoruba translation.")
                }
                DictionaryMeaning(
                    englishDefinition = optionalString(meaning, "english_definition"),
                    yorubaTranslation = translation,
                    yorubaExplanation = optionalString(meaning, "yoruba_explanation"),
                    englishExample = optionalString(meaning, "english_example"),
                    yorubaExample = optionalString(meaning, "yoruba_example")
                )
            }

            DictionaryEntry(
                word = word,
                partOfSpeech = optionalString(item, "part_of_speech"),
                pronunciation = optionalString(item, "pronunciation"),
                meanings = meanings
            )
        }.sortedBy { it.word.lowercase(Locale.ROOT) }
    }

    private fun requiredString(json: JSONObject, field: String, entryIndex: Int): String {
        val value = optionalString(json, field)
        if (value.isEmpty()) {
            throw JSONException("Entry ${entryIndex + 1} has an empty $field field.")
        }
        return value
    }

    private fun optionalString(json: JSONObject, field: String): String {
        if (json.isNull(field)) return ""
        val value = json.opt(field)
        if (value !is String) {
            throw JSONException("The $field field must be text.")
        }
        return value.trim()
    }

    private fun renderEntries(queryText: String, itemLimit: Int = PAGE_SIZE) {
        val query = normalizeForSearch(queryText.trim())
        val matches = if (query.isEmpty()) {
            entries
        } else {
            entries.filter { entry ->
                containsSearchTerm(entry.word, query) ||
                    containsSearchTerm(entry.partOfSpeech, query) ||
                    containsSearchTerm(entry.pronunciation, query) ||
                    entry.meanings.any { meaning ->
                        listOf(
                            meaning.englishDefinition,
                            meaning.yorubaTranslation,
                            meaning.yorubaExplanation,
                            meaning.englishExample,
                            meaning.yorubaExample
                        ).any { containsSearchTerm(it, query) }
                    }
            }
        }

        val visibleEntries = matches.take(itemLimit)
        binding.tvDictionaryCount.text =
            "Showing ${visibleEntries.size} of ${matches.size} matches • ${entries.size} words total"
        binding.llDictionaryResults.removeAllViews()
        if (matches.isEmpty()) {
            binding.llDictionaryResults.addView(TextView(this).apply {
                text = "No matching words. Try another English or Yoruba search."
                setTextColor(Color.WHITE)
                textSize = 17f
                setPadding(dp(14), dp(18), dp(14), dp(18))
            })
            return
        }

        visibleEntries.forEach { entry ->
            binding.llDictionaryResults.addView(createEntryCard(entry))
        }
        if (visibleEntries.size < matches.size) {
            binding.llDictionaryResults.addView(Button(this).apply {
                text = "Show ${minOf(PAGE_SIZE, matches.size - visibleEntries.size)} more"
                isAllCaps = false
                setOnClickListener { renderEntries(queryText, itemLimit + PAGE_SIZE) }
            })
        }
    }

    private fun containsSearchTerm(value: String, query: String): Boolean =
        normalizeForSearch(value).contains(query)

    private fun normalizeForSearch(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace("\\p{M}+".toRegex(), "")

    private fun createEntryCard(entry: DictionaryEntry): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#38202020"))
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        }

        card.addView(TextView(this).apply {
            text = entry.word
            setTextColor(Color.WHITE)
            textSize = 25f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextIsSelectable(true)
        })
        val metadata = listOfNotNull(
            entry.partOfSpeech.takeIf(String::isNotBlank),
            entry.pronunciation.takeIf(String::isNotBlank)
        ).joinToString(" • ")
        if (metadata.isNotEmpty()) {
            card.addView(TextView(this).apply {
                text = metadata
                setTextColor(Color.parseColor("#80D8FF"))
                textSize = 15f
                setPadding(0, dp(3), 0, dp(8))
                setTextIsSelectable(true)
            })
        }

        entry.meanings.forEachIndexed { index, meaning ->
            if (entry.meanings.size > 1) {
                addField(card, "Meaning ${index + 1}", "", Color.parseColor("#FFE082"), 15f, true)
            }
            addField(card, "English Definition", meaning.englishDefinition)
            addField(card, "Yoruba Translation", meaning.yorubaTranslation, Color.parseColor("#FFE082"), 18f, true)
            addField(card, "Yoruba Explanation", meaning.yorubaExplanation)
            addField(card, "Example", meaning.englishExample)
            addField(card, "Àpẹẹrẹ ní Yorùbá", meaning.yorubaExample, Color.parseColor("#A7FFEB"))
        }
        return card
    }

    private fun addField(
        parent: LinearLayout,
        label: String,
        value: String,
        valueColor: Int = Color.WHITE,
        valueSize: Float = 16f,
        bold: Boolean = false
    ) {
        if (value.isEmpty() && !label.startsWith("Meaning ")) return
        parent.addView(TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#80D8FF"))
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(7), 0, dp(2))
        })
        if (value.isNotEmpty()) {
            parent.addView(TextView(this).apply {
                text = value
                setTextColor(valueColor)
                textSize = valueSize
                setLineSpacing(dp(3).toFloat(), 1f)
                if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
                setTextIsSelectable(true)
            })
        }
    }

    private fun showLoadError(message: String) {
        binding.tvDictionaryCount.text = "The offline vocabulary could not be loaded."
        binding.llDictionaryResults.removeAllViews()
        binding.llDictionaryResults.addView(TextView(this).apply {
            text = "Could not load the vocabulary data: $message"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(dp(14), dp(18), dp(14), dp(18))
        })
        Toast.makeText(this, "Could not load the offline vocabulary.", Toast.LENGTH_LONG).show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val VOCABULARY_ASSET = "advanced_english_yoruba_vocabulary_batch_01.json"
        private const val PAGE_SIZE = 40
    }
}
