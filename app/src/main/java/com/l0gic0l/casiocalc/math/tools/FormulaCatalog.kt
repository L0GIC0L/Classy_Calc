package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.math.tools.sets.ohmsLaw
import com.l0gic0l.casiocalc.math.tools.sets.physics

/** Every formula screen the toolbox offers, by the id its route `tool/<id>` carries. */
object FormulaCatalog {
    val groups: Map<String, FormulaGroup> = listOf(physics).associateBy { it.id }

    val sets: Map<String, FormulaSet> =
        (listOf(ohmsLaw) + groups.values.flatMap { it.sets }).associateBy { it.id }
}
