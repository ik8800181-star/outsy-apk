package pk.outsy.app.domain.search

import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.OutsyActivity
import java.text.Normalizer
import java.util.Locale

/**
 * Search across activity details and category vocabulary, not only the exact title.
 * Every query token must match; a one-character typo is tolerated for longer words.
 */
object ActivitySearch {
    private val categoryKeywords = mapOf(
        ActivityCategory.CRICKET to listOf("tape ball", "tapeball", "batting", "bowling", "wicket", "pitch", "match"),
        ActivityCategory.FOOTBALL to listOf("soccer", "futsal", "goal", "kickabout"),
        ActivityCategory.BASKETBALL to listOf("hoops", "court"),
        ActivityCategory.BADMINTON to listOf("shuttle", "racket", "doubles"),
        ActivityCategory.TENNIS to listOf("racket", "court"),
        ActivityCategory.RUNNING to listOf("jogging", "5k", "marathon"),
        ActivityCategory.CYCLING to listOf("biking", "bike", "ride"),
        ActivityCategory.HIKING to listOf("trek", "trekking", "trail", "walk"),
        ActivityCategory.GYM to listOf("workout", "fitness", "weights"),
        ActivityCategory.YOGA to listOf("meditation", "breathwork", "stretch"),
        ActivityCategory.BOARD_GAMES to listOf("chess", "catan", "cards", "tabletop"),
        ActivityCategory.CAFE_MEETUPS to listOf("coffee", "chai", "cafe"),
        ActivityCategory.FOOD_EXPLORATION to listOf("food", "restaurant", "street food", "tasting"),
        ActivityCategory.PHOTOGRAPHY to listOf("photo", "camera", "photowalk", "photo walk"),
        ActivityCategory.PAINTING to listOf("art", "drawing", "canvas"),
        ActivityCategory.SKETCHING to listOf("drawing", "art"),
        ActivityCategory.MUSIC to listOf("singing", "guitar", "jam", "concert"),
        ActivityCategory.BOOK_CLUBS to listOf("reading", "books", "literature"),
        ActivityCategory.CODING_MEETUPS to listOf("programming", "developer", "software", "tech"),
        ActivityCategory.WORKSHOPS to listOf("class", "training", "hands-on"),
        ActivityCategory.LANGUAGE_EXCHANGE to listOf("languages", "conversation", "speaking"),
        ActivityCategory.CITY_EXPLORATION to listOf("sightseeing", "city walk", "heritage", "tour")
    )

    fun matches(activity: OutsyActivity, query: String): Boolean {
        val tokens = normalize(query).split(' ').filter(String::isNotBlank)
        if (tokens.isEmpty()) return true

        val keywords = categoryKeywords[activity.category].orEmpty()
        val searchable = normalize(
            listOf(
                activity.title,
                activity.description,
                activity.venue,
                activity.city,
                activity.category.displayName,
                activity.category.name,
                activity.category.group.label,
                activity.hostName,
                activity.hostUsername,
                keywords.joinToString(" ")
            ).joinToString(" ")
        )
        val words = searchable.split(' ').filter(String::isNotBlank).toSet()

        return tokens.all { token ->
            token in words ||
                words.any { word -> word.startsWith(token) } ||
                (token.length >= 5 && words.any { word -> editDistanceAtMostOne(token, word) })
        }
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    private fun editDistanceAtMostOne(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                edits++
                if (edits > 1) return false
                if (a.length > b.length) i++ else if (b.length > a.length) j++ else {
                    i++
                    j++
                }
            }
        }
        if (i < a.length || j < b.length) edits++
        return edits <= 1
    }
}
