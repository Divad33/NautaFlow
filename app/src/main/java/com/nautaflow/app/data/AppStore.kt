package com.nautaflow.app.data

import android.content.Context

/** Small local-only store. Passwords are deliberately never persisted. */
class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("nautaflow_local", Context.MODE_PRIVATE)

    fun accounts(): List<String> = prefs.getStringSet("accounts", emptySet())?.toList()?.sorted() ?: emptyList()
    fun addAccount(value: String) {
        val clean = value.trim().lowercase()
        if (clean.isBlank()) return
        prefs.edit().putStringSet("accounts", (accounts() + clean).toSet()).apply()
    }
    fun removeAccount(value: String) { prefs.edit().putStringSet("accounts", accounts().filterNot { it == value }.toSet()).apply() }

    fun history(): List<String> = prefs.getString("history", "")!!.split('\n').filter { it.isNotBlank() }
    fun addHistory(entry: String) {
        val updated = (listOf(entry) + history()).take(30)
        prefs.edit().putString("history", updated.joinToString("\n")).apply()
    }
}
