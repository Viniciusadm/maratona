package com.archieapps.maratona.core.cache

import android.content.Context

class LayoutHints(context: Context) {
    private val prefs = context.getSharedPreferences("layout_hints", Context.MODE_PRIVATE)

    fun count(key: String): Int = prefs.getInt(key, 0)

    fun remember(key: String, value: Int) {
        if (prefs.getInt(key, -1) != value) prefs.edit().putInt(key, value).apply()
    }
}
