package com.bgaudio.recorder

import android.content.Context
import org.json.JSONArray
import java.util.Locale

object TriviaQuestionBank {

    private val punctuation = Regex("[^\\p{L}\\p{N}]+")

    fun load(context: Context, existing: List<QuizQuestion>): List<QuizQuestion> {
        val json = context.assets.open("trivia_supplement.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val imported = JSONArray(json)
        val result = ArrayList<QuizQuestion>(existing.size + imported.length())
        val seen = HashSet<String>()

        fun add(question: QuizQuestion) {
            require(question.question.isNotBlank()) { "Trivia question must not be blank." }
            require(question.options.size == 4 && question.options.all { it.isNotBlank() }) {
                "Each trivia question must have four non-blank options: ${question.question}"
            }
            require(question.correctIndex in question.options.indices) {
                "Trivia answer index is invalid: ${question.question}"
            }

            val key = punctuation.replace(question.question.lowercase(Locale.ROOT), " ").trim()
            if (seen.add(key)) result.add(question)
        }

        existing.forEach(::add)
        for (index in 0 until imported.length()) {
            val item = imported.getJSONObject(index)
            val optionsJson = item.getJSONArray("options")
            val options = List(optionsJson.length()) { optionsJson.getString(it) }
            add(
                QuizQuestion(
                    question = item.getString("question"),
                    options = options,
                    correctIndex = item.getInt("correctIndex")
                )
            )
        }

        return result
    }
}
