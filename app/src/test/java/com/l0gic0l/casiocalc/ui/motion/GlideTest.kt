package com.l0gic0l.casiocalc.ui.motion

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Test

class GlideTest {
    /** Frames 10 ms apart, as fast as they are asked for; [each] sees every one of them. */
    private class Frames(private val each: (Int) -> Unit = {}) : MonotonicFrameClock {
        private var n = 0
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            each(n)
            return onFrame(n++ * 10_000_000L)
        }
    }

    private val spec = tween<Float>(100, easing = LinearEasing)

    @Test fun aJumpIsThereAtOnce() {
        val g = Glide(listOf(0.0, 1.0))
        g.jump(listOf(5.0, 6.0))
        assertEquals(listOf(5.0, 6.0), g.now)
        assertEquals(listOf(5.0, 6.0), g.target)
    }

    @Test fun aGlidePassesTheNumbersBetween() = runBlocking {
        val g = Glide(listOf(0.0, 10.0))
        val seen = mutableListOf<Double>()
        withContext(Frames { seen += g.now[0] }) { g.glide(listOf(100.0, 20.0), spec) }
        assertEquals(0.0, seen.first(), 0.0)
        assertEquals("half the time is half the way", 50.0, seen.minBy { kotlin.math.abs(it - 50) }, 1e-3)
        assertEquals(seen.sorted(), seen)
        assertEquals(listOf(100.0, 20.0), g.now)
    }

    /** Zoomed in this far, neighbouring edges are the same number to a float. */
    @Test fun smallDifferencesOfLargeNumbersSurvive() = runBlocking {
        val g = Glide(listOf(1e6, 1e6 + 1e-6))
        withContext(Frames()) { g.glide(listOf(1e6 + 2e-7, 1e6 + 8e-7), spec) }
        assertEquals(6e-7, g.now[1] - g.now[0], 1e-9)
    }

    /** A second zoom while the first is under way carries on from where the picture is. */
    @Test fun aNewGoalStartsFromTheCurrentPlace() = runBlocking {
        val g = Glide(listOf(0.0))
        var from = Double.NaN
        withContext(Dispatchers.Unconfined + Frames { n ->
            if (n == 6 && from.isNaN()) {
                from = g.now[0]
                // The glide under way ends when the next one takes over.
                g.jump(listOf(from))
            }
        }) {
            launch(start = CoroutineStart.UNDISPATCHED) { g.glide(listOf(100.0), spec) }.join()
        }
        assertEquals(50.0, from, 10.001)
        assertEquals(from, g.now[0], 0.0)
    }
}
