package pk.outsy.app.domain.recommendation

data class GroupBreak(val start: Int, val end: Int) {
    val minutes get() = end - start
    companion object {
        // Each line represents one person's PKT availability on the selected day.
        fun common(input: String): GroupBreak? {
            val format = Regex("""([01]?\d|2[0-3]):([0-5]\d)\s*[-–]\s*([01]?\d|2[0-3]):([0-5]\d)""")
            var first = 0
            var last = 1440
            val lines = input.lines().filter { it.isNotBlank() }
            if (lines.size < 2) return null
            for (line in lines) {
                val parts = format.matchEntire(line.trim())?.groupValues ?: return null
                first = maxOf(first, parts[1].toInt() * 60 + parts[2].toInt())
                last = minOf(last, parts[3].toInt() * 60 + parts[4].toInt())
            }
            return if (last > first) GroupBreak(first, last) else null
        }
    }
}
