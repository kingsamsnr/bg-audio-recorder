package com.bgaudio.recorder

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bgaudio.recorder.databinding.ActivityWorldGeoBinding
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

class WorldGeoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWorldGeoBinding
    private var countries: List<JSONObject> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWorldGeoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val basePadding = dp(12)
        ViewCompat.setOnApplyWindowInsetsListener(binding.worldGeoRoot) { view, insets ->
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
        supportActionBar?.title = "World Geo"

        countries = try {
            loadCountries()
        } catch (error: IOException) {
            showLoadError(error.message ?: "The offline geography file could not be read.")
            return
        } catch (error: JSONException) {
            showLoadError(error.message ?: "The offline geography file is invalid.")
            return
        }

        renderCountries("")
        binding.etWorldGeoSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderCountries(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadCountries(): List<JSONObject> {
        val jsonText = assets.open(GEOGRAPHY_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val jsonCountries = JSONObject(jsonText).getJSONArray("countries")
        if (jsonCountries.length() == 0) {
            throw JSONException("The offline geography file has no country records.")
        }

        val seenNames = HashSet<String>()
        val seenCodes = HashSet<String>()
        return List(jsonCountries.length()) { index ->
            val country = jsonCountries.getJSONObject(index)
            val name = country.optString("name", "").trim()
            val code = country.optString("iso2", "").trim().uppercase(Locale.ROOT)
            if (name.isEmpty() || !seenNames.add(name.lowercase(Locale.ROOT))) {
                throw JSONException("Country record ${index + 1} has a missing or repeated name.")
            }
            if (!code.matches(Regex("[A-Z]{2}")) || !seenCodes.add(code)) {
                throw JSONException("The flag code for $name is missing, invalid, or repeated.")
            }
            country
        }.sortedBy { it.optString("name").lowercase(Locale.ROOT) }
    }

    private fun renderCountries(queryText: String, itemLimit: Int = PAGE_SIZE) {
        val query = normalizeForSearch(queryText.trim())
        val matches = if (query.isEmpty()) {
            countries
        } else {
            countries.filter { normalizeForSearch(it.toString()).contains(query) }
        }
        val visibleCountries = matches.take(itemLimit)
        binding.tvWorldGeoCount.text =
            "Showing ${visibleCountries.size} of ${matches.size} matches • ${countries.size} records"
        binding.llWorldGeoResults.removeAllViews()
        if (matches.isEmpty()) {
            binding.llWorldGeoResults.addView(TextView(this).apply {
                text = "No matching countries. Try another country, capital, language, or region."
                setTextColor(Color.WHITE)
                textSize = 17f
                setPadding(dp(14), dp(18), dp(14), dp(18))
            })
            return
        }

        visibleCountries.forEach { country ->
            binding.llWorldGeoResults.addView(createCountryRow(country))
        }
        if (visibleCountries.size < matches.size) {
            binding.llWorldGeoResults.addView(TextView(this).apply {
                text = "Show ${minOf(PAGE_SIZE, matches.size - visibleCountries.size)} more countries"
                setTextColor(Color.WHITE)
                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = android.view.Gravity.CENTER
                setPadding(dp(14), dp(14), dp(14), dp(14))
                isClickable = true
                isFocusable = true
                setBackgroundColor(Color.parseColor("#5533B5E5"))
                setOnClickListener {
                    renderCountries(queryText, itemLimit + PAGE_SIZE)
                }
            })
        }
    }

    private fun createCountryRow(country: JSONObject): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#38202020"))
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { showCountryDetails(country) }
        }

        row.addView(TextView(this).apply {
            text = flagEmoji(country.optString("iso2"))
            textSize = 30f
            setPadding(0, 0, dp(12), 0)
            contentDescription = "${country.optString("name")} flag"
        })

        val textContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        textContainer.addView(TextView(this).apply {
            text = country.optString("name")
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        textContainer.addView(TextView(this).apply {
            val capital = country.optString("capital", "").ifBlank { "Capital not listed" }
            val continent = country.optString("continent", "").ifBlank { "Region not listed" }
            text = "$capital • $continent"
            setTextColor(Color.parseColor("#D0D8FF"))
            textSize = 14f
            setPadding(0, dp(3), 0, 0)
        })
        row.addView(textContainer)
        return row
    }

    private fun showCountryDetails(country: JSONObject) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(18))
        }
        listOf(
            "Continent" to country.opt("continent"),
            "Capital" to country.opt("capital"),
            "Official language(s)" to country.opt("official_language"),
            "Major languages (selection)" to country.opt("major_languages"),
            "Peoples / ethnic groups" to country.opt("peoples"),
            "Foods" to country.opt("foods"),
            "Animals" to country.opt("animals"),
            "States / administrative divisions" to country.opt("states"),
            "Leaders listed in supplied data" to country.opt("leaders"),
            "Additional leaders" to country.opt("other_leaders")
        ).forEach { (label, value) ->
            addDetailSection(content, label, value)
        }

        val notes = listOf(
            country.optString("languages_note", "").trim(),
            country.optString("note", "").trim()
        ).filter(String::isNotEmpty).joinToString("\n")
        if (notes.isNotEmpty()) {
            addDetailSection(content, "Dataset notes", notes)
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(480)
            )
        }
        AlertDialog.Builder(this)
            .setTitle("${flagEmoji(country.optString("iso2"))} ${country.optString("name")}")
            .setView(scrollView)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun addDetailSection(parent: LinearLayout, label: String, value: Any?) {
        val formatted = formatGeoValue(value)
        parent.addView(TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#80D8FF"))
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(3))
        })
        parent.addView(TextView(this).apply {
            text = formatted.ifBlank { "Not included in the supplied data." }
            setTextColor(Color.WHITE)
            textSize = 15f
            setLineSpacing(dp(2).toFloat(), 1f)
            setTextIsSelectable(true)
        })
    }

    private fun formatGeoValue(value: Any?): String = when (value) {
        null, JSONObject.NULL -> ""
        is JSONArray -> (0 until value.length())
            .map { formatGeoValue(value.opt(it)) }
            .filter(String::isNotBlank)
            .joinToString("\n") { "• $it" }
        is JSONObject -> {
            val parts = mutableListOf<String>()
            val name = value.optString("name", "").trim()
            if (name.isNotEmpty()) parts.add(name)
            val keys = value.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key == "name") continue
                val detail = formatGeoValue(value.opt(key))
                if (detail.isNotBlank()) {
                    parts.add("${key.replace('_', ' ').replaceFirstChar { it.uppercase() }}: $detail")
                }
            }
            parts.joinToString(" • ")
        }
        else -> value.toString().trim()
    }

    private fun flagEmoji(code: String): String {
        val normalizedCode = code.uppercase(Locale.ROOT)
        if (!normalizedCode.matches(Regex("[A-Z]{2}"))) return ""
        return normalizedCode.map { letter ->
            String(Character.toChars(0x1F1E6 + letter.code - 'A'.code))
        }.joinToString("")
    }

    private fun normalizeForSearch(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace("\\p{M}+".toRegex(), "")

    private fun showLoadError(message: String) {
        binding.tvWorldGeoCount.text = "The offline geography data could not be loaded."
        binding.llWorldGeoResults.removeAllViews()
        binding.llWorldGeoResults.addView(TextView(this).apply {
            text = "Could not load country data: $message"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(dp(14), dp(18), dp(14), dp(18))
        })
        Toast.makeText(this, "Could not load offline World Geo data.", Toast.LENGTH_LONG).show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val GEOGRAPHY_ASSET = "world_geo_countries.json"
        private const val PAGE_SIZE = 40
    }
}
