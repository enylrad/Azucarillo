package es.enylrad.azucarillo.core.common.version

/**
 * The numeric parts of a version name: "v1.10.0" -> [1, 10, 0]. A part that doesn't start with a
 * digit counts as 0, so pre-release suffixes never make a version look newer.
 */
fun versionNumbers(name: String): List<Int> =
    name.trim()
        .removePrefix("v")
        .split('.')
        .map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }

/**
 * Whether [remote] is a later version than [current], compared part by part as numbers
 * (so 1.10.0 is newer than 1.9.0, which a plain string comparison gets wrong).
 */
fun isNewer(remote: String, current: String): Boolean {
    val a = versionNumbers(remote)
    val b = versionNumbers(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}
