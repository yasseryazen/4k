package com.ys.neo4kglass

import android.content.Context
import org.json.JSONObject

/** Local library state is scoped to a hashed account identifier; no password or stream URL is stored. */
class LibraryStore(context:Context) {
    private val prefs = context.getSharedPreferences("ys_library_v2", Context.MODE_PRIVATE)
    fun favorites(profile:String):Set<String> = prefs.getStringSet("$profile:favorites", emptySet()).orEmpty().toSet()
    fun history(profile:String):Map<String,Long> = runCatching {
        val json=JSONObject(prefs.getString("$profile:history", "{}") ?: "{}")
        json.keys().asSequence().associateWith { json.optLong(it).coerceAtLeast(0L) }
    }.getOrDefault(emptyMap())
    fun saveFavorites(profile:String, favorites:Set<String>) { prefs.edit().putStringSet("$profile:favorites",favorites.toSet()).apply() }
    fun saveHistory(profile:String, history:Map<String,Long>) {
        val json=JSONObject(); history.forEach { (key,value)->json.put(key,value.coerceAtLeast(0L)) }
        prefs.edit().putString("$profile:history",json.toString()).apply()
    }
    fun clear(profile:String){prefs.edit().remove("$profile:favorites").remove("$profile:history").apply()}
}
