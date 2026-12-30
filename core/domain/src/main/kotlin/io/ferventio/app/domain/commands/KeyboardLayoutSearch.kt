package io.ferventio.app.domain

private const val EN_KEYS = "`qwertyuiop[]asdfghjkl;'zxcvbnm,./~QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>?"
private const val RU_KEYS = "ёйцукенгшщзхъфывапролджэячсмитьбю.ЁЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ,"

// Keep native matches and the original draft intact. Punctuation depends on the typing direction.
fun <T> searchWithLayoutFallback(query: String, search: (String) -> List<T>): List<T> {
    val direct = search(query)
    if (direct.isNotEmpty() || query.length < 2) return direct
    val alternate = swapKeyboardLayout(query)
    return if (alternate == query) direct else search(alternate)
}

fun swapKeyboardLayout(query: String): String {
    val russian = query.any { it.isLetter() && it in RU_KEYS }
    if (!russian && query.none { it.isLetter() && it in EN_KEYS }) return query
    val from = if (russian) RU_KEYS else EN_KEYS
    val to = if (russian) EN_KEYS else RU_KEYS
    return buildString(query.length) {
        for (char in query) {
            val index = from.indexOf(char)
            append(if (index < 0) char else to[index])
        }
    }
}
