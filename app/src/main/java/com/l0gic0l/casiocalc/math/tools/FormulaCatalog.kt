package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.math.tools.sets.*

/**
 * Every formula screen the toolbox offers. A set opens at `tool/<id>` and a group's list of sets at
 * `tools/<id>`.
 */
object FormulaCatalog {
    val groups: Map<String, FormulaGroup> = listOf(
        circuits, filters, rf, opAmps, semiconductors, wires,
        acPower, motors, process, control,
        dataTiming,
        physics, heat, light, fields, modern, shapes, chemistry,
        percent, household, fitness, photography, curiosities,
    ).associateBy { it.id }

    val sets: Map<String, FormulaSet> =
        (listOf(ohmsLaw) + groups.values.flatMap { it.sets }).associateBy { it.id }
}
