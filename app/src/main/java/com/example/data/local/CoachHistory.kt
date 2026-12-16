package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.map

private val Context.coachStore by preferencesDataStore(name = "outsy_coach_history")

class CoachHistory(context: Context, userId: String, demo: Boolean) {
    private val app = context.applicationContext
    private val key = stringSetPreferencesKey((if (demo) "demo:" else "user:") + userId)

    val records = app.coachStore.data.map { it[key].orEmpty() }

    suspend fun complete(taskId: String, day: String = today()) {
        app.coachStore.edit { prefs ->
            val updated = prefs[key].orEmpty() + (day + "|" + taskId)
            prefs[key] = updated.sortedDescending().take(1000).toSet()
        }
    }

    companion object {
        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun completedOn(records: Set<String>, day: String): Set<String> =
            records.filter { it.startsWith(day + "|") }.map { it.substringAfter("|") }.toSet()
    }
}
