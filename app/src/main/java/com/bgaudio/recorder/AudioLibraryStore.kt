package com.bgaudio.recorder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AudioLibraryStore {

    private const val PREFS_NAME = "audio_library_prefs"
    private const val KEY_RECENTS = "recents_json"
    private const val KEY_FAVORITES = "favorites_set"
    private const val KEY_PLAYLISTS = "playlists_json"
    private const val MAX_RECENTS = 50

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun addRecent(context: Context, uriString: String) {
        val list = getRecents(context).toMutableList()
        list.remove(uriString)
        list.add(0, uriString)
        if (list.size > MAX_RECENTS) {
            list.subList(MAX_RECENTS, list.size).clear()
        }
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_RECENTS, arr.toString()).apply()
    }

    fun getRecents(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    fun getFavorites(context: Context): Set<String> {
        return prefs(context).getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    fun isFavorite(context: Context, uriString: String): Boolean {
        return getFavorites(context).contains(uriString)
    }

    fun toggleFavorite(context: Context, uriString: String): Boolean {
        val set = getFavorites(context).toMutableSet()
        val nowFavorite = if (set.contains(uriString)) {
            set.remove(uriString)
            false
        } else {
            set.add(uriString)
            true
        }
        prefs(context).edit().putStringSet(KEY_FAVORITES, set).apply()
        return nowFavorite
    }

    fun getPlaylists(context: Context): LinkedHashMap<String, MutableList<String>> {
        val result = linkedMapOf<String, MutableList<String>>()
        val raw = prefs(context).getString(KEY_PLAYLISTS, null) ?: return result
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                val arr = obj.getJSONArray(name)
                val uris = MutableList(arr.length()) { idx -> arr.getString(idx) }
                result[name] = uris
            }
        }
        return result
    }

    private fun savePlaylists(context: Context, map: Map<String, List<String>>) {
        val obj = JSONObject()
        for ((name, uris) in map) {
            val arr = JSONArray()
            uris.forEach { arr.put(it) }
            obj.put(name, arr)
        }
        prefs(context).edit().putString(KEY_PLAYLISTS, obj.toString()).apply()
    }

    fun createPlaylist(context: Context, name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val map = getPlaylists(context)
        if (map.containsKey(trimmed)) return false
        map[trimmed] = mutableListOf()
        savePlaylists(context, map)
        return true
    }

    fun deletePlaylist(context: Context, name: String) {
        val map = getPlaylists(context)
        map.remove(name)
        savePlaylists(context, map)
    }

    fun addToPlaylist(context: Context, playlistName: String, uriString: String) {
        val map = getPlaylists(context)
        val list = map.getOrPut(playlistName) { mutableListOf() }
        if (!list.contains(uriString)) {
            list.add(uriString)
            savePlaylists(context, map)
        }
    }

    fun removeFromPlaylist(context: Context, playlistName: String, uriString: String) {
        val map = getPlaylists(context)
        map[playlistName]?.remove(uriString)
        savePlaylists(context, map)
    }
}
