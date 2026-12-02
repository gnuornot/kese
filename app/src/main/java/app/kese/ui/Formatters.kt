package app.kese.ui

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    val TR: Locale = Locale.forLanguageTag("tr-TR")
    private val TIME = DateTimeFormatter.ofPattern("HH:mm", TR)
    private val LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy EEEE", TR)
    private val DAY_NAME = DateTimeFormatter.ofPattern("EEEE", TR)
    private val MONTH_NAME = DateTimeFormatter.ofPattern("LLLL", TR)

    fun time(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime().format(TIME)

    fun longDate(date: LocalDate): String = date.format(LONG_DATE)

    /** "Aralık" */
    fun monthName(month: YearMonth): String = month.format(MONTH_NAME).replaceFirstChar { it.titlecase(TR) }

    /** "Bugün", "Dün", "Yarın" ya da gün adı. */
    fun relativeDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Bugün"
        today.minusDays(1) -> "Dün"
        today.plusDays(1) -> "Yarın"
        else -> date.format(DAY_NAME).replaceFirstChar { it.titlecase(TR) }
    }

    fun dayBounds(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> =
        date.atStartOfDay(zone).toInstant().toEpochMilli() to
            date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
}
