package com.l0gic0l.casiocalc.math

import com.l0gic0l.casiocalc.math.layout.DrawOp
import com.l0gic0l.casiocalc.math.layout.LayoutEngine
import com.l0gic0l.casiocalc.math.layout.TextWidth
import org.junit.Assert.assertEquals
import org.junit.Test

class DigitGroupsTest {
    /** Every character is half an em wide, so any extra space between two digits is a group gap. */
    private fun shown(row: String, mark: Char?): String {
        val layout = LayoutEngine(TextWidth { text, size, _ -> text.length * size / 2 }, mark).layout(TestRows.row(row), 100f)
        val out = StringBuilder()
        var end = Float.NaN
        for (op in layout.ops.filterIsInstance<DrawOp.Text>()) {
            // Operators have room of their own on both sides, more than a gap.
            if (op.x - end in 10f..18f && op.text[0].isDigit() && out.last().isLetterOrDigit()) out.append('_')
            out.append(op.text)
            end = op.x + op.text.length * op.size / 2
        }
        return out.toString()
    }

    @Test fun spacesGroupBothSidesOfThePoint() {
        assertEquals("1234567.1234567", shown("1234567.1234567", null))
        assertEquals("1_234_567.123_456_7", shown("1234567.1234567", ' '))
        assertEquals("123", shown("123", ' '))
        assertEquals("0.123", shown("0.123", ' '))
        assertEquals("1_000", shown("1000", ' '))
    }

    @Test fun commasGroupOnlyTheWholePart() {
        assertEquals("1,234,567.1234567", shown("1234567.1234567", ','))
        assertEquals("100", shown("100", ','))
        assertEquals("12,345+6,789", shown("12345+6789", ','))
    }

    /** The cursor still has one place per token, in order. */
    @Test fun cursorStopsAreUnchanged() {
        val row = TestRows.row("1234567")
        val layout = LayoutEngine(TextWidth { text, size, _ -> text.length * size / 2 }, ',').layout(row, 100f)
        assertEquals((0..7).toList(), layout.stops.map { it.index })
        assertEquals(layout.stops.map { it.x }.sorted(), layout.stops.map { it.x })
    }
}
