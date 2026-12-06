package com.bgaudio.recorder

import android.content.Context

object PlaybackResumeStore {

    private const val PREFS = "recdio_playback_resume"

    fun savePosition(context: Context, uriString: String, positionMs: Long) {
        if (uriString.isBlank() || positionMs < 3000L) return
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong("pos_$uriString", positionMs)
            .apply()
    }

    fun getPosition(context: Context, uriString: String): Long {
        if (uriString.isBlank()) return 0L
        return context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("pos_$uriString", 0L)
    }

    fun clearPosition(context: Context, uriString: String) {
        if (uriString.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove("pos_$uriString")
            .apply()
    }

    fun saveHighScore(context: Context, gameKey: String, score: Int) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prev = prefs.getInt("best_$gameKey", 0)
        if (score > prev) {
            prefs.edit().putInt("best_$gameKey", score).apply()
        }
    }

    fun getHighScore(context: Context, gameKey: String): Int {
        return context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("best_$gameKey", 0)
    }
}
