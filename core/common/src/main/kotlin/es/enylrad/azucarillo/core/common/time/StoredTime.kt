package es.enylrad.azucarillo.core.common.time

import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/** The text a date and time is saved as in files, the database and preferences: ISO, to the second. */
fun LocalDateTime.toStoredText(): String = withNano(0).toString()

/** Reads text saved by [toStoredText] back; null when it isn't a date and time, as in a damaged file. */
fun String.toStoredDateTime(): LocalDateTime? = try {
    LocalDateTime.parse(this)
} catch (_: DateTimeParseException) {
    null
}
