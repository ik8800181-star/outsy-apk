package pk.outsy.app.domain.recommendation

import pk.outsy.app.domain.model.*
import java.text.SimpleDateFormat
import java.text.ParsePosition
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class FreeTimeIdea(val title: String, val category: ActivityCategory, val minutes: Int, val steps: String)

/** Separate self-directed ideas from event records. Pakistan local time for the current launch market. */
object FreeTimePlans {
    private val zone = TimeZone.getTimeZone("Asia/Karachi")
    private fun parse(value: String, pattern: String): Long? {
        val format = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false; timeZone = zone }
        val position = ParsePosition(0)
        return format.parse(value, position)?.time?.takeIf { position.index == value.length }
    }
    private fun dayString(epoch: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }.format(epoch)
    fun day(offset: Int = 0, reference: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(zone).apply { timeInMillis = reference; add(Calendar.DAY_OF_YEAR, offset) }
        return dayString(cal.timeInMillis)
    }

    fun eventDay(activity: OutsyActivity): String {
        val date = activity.date.trim()
        return when (date.lowercase(Locale.US)) {
            "today" -> day(0, activity.createdAtEpochMs)
            "tomorrow" -> day(1, activity.createdAtEpochMs)
            else -> date
        }
    }

    fun matchesDate(activity: OutsyActivity, filter: String, now: Long = System.currentTimeMillis()): Boolean {
        if (filter == "Any Date") return true
        if (filter == "Weekend") {
            val calendar = Calendar.getInstance(zone).apply { timeInMillis = now }
            val dayNumber = calendar.get(Calendar.DAY_OF_WEEK)
            val untilSaturday = Calendar.SATURDAY - dayNumber
            val event = eventDay(activity)
            return if (dayNumber == Calendar.SUNDAY) event == day(0, now)
                else event == day(untilSaturday, now) || event == day(untilSaturday + 1, now)
        }
        if (activity.isDemo && activity.date.equals(filter, true)) return true
        val date = eventDay(activity)
        val epoch = parse(date, "yyyy-MM-dd") ?: return date.equals(filter, true)
        return when (filter) {
            "Today" -> date == day(0, now)
            "Tomorrow" -> date == day(1, now)
            else -> date == filter || SimpleDateFormat("EEEE", Locale.US).apply { timeZone = zone }.format(epoch).equals(filter, true)
        }
    }

    fun start(date: String, time: String): Long? {
        val value = "$date ${time.trim()}"
        return parse(value, "yyyy-MM-dd h:mm a") ?: parse(value, "yyyy-MM-dd HH:mm")
    }

    fun past(activity: OutsyActivity, now: Long = System.currentTimeMillis()): Boolean {
        if (activity.isDemo) return false
        val start = start(eventDay(activity), activity.time) ?: return false
        return start + activity.durationMinutes * 60_000L <= now
    }

    fun fitsWindow(activity: OutsyActivity, availableMinutes: Int, now: Long = System.currentTimeMillis()): Boolean {
        if (availableMinutes <= 0 || activity.durationMinutes <= 0) return false
        val start = start(eventDay(activity), activity.time) ?: return false
        return start >= now && start + activity.durationMinutes * 60_000L <= now + availableMinutes * 60_000L
    }
    /** A complete event must start and finish inside the selected free-time window. */
    fun fitsSelectedWindow(activity: OutsyActivity, query: ImFreeQuery, now: Long = System.currentTimeMillis()): Boolean {
        val windowStart = query.startAtEpochMs ?: now
        if (query.availableMinutes <= 0 || activity.durationMinutes <= 0) return false
        val eventStart = start(eventDay(activity), activity.time) ?: return false
        return eventStart >= maxOf(windowStart, now) + query.travelMinutes * 60000L &&
            eventStart + activity.durationMinutes * 60_000L <= windowStart + (query.availableMinutes - query.travelMinutes) * 60_000L
    }

    fun mismatch(event: OutsyActivity, query: ImFreeQuery, now: Long): String {
        val from = query.startAtEpochMs ?: now
        val start = start(eventDay(event), event.time) ?: return "Check start time"
        return when {
            event.spotsLeft == 0 -> "Full"
            start < from -> "Starts before your break"
            start >= from + query.availableMinutes * 60000L -> "Starts after your break"
            start + event.durationMinutes * 60000L > from + query.availableMinutes * 60000L -> "Ends after your break"
            start < maxOf(now, from) + query.travelMinutes * 60000L || start + event.durationMinutes * 60000L > from + (query.availableMinutes - query.travelMinutes) * 60000L -> "Allow more travel time · earliest arrival ${formatWindow(maxOf(now, from) + query.travelMinutes * 60000L)}, leave by ${formatWindow(from + (query.availableMinutes - query.travelMinutes) * 60000L)}"
            event.estimatedCostPkr > query.maxBudgetPkr -> "Above your budget by PKR ${event.estimatedCostPkr - query.maxBudgetPkr}"
            query.matchEnergy && event.energyLevel != query.energyLevel -> "Different energy level"
            query.environmentType != EnvironmentType.EITHER && (query.environmentType == EnvironmentType.OUTDOOR) != event.isOutdoor -> "Different setting"
            else -> "Check group preferences"
        }
    }

    fun formatWindow(epoch: Long): String =
        SimpleDateFormat("EEE, d MMM · h:mm a", Locale.US).apply { timeZone = zone }.format(epoch)

    fun ideas(query: ImFreeQuery): List<FreeTimeIdea> {
        if (query.availableMinutes < 15 || query.maxBudgetPkr < 0) return emptyList()
        val minutes = query.availableMinutes.coerceAtMost(60)
        val group = query.socialPreference == SocialPreference.SOCIAL
        val indoor = query.environmentType != EnvironmentType.OUTDOOR
        val outdoor = query.environmentType != EnvironmentType.INDOOR
        val ideas = mutableListOf<FreeTimeIdea>()
        fun add(title: String, category: ActivityCategory, steps: String) { ideas += FreeTimeIdea(title, category, minutes, steps) }
        if (indoor) when (query.energyLevel) {
            EnergyLevel.LOW -> add(if (group) "Reading discussion" else "Quiet reading break", ActivityCategory.BOOK_CLUBS, "Choose a book or article you have; read, note three takeaways, then reflect or discuss.")
            EnergyLevel.MEDIUM -> add(if (group) "Creative challenge with a friend" else "Creative reset", ActivityCategory.SKETCHING, "Gather paper or a phone, choose a subject, sketch in short rounds and review your work.")
            EnergyLevel.HIGH -> add("At-home movement session", ActivityCategory.GYM, "Clear a safe space, warm up, choose movements at your own pace, then cool down.")
        }
        if (outdoor) when (query.energyLevel) {
            EnergyLevel.LOW -> add("Mindful outdoor break", ActivityCategory.PHOTOGRAPHY, "Choose a familiar safe route, notice details and capture a few photos; return before your time is up.")
            EnergyLevel.MEDIUM -> add(if (group) "Invite a friend for a walk" else "Explore on foot", ActivityCategory.CITY_EXPLORATION, "Pick a familiar safe public route, leave time for the return, and take a short break.")
            EnergyLevel.HIGH -> add("Practice your own skills", ActivityCategory.FOOTBALL, "Use equipment already available, choose a safe permitted space, warm up, practise and finish with a cool-down.")
        }
        return ideas.sortedByDescending { idea -> query.selectedInterests.any { interest -> idea.category.displayName.contains(interest, true) || idea.title.contains(interest, true) } }
    }
}
