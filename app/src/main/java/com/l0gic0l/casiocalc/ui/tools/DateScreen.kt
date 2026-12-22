@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.Dates
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.theme.corner
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

private fun many(n: Long, one: String) = if (abs(n) == 1L) "$n $one" else "$n ${one}s"
private fun long(years: Int, months: Int, days: Int) =
    listOf(many(years.toLong(), "year"), many(months.toLong(), "month"), many(days.toLong(), "day")).filterNot { it.startsWith("0 ") }.joinToString(", ").ifEmpty { "0 days" }

/** Ages, spans, dates to come, sums of times and Unix time. */
@Composable
fun DateScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "dates", "born" to "2000-01-01", "amount" to "100", "times" to "7:45, 8:10, 6h 30m")
    ToolScreen("Dates & time", onBack, form, listOf("Age", "Between", "Add", "Times", "Unix"), initialTab) { tab ->
        val today = remember { LocalDate.now() }
        when (tab) {
            0 -> AgeTab(form, today)
            1 -> BetweenTab(form, today)
            2 -> AddTab(form, today)
            3 -> TimesTab(form)
            else -> UnixTab(form)
        }
    }
}

@Composable
private fun AgeTab(form: ToolForm, today: LocalDate) {
    val born = form.date("born", LocalDate.of(2000, 1, 1))
    DateRow("Born", born) { form["born"] = "$it" }
    val age = Dates.age(born, today)
    if (age == null) {
        ToolNote("That day is still to come.", wrong = true)
        return
    }
    AnswerCard("Age today", long(age.years, age.months, age.days))
    Birthday(age)
    AnswerTiles(listOf("Days old" to "${age.totalDays}", "Weeks" to "${age.totalDays / 7}"))
    AnswerLines(
        listOf(Line("Born on a", born.format(DateTimeFormatter.ofPattern("EEEE", Locale.UK)))) +
            // The next round number of days is a good excuse for a cake.
            ((age.totalDays / 1000 + 1) * 1000).let { Line("$it days old on", born.plusDays(it).format(LONG_DATE)) } +
            Line("A billion seconds old on", born.plusDays(11_574).format(LONG_DATE)),
    )
}

