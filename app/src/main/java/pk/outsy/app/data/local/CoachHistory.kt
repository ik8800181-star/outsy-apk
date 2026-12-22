package pk.outsy.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import pk.outsy.app.domain.quest.FreeTimeCoach
import java.util.Calendar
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

    private val totalKey = intPreferencesKey("points:" + key.name)
    data class Progress(val records: Set<String>, val total: Int)
    val progress = app.coachStore.data.map { prefs ->
        val records = prefs[key].orEmpty()
        Progress(records, prefs[totalKey] ?: points(records))
    }

    suspend fun complete(taskId: String, checked: Set<Int>, day: String): Boolean {
        val task = FreeTimeCoach.tasks.single { it.id == taskId }
        require(checked == task.steps.indices.toSet())
        var added = false
        app.coachStore.edit { prefs ->
            check(day == today())
            val original = prefs[key].orEmpty()
            val updated = original + (day + "|" + taskId)
            added = updated.size > original.size
            if (added) prefs[totalKey] = (prefs[totalKey] ?: points(original)) + task.points
            prefs[key] = updated.sortedDescending().take(1000).toSet()
        }
        return added
    }

    companion object {
        fun recentDays(end: Date = Date()): List<String> {
            val date = Calendar.getInstance().apply { time = end }
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return List(7) {
                format.format(date.time).also { date.add(Calendar.DAY_OF_MONTH, -1) }
            }
        }

        fun points(records: Set<String>, days: Collection<String>? = null): Int =
            records.filter { days == null || it.substringBefore("|") in days }.sumOf { entry ->
                val id = entry.substringAfter("|", "")
                FreeTimeCoach.tasks.find { it.id == id }?.points ?: 0
            }
        fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        fun completedOn(records: Set<String>, day: String): Set<String> =
            records.filter { it.startsWith(day + "|") }.map { it.substringAfter("|") }.toSet()
    }
}
