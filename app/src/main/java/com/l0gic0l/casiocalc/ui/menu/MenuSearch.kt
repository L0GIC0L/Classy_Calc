package com.l0gic0l.casiocalc.ui.menu

import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import com.l0gic0l.casiocalc.math.tools.FormulaSet
import java.text.Normalizer

/** Something the search found: a sub-app, or one formula set inside a group. */
sealed interface Hit {
    val title: String
    val detail: String
    val route: String

    data class App(val app: SubApp) : Hit {
        override val title get() = app.title
        override val detail get() = app.hint
        override val route get() = app.route
    }

    /** [app] is the tile of the group the set belongs to. */
    data class Set(val set: FormulaSet, val app: SubApp) : Hit {
        override val title get() = set.title
        override val detail get() = app.title
        override val route get() = "tool/${set.id}"
    }
}

/** Every calculator, with the words it can be found by: its name, what else it is called, then everything about it. */
private class Entry(val hit: Hit, title: String, other: String) {
    val title = plain(title)
    val aliases = plain(searchWords[hit.route].orEmpty()).split(' ')
    val other = plain(other) + " " + aliases.joinToString(" ")
}

private val entries: List<Entry> by lazy {
    val routes = subApps.map { it.route }.toSet()
    subApps.map { Entry(Hit.App(it), it.title, it.hint + " " + it.section.title.orEmpty()) } +
        FormulaCatalog.groups.flatMap { (id, group) ->
            // A set with a tile of its own (Ohm's law) is not listed twice.
            val tile = subApps.first { it.route == "tools/$id" }
            group.sets.filter { "tool/${it.id}" !in routes }.map { set ->
                Entry(Hit.Set(set, tile), set.title, (listOf(group.title, set.note.orEmpty()) + set.variables.map { it.name } + set.relations.map { it.display }).joinToString(" "))
            }
        }
}

/** How many calculators the search covers. */
val calculatorCount: Int by lazy { entries.count { it.hit.route != "settings" && !it.hit.route.startsWith("tools/") } }

/** Lower case, without accents and apostrophes, so "ohms" finds "Ohm's". */
private fun plain(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKD).replace(Regex("[\\p{M}'’]"), "").lowercase()

/**
 * The calculators that match every word of [query], best first: names that start with it, then names
 * with a word that does, those also known by it, names that contain it, and last those that only mention it.
 */
fun searchMenu(query: String): List<Hit> {
    val words = plain(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    fun rank(e: Entry): Int? {
        if (!words.all { it in e.title || it in e.other }) return null
        val first = words.first()
        return when {
            e.title.startsWith(words.joinToString(" ")) -> 0
            words.all { w -> e.title.split(' ', '-').any { it.startsWith(w) } } -> 1
            words.all { it in e.aliases } -> 2
            words.all { it in e.title } -> 3
            first in e.title -> 4
            else -> 5
        }
    }
    // sortedBy is stable, so equals stay in menu order.
    return entries.mapNotNull { e -> rank(e)?.let { it to e.hit } }.sortedBy { it.first }.map { it.second }
}