/** How far it is round to the next birthday, on a wavy ring. */
@Composable
private fun Birthday(age: Dates.Age) {
    val scheme = MaterialTheme.colorScheme
    val done = 1f - age.daysToGo / 365.25f
    val ring by animateFloatAsState(done.coerceIn(0f, 1f), MaterialTheme.motionScheme.slowSpatialSpec(), label = "year")
    Surface(shape = corner(28.dp), color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(contentAlignment = Alignment.Center) {
                CircularWavyProgressIndicator(progress = { ring }, color = scheme.tertiary, trackColor = scheme.onTertiaryContainer.copy(alpha = 0.15f), modifier = Modifier.size(84.dp).clearAndSetSemantics {})
                Text("${age.turning}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            }
            Column {
                Text("Turning ${age.turning}", style = MaterialTheme.typography.titleMedium)
                Text(if (age.daysToGo == 0L) "Today!" else "In ${many(age.daysToGo, "day")}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(age.nextBirthday.format(LONG_DATE), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun BetweenTab(form: ToolForm, today: LocalDate) {
    val from = form.date("from", today)
    val to = form.date("to", LocalDate.of(today.year + 1, 1, 1))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        DateRow("From", from, stackShape(0, 2)) { form["from"] = "$it" }
        DateRow("To", to, stackShape(1, 2)) { form["to"] = "$it" }
    }
    val days = ChronoUnit.DAYS.between(from, to)
    val span = if (days >= 0) Period.between(from, to) else Period.between(to, from)
    AnswerCard(if (days < 0) "It was" else "It is", many(abs(days), "day") + if (days < 0) " before" else "", long(span.years, span.months, span.days).takeIf { span.toTotalMonths() > 0 })
    AnswerTiles(listOf("Working days" to "${abs(Dates.workdays(from, to))}", "Weeks and days" to "${abs(days) / 7} and ${abs(days) % 7}"))
    AnswerLines(listOf(Line("Hours", "${abs(days) * 24}"), Line("Minutes", "${abs(days) * 1440}"), Line("Counting both days", many(abs(days) + 1, "day"))))
    ToolNote("Working days are Monday to Friday. Public holidays are not taken out.")
}

private val steps = listOf("Days", "Working days", "Weeks", "Months", "Years")

@Composable
private fun AddTab(form: ToolForm, today: LocalDate) {
    val start = form.date("start", today)
    DateRow("Start", start) { form["start"] = "$it" }
    val step = form.index("step", steps.size)
    val n = form["amount"].trim().replace('−', '-').toLongOrNull()?.takeIf { abs(it) <= 100_000 }
    ToolEntries(form, Entry("amount", "How many", "e.g. 100, or −30 to go back", keyboard = KeyboardType.Text, error = "A whole number up to 100 000".takeIf { form["amount"].isNotBlank() && n == null }))
    ChoiceCard("Of", steps, step, perRow = 3) { form["step"] = "$it" }
    if (n == null) return
    val end = when (step) {
        0 -> start.plusDays(n)
        1 -> Dates.plusWorkdays(start, n)
        2 -> start.plusWeeks(n)
        3 -> start.plusMonths(n)
        else -> start.plusYears(n)
    }
    AnswerCard(if (n < 0) "That was" else "That is", end.format(LONG_DATE))
    AnswerTiles(listOf("Week" to "${end.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}", "Day of the year" to "${end.dayOfYear}"))
    val away = ChronoUnit.DAYS.between(today, end)
    AnswerLines(listOf(Line("From today", if (away == 0L) "today" else if (away > 0) "in ${many(away, "day")}" else "${many(-away, "day")} ago")))
}

@Composable
private fun TimesTab(form: ToolForm) {
    val parts = form["times"].replace(Regex("\\s*-\\s*(?=\\d)"), ", -").split(',', '\n', '+', ';').map { it.trim() }.filter { it.isNotEmpty() }
    val read = parts.map { it to Dates.duration(it) }
    val bad = read.firstOrNull { it.second == null }?.first
    ToolEntries(
        form,
        Entry("times", "Times to add up", "e.g. 7:45, 8:10, 45 min", keyboard = KeyboardType.Text, lines = 4, note = "Separate them with commas. Put − in front to take one away.", error = bad?.let { "“$it” is not a time" }),
    )
    val sum = read.sumOf { it.second ?: 0 }
    if (bad != null || read.isEmpty()) return
    AnswerCard("Together", Dates.clock(sum), "Hours, minutes and seconds")
    AnswerTiles(listOf("Hours" to Quantity.figures(sum / 3600.0, 7), "Minutes" to Quantity.figures(sum / 60.0, 7)))
    if (read.size > 1) AnswerLines(listOf(Line("On average", Dates.clock(sum / read.size)), Line("Entries", "${read.size}")))
}

private val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM uuuu, HH:mm:ss", Locale.UK)
private val TYPED: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-M-d['T'][' ']H:mm[:ss]", Locale.UK)

@Composable
private fun UnixTab(form: ToolForm) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis() / 1000
            // Just past the next full second.
            delay(1010 - System.currentTimeMillis() % 1000)
        }
    }
    val scheme = MaterialTheme.colorScheme
    val copy = rememberCopy()
    Surface(onClick = { copy("$now") }, shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text("Seconds since 1970, now", style = MaterialTheme.typography.titleMedium)
            RollingText("$now", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black))
        }
    }
    val zone = remember { ZoneId.systemDefault() }
    val typed = form["unix"].trim().replace('−', '-').toLongOrNull()
    // Thirteen digits are milliseconds.
    val seconds = typed?.let { if (abs(it) >= 100_000_000_000) Math.floorDiv(it, 1000L) else it }
    ToolEntries(form, Entry("unix", "Unix time", "e.g. 1700000000", keyboard = KeyboardType.Number, note = "Seconds, or milliseconds with 12 digits and more", error = "Digits only".takeIf { form["unix"].isNotBlank() && typed == null }))
    if (seconds != null) {
        val at = Instant.ofEpochSecond(seconds)
        AnswerLines(
            listOf(
                Line("Here", at.atZone(zone).format(STAMP), zone.id, strong = true), Line("UTC", at.atOffset(ZoneOffset.UTC).format(STAMP)), Line("ISO 8601", at.toString()),
                Line("As 32 bits", if (seconds in Int.MIN_VALUE..Int.MAX_VALUE) "0x%08X".format(seconds.toInt()) else "does not fit", "They run out on 19 January 2038"),
            ),
        )
    }
    SectionTitle("The other way round")
    val moment = runCatching { LocalDateTime.parse(form["moment"].trim(), TYPED) }.getOrNull()
    ToolEntries(form, Entry("moment", "Date and time here", "e.g. 2030-01-31 18:30", keyboard = KeyboardType.Text, error = "Year-month-day hours:minutes".takeIf { form["moment"].isNotBlank() && moment == null }))
    if (moment != null) AnswerLines(listOf(Line("Unix time", "${moment.atZone(zone).toEpochSecond()}", moment.format(STAMP), strong = true)))
}
