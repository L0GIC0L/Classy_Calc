package com.l0gic0l.casiocalc.ui.effects

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.tuned
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** One piece of paper: its direction and speed when it is thrown, and how it tumbles. */
private class Piece(r: Random) {
    val angle = -PI.toFloat() / 2 + (r.nextFloat() - 0.5f) * 2.2f
    val speed = 520f + r.nextFloat() * 620f
    val width = 5f + r.nextFloat() * 6f
    val height = 8f + r.nextFloat() * 8f
    val spin = (r.nextFloat() - 0.5f) * 720f
    val flutter = 6f + r.nextFloat() * 8f
    val phase = r.nextFloat() * 2f * PI.toFloat()
    val hue = r.nextInt(6) * 60f
    val round = r.nextInt(3) == 0
}

private const val SECONDS = 2.6f

/**
 * Throws a handful of confetti up from ([x], [y]), given as fractions of this element, each time
 * [shot] changes to something other than null. The pieces slow down in the air and flutter to the ground.
 */
@Composable
fun Confetti(shot: Any?, modifier: Modifier = Modifier, x: Float = 0.7f, y: Float = 0.8f) {
    if (shot == null || !decorativeMotion()) return
    val pieces = remember(shot) { Random(shot.hashCode()).let { r -> List(70) { Piece(r) } } }
    var seconds by remember(shot) { mutableFloatStateOf(0f) }
    LaunchedEffect(shot) {
        val start = withFrameNanos { it }
        while (seconds < SECONDS) withFrameNanos { seconds = (it - start) / 1e9f }
    }
    if (seconds >= SECONDS) return
    val colour = MaterialTheme.colorScheme.primary
    val colours = remember(colour) { List(6) { colour.tuned(it * 60f, 1.4f) } }
    Canvas(modifier) {
        val t = seconds
        // Drag stops the throw within half a second; after that the paper sinks at a steady rate.
        val drag = 3.2f
        val thrown = (1f - exp(-drag * t)) / drag
        val fade = ((SECONDS - t) / 0.6f).coerceIn(0f, 1f)
        for (p in pieces) {
            val px = x * size.width + (cos(p.angle) * p.speed * thrown + sin(t * 3f + p.phase) * 10f * t) * density
            val py = y * size.height + (sin(p.angle) * p.speed * thrown + 130f * t * t / (1f + 0.5f * t)) * density
            // A turning sheet looks thinner and wider in turn.
            val w = p.width.dp.toPx() * (0.25f + 0.75f * abs(cos(t * p.flutter + p.phase)))
            val h = p.height.dp.toPx()
            rotate(p.spin * t, Offset(px, py)) {
                val radius = if (p.round) h / 2 else 1.5f * density
                drawRoundRect(colours[(p.hue / 60f).toInt()], Offset(px - w / 2, py - h / 2), Size(w, if (p.round) w else h), CornerRadius(radius), alpha = fade)
            }
        }
    }
}
