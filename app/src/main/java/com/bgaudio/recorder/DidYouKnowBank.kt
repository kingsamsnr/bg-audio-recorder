package com.bgaudio.recorder

import android.content.Context
import org.json.JSONArray
import java.util.Locale

object DidYouKnowBank {

    private val introductoryPhrase = Regex("^did you know that\\s+")
    private val punctuation = Regex("[^\\p{L}\\p{N}]+")

    fun load(context: Context, existing: List<String>): List<String> {
        val json = context.assets.open("did_you_know_supplement.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val imported = JSONArray(json)
        val result = ArrayList<String>(existing.size + imported.length())
        val seen = HashSet<String>()

        fun add(fact: String) {
            require(fact.isNotBlank()) { "Do You Know facts must not be blank." }
            val normalized = fact.lowercase(Locale.ROOT).replaceFirst(introductoryPhrase, "")
            val key = punctuation.replace(normalized, " ").trim()
            if (seen.add(key)) result.add(fact)
        }

        existing.forEach(::add)
        for (index in 0 until imported.length()) {
            add(imported.getString(index))
        }

        return result
    }
}
