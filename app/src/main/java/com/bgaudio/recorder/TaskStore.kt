package com.bgaudio.recorder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class PlannerTask(
    val id: Long,
    val title: String,
    val notes: String,
    val dueAtMs: Long,
    val done: Boolean
)

object TaskStore {
    private const val name = "bg_audio_tasks"

    fun load(context: Context): MutableList<PlannerTask> {
        val raw = context.getSharedPreferences(name, Context.MODE_PRIVATE).getString("tasks", "[]") ?: "[]"
        val result = mutableListOf<PlannerTask>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            result += PlannerTask(
                o.optLong("id"),
                o.optString("title"),
                o.optString("notes"),
                o.optLong("dueAtMs"),
                o.optBoolean("done")
            )
        }
        return result.sortedByDescending { it.dueAtMs }.toMutableList()
    }

    fun save(context: Context, tasks: List<PlannerTask>) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("notes", task.notes)
                put("dueAtMs", task.dueAtMs)
                put("done", task.done)
            })
        }
        context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            .putString("tasks", array.toString())
            .apply()
    }
}
