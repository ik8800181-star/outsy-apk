package com.example.domain.search

import java.util.Locale

object PlaceSearch {
    const val ALL = "All Cities"
    private val spaces = Regex("[\\s\\p{Z}]+")
    fun clean(value: String) = value.trim().replace(spaces, " ")
    fun unrestricted(value: String) = value.isBlank() || clean(value).equals(ALL, true)
    fun matches(city: String, venue: String, selected: String): Boolean {
        if (unrestricted(selected)) return true
        val place = clean(selected)
        return clean(city).contains(place, true) || clean(venue).contains(place, true)
    }
    fun suggestions(cities: List<String>, typed: String): List<String> {
        val term = if (unrestricted(typed)) "" else clean(typed)
        return cities.map(::clean).filter { !unrestricted(it) && it.contains(term, true) }
            .distinctBy { it.lowercase(Locale.ROOT) }.sortedByDescending { it.startsWith(term, true) }.take(5)
    }
}
