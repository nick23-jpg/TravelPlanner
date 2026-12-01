package com.travelplanner.logic

// FR-1.7: every trip gets a cover photo. If the user hasn't picked one, the destination's words
// are matched against these keywords; anything unknown gets the beach photo.
data class PhotoOption(val key: String, val label: String, val keywords: List<String>)

object PhotoMatcher {

    const val FALLBACK = "beach"

    val options = listOf(
        PhotoOption("toronto", "Toronto skyline", listOf("toronto", "canada", "ontario", "montreal", "vancouver", "ottawa", "st. john's", "st johns", "newfoundland")),
        PhotoOption("newyork", "New York", listOf("new york", "nyc", "manhattan", "brooklyn", "usa", "united states")),
        PhotoOption("london", "London", listOf("london", "england", "uk", "united kingdom", "britain", "scotland")),
        PhotoOption("barcelona", "Barcelona", listOf("barcelona", "spain", "madrid", "seville")),
        PhotoOption("venice", "Venice", listOf("venice", "venezia", "italy", "rome", "florence", "milan")),
        PhotoOption("berlin", "Berlin", listOf("berlin", "germany", "munich", "hamburg")),
        PhotoOption("kyoto", "Kyoto", listOf("kyoto", "japan", "tokyo", "osaka")),
        PhotoOption("beijing", "Beijing", listOf("beijing", "china", "shanghai")),
        PhotoOption("bali", "Bali", listOf("bali", "indonesia", "ubud", "denpasar")),
        PhotoOption("rio", "Rio de Janeiro", listOf("rio", "brazil", "janeiro", "sao paulo")),
        PhotoOption("doha", "Doha", listOf("doha", "qatar", "dubai", "uae", "abu dhabi")),
        PhotoOption(FALLBACK, "Beach", listOf("beach", "island", "resort", "caribbean", "hawaii", "cancun", "jamaica"))
    )

    fun match(destination: String): String {
        val text = destination.lowercase()
        return options.firstOrNull { option -> option.keywords.any { word -> containsWord(text, word) } }?.key ?: FALLBACK
    }

    // The photo to show: the one the user picked, otherwise the matched one.
    fun photoFor(coverPhoto: String?, destination: String): String =
        coverPhoto?.takeIf { key -> options.any { it.key == key } } ?: match(destination)

    fun labelFor(key: String): String = options.firstOrNull { it.key == key }?.label ?: key

    // "rio" should match "Rio de Janeiro" but not "Ontario".
    private fun containsWord(text: String, word: String): Boolean =
        Regex("(^|[^a-z])" + Regex.escape(word) + "($|[^a-z])").containsMatchIn(text)
}
