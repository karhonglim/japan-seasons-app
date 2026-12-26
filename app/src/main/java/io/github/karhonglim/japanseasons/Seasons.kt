package io.github.karhonglim.japanseasons

import java.time.LocalDate
import java.time.MonthDay
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class Season(val label: String, val kanji: String) {
    SPRING("Spring", "春"), SUMMER("Summer", "夏"), AUTUMN("Autumn", "秋"), WINTER("Winter", "冬");

    companion object {
        fun of(month: Int) = when (month) { in 3..5 -> SPRING; in 6..8 -> SUMMER; in 9..11 -> AUTUMN; else -> WINTER }
    }
}

/** The days a season's moment typically lasts, every year. It may run past New Year. */
data class Window(val from: MonthDay, val to: MonthDay) {
    private val wraps get() = from > to

    operator fun contains(d: LocalDate): Boolean {
        val m = MonthDay.from(d)
        return if (wraps) m >= from || m <= to else m in from..to
    }

    fun touches(month: Int): Boolean {
        val first = MonthDay.of(month, 1); val last = MonthDay.of(month, YearMonth.of(2024, month).lengthOfMonth())
        return if (wraps) last >= from || first <= to else last >= from && first <= to
    }

    /** The next first day, today included. */
    fun nextStart(today: LocalDate): LocalDate =
        from.atYear(today.year).let { if (it < today) from.atYear(today.year + 1) else it }

    fun daysUntilStart(today: LocalDate) = ChronoUnit.DAYS.between(today, nextStart(today)).toInt()

    companion object {
        fun parse(from: String, to: String) = Window(MonthDay.parse("--$from"), MonthDay.parse("--$to"))
    }
}

/** "today", "tomorrow", "in 12 days", "in about 3 months" */
fun inDays(n: Int) = when {
    n <= 0 -> "today"
    n == 1 -> "tomorrow"
    n < 14 -> "in $n days"
    n < 60 -> "in about ${Math.round(n / 7.0)} weeks"
    else -> "in about ${Math.round(n / 30.4)} months"
}

data class Reminder(val moment: Moment, val start: LocalDate, val places: List<Place>) {
    /** Each moment is announced once a year. */
    val sentKey get() = "${moment.key}-${start.year}"
}

/** What to announce today: moments that start within [lead] days at a saved place and were not announced yet. */
fun dueReminders(catalog: Catalog, saved: Set<String>, lead: Int, sent: Set<String>, today: LocalDate): List<Reminder> =
    catalog.moments.mapNotNull { m ->
        val places = catalog.placesOf(m).filter { it.id in saved }
        val start = m.window.nextStart(today)
        Reminder(m, start, places).takeIf { places.isNotEmpty() && m.window.daysUntilStart(today) <= lead && it.sentKey !in sent }
    }.sortedBy { it.start }
