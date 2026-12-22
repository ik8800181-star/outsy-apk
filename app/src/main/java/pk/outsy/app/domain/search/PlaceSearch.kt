package pk.outsy.app.domain.search

import java.util.Locale

object PlaceSearch {
    const val ALL = "All Cities"
    private val spaces = Regex("[\\s\\p{Z}]+")
    fun clean(value: String) = value.trim().replace(spaces, " ")
    fun unrestricted(value: String) = value.isBlank() || clean(value).equals(ALL, true)
    private fun canonical(s: String) = clean(s).lowercase(Locale.ROOT)
        .replace("nowshehra", "nowshera").replace("peshawer", "peshawar")
    fun matches(city: String, venue: String, selected: String): Boolean {
        if (unrestricted(selected)) return true
        val place = canonical(selected)
        return canonical(city).contains(place) || canonical(venue).contains(place)
    }
    private fun oneTypo(a: String, b: String): Boolean {
        if (b.length < 4 || kotlin.math.abs(a.length - b.length) > 1) return false
        if (a.length == b.length) return a.indices.count { a[it] != b[it] } <= 1
        val longer = if (a.length > b.length) a else b
        val shorter = if (a.length > b.length) b else a
        return longer.indices.any { longer.removeRange(it, it + 1) == shorter }
    }
    fun suggestions(cities: List<String>, typed: String): List<String> {
        val term = if (unrestricted(typed)) "" else clean(typed)
        return cities.map(::clean).filter { !unrestricted(it) && (canonical(it).contains(canonical(term)) || oneTypo(canonical(it), canonical(term))) }
            .distinctBy { it.lowercase(Locale.ROOT) }.sortedByDescending { it.startsWith(term, true) }.take(5)
    }
}
