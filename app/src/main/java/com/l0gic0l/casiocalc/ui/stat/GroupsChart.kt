package com.l0gic0l.casiocalc.ui.stat

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.ChartKey

/**
 * The values of each group on a line of its own, with its mean across them and the mean of all of them
 * through every line. The values spread out from their mean, which is what an analysis of variance compares.
 */
@Composable
internal fun GroupsChart(groups: List<List<Double>>) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelLarge.copy(color = scheme.onSurfaceVariant)
    val open = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val moving = decorativeMotion()
    LaunchedEffect(Unit) { if (moving) open.animateTo(1f, spec) else open.snapTo(1f) }
    val means = groups.map { it.average() }
    val all = groups.flatten()
    val low = all.min()
    val high = all.max()
    val mean = all.average()
    val description = "Means of the groups: ${means.joinToString { short(it) }}. Mean of all values: ${short(mean)}"
    Surface(shape = corner(32.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Canvas(Modifier.fillMaxWidth().height(34.dp * groups.size + 24.dp).semantics { contentDescription = description }) {
                val line = 34.dp.toPx()
                val bottom = line * groups.size
                val left = 32.dp.toPx()
                val right = size.width - 12.dp.toPx()
                fun x(v: Double) = left + ((v - low) / (high - low)).toFloat() * (right - left)
                val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                drawLine(scheme.outline, Offset(x(mean), 0f), Offset(x(mean), bottom), 1.5.dp.toPx(), pathEffect = dash)
                groups.forEachIndexed { g, values ->
                    val y = line * (g + 0.5f)
                    val centre = x(means[g])
                    val name = measurer.measure("${g + 1}", label)
                    drawText(name, topLeft = Offset(0f, y - name.size.height / 2))
                    drawLine(scheme.outlineVariant, Offset(left, y), Offset(right, y), 1.dp.toPx())
                    // Values that lie on one another show through.
                    for (v in values) drawCircle(scheme.primary.copy(alpha = 0.55f), 5.5.dp.toPx(), Offset(centre + (x(v) - centre) * open.value, y))
                    val half = 10.dp.toPx() * open.value
                    drawLine(scheme.surfaceContainer, Offset(centre, y - half), Offset(centre, y + half), 8.dp.toPx(), StrokeCap.Round)
                    drawLine(scheme.tertiary, Offset(centre, y - half), Offset(centre, y + half), 4.dp.toPx(), StrokeCap.Round)
                }
                for (v in listOf(low, high)) {
                    val text = measurer.measure(short(v), label)
                    drawText(text, topLeft = Offset((x(v) - text.size.width / 2).coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f)), bottom + 4.dp.toPx()))
                }
            }
            ChartKey(listOf("Values" to scheme.primary.copy(alpha = 0.55f), "Mean of the group" to scheme.tertiary), "Dashed: mean of all")
        }
    }
}
