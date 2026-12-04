package es.enylrad.azucarillo.core.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import es.enylrad.azucarillo.core.ui.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** A clock time as the app's language writes it: `21:05` in Spanish, `9:05 PM` in English. */
@Composable
fun timeLabel(time: TemporalAccessor): String {
    val locale = appLocale()
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    return formatter.format(time)
}

/** "Today", "Yesterday" or the date as the app's language writes it. */
@Composable
fun dayLabel(day: LocalDate, today: LocalDate): String {
    val locale = appLocale()
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    return when (day) {
        today -> stringResource(R.string.day_today)
        today.minusDays(1) -> stringResource(R.string.day_yesterday)
        else -> formatter.format(day)
    }
}

/** The language the app shows now, which follows Android's per-app setting while the screen is alive. */
@Composable
private fun appLocale(): Locale = LocalConfiguration.current.locales[0]
