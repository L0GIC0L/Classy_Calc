package com.l0gic0l.casiocalc.ui.graph

import androidx.compose.runtime.Composable
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.components.NumberEntry
import com.l0gic0l.casiocalc.ui.components.NumberFieldsDialog
import kotlin.math.abs

private val windowLabels = listOf("Xmin", "Xmax", "Xscale", "Ymin", "Ymax", "Yscale", "T, θ min", "T, θ max", "T, θ pitch")

/** The numbers of the view window being typed in, three to a row. */
internal fun windowEntry(w: ViewWindow) = NumberEntry(windowLabels, windowNumbers(w), ::windowProblem)

private fun windowNumbers(w: ViewWindow) = listOf(w.xmin, w.xmax, w.xscl, w.ymin, w.ymax, w.yscl, w.tmin, w.tmax, w.tstep)

private fun windowProblem(v: List<Double>): String? = when {
    v[0] >= v[1] -> "Xmin must be less than Xmax."
    v[3] >= v[4] -> "Ymin must be less than Ymax."
    v[6] >= v[7] -> "The least T or θ must be less than the greatest. θ is in radians."
    v[8] <= 0 -> "The pitch must be more than 0."
    else -> null
}

@Composable
fun ViewWindowDialog(vm: CalcViewModel, onDismiss: () -> Unit) {
    NumberFieldsDialog("View window", windowLabels, windowNumbers(vm.viewWindow), onDismiss, perRow = 3, problem = ::windowProblem) { v ->
        vm.updateViewWindow(ViewWindow(v[0], v[1], abs(v[2]), v[3], v[4], abs(v[5]), v[6], v[7], v[8]))
    }
}
