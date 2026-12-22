package com.l0gic0l.casiocalc.math.tools

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

/** Ages, spans between dates and sums of times. */
object Dates {
    class Age(val years: Int, val months: Int, val days: Int, val totalDays: Long, val nextBirthday: LocalDate, val turning: Int, val daysToGo: Long)

    /** How old someone [born] then is on [today]; null when that is before they were born. A birthday on 29 February falls on 1 March in common years. */
    fun age(born: LocalDate, today: LocalDate): Age? {
        if (today < born) return null
        val p = Period.between(born, today)
        fun birthday(year: Int): LocalDate =
            if (born.monthValue == 2 && born.dayOfMonth == 29 && !java.time.Year.isLeap(year.toLong())) LocalDate.of(year, 3, 1) else born.withYear(year)
        val next = birthday(today.year).takeIf { it >= today } ?: birthday(today.year + 1)
        return Age(p.years, p.months, p.days, ChronoUnit.DAYS.between(born, today), next, next.year - born.year, ChronoUnit.DAYS.between(today, next))
    }

    /** Days from Monday to Friday from [from] up to, but not counting, [to]. */
    fun workdays(from: LocalDate, to: LocalDate): Long {
        if (to < from) return -workdays(to, from)
        val days = ChronoUnit.DAYS.between(from, to)
        val rest = (0 until days % 7).count { from.plusDays(it).dayOfWeek !in WEEKEND }
        return days / 7 * 5 + rest
    }

    /** [from] moved on by [count] days from Monday to Friday. */
    fun plusWorkdays(from: LocalDate, count: Long): LocalDate {
        if (count == 0L) return from
        val step = if (count < 0) -1L else 1L
        var day = from
        // From a weekend the count starts at the working day before it.
        while (day.dayOfWeek in WEEKEND) day = day.minusDays(step)
        day = day.plusDays(count / 5 * 7)
        repeat(Math.abs(count % 5).toInt()) { do day = day.plusDays(step) while (day.dayOfWeek in WEEKEND) }
        return day
    }

    private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    /** Reads 1:30, 1:30:15, 90 min, 1h 30m or 45s as seconds; a bare number is minutes. */
    fun duration(text: String): Long? {
        val t = text.trim().lowercase()
        val negative = t.startsWith("-") || t.startsWith("−")
        val body = t.trimStart('-', '−', '+').trim()
        val clock = Regex("(\\d+):([0-5]?\\d)(?::([0-5]?\\d))?").matchEntire(body)
        val seconds = when {
            clock != null -> clock.groupValues.let { (_, h, m, s) -> h.toLong() * 3600 + m.toLong() * 60 + (s.ifEmpty { "0" }).toLong() }
            body.matches(Regex("\\d+(\\.\\d+)?")) -> Math.round(body.toDouble() * 60)
            else -> {
                val parts = Regex("(\\d+(?:\\.\\d+)?)\\s*(d|h|min|m|s)[a-z]*\\s*").findAll(body).toList()
                if (parts.isEmpty() || parts.sumOf { it.value.length } != body.length) return null
                Math.round(parts.sumOf { p -> p.groupValues[1].toDouble() * when (p.groupValues[2]) { "d" -> 86400; "h" -> 3600; "s" -> 1; else -> 60 } })
            }
        }
        return if (negative) -seconds else seconds
    }

    /** 27:05:09, with the hours running past 24. */
    fun clock(seconds: Long): String {
        val s = Math.abs(seconds)
        return (if (seconds < 0) "−" else "") + "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    }
}
