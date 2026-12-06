package fr.prlive.shared.util

private val ACCENTS = mapOf(
    'à' to "a", 'á' to "a", 'â' to "a", 'ã' to "a", 'ä' to "a", 'å' to "a", 'æ' to "ae",
    'ç' to "c", 'č' to "c", 'ć' to "c", 'ď' to "d",
    'è' to "e", 'é' to "e", 'ê' to "e", 'ë' to "e", 'ě' to "e",
    'ì' to "i", 'í' to "i", 'î' to "i", 'ï' to "i", 'ł' to "l", 'ñ' to "n", 'ň' to "n",
    'ò' to "o", 'ó' to "o", 'ô' to "o", 'õ' to "o", 'ö' to "o", 'ø' to "o", 'œ' to "oe",
    'ř' to "r", 'š' to "s", 'ś' to "s", 'ß' to "ss", 'ť' to "t",
    'ù' to "u", 'ú' to "u", 'û' to "u", 'ü' to "u", 'ů' to "u", 'ý' to "y", 'ÿ' to "y", 'ž' to "z", 'ź' to "z", 'ż' to "z",
)

private val SEPARATORS = Regex("""[\s.,;:'’()/-]+""")

/** Lowercase [text] without accents: "Genève" -> "geneve". */
fun searchKey(text: String): String = buildString(text.length) {
    text.lowercase().forEach { char -> ACCENTS[char]?.let(::append) ?: append(char) }
}

/** True when every word of [query] appears in one of [texts], ignoring case, accents and punctuation; always true for a blank query. */
fun matchesSearch(query: String, vararg texts: String?): Boolean {
    val words = searchKey(query).split(SEPARATORS).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val haystack = texts.filterNotNull().joinToString(" ") { searchKey(it) }
    return words.all { it in haystack }
}
