package com.kevshupp.kevoptimizer.data

import android.content.Context

/** Apps que "Optimizar ahora", "Liberar RAM" y el tile nunca detienen (elegidas por el usuario). */
object Exceptions {
    private const val KEY = "exceptions"
    private fun prefs(c: Context) = c.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)

    fun get(c: Context): Set<String> = prefs(c).getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun toggle(c: Context, pkg: String): Set<String> {
        val now = get(c).let { if (pkg in it) it - pkg else it + pkg }
        prefs(c).edit().putStringSet(KEY, now).apply()
        return now
    }
}
