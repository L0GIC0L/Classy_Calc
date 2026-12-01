package com.l0gic0l.casiocalc.math.tools

import com.l0gic0l.casiocalc.math.tools.BandColour.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: IEC 60062:2016 via Wikipedia "Electronic color code" (checked 2026-11-30)
class ResistorCodesTest {
    @Test fun readsBands() {
        assertEquals(BandReading(4700.0, 5.0, null), ResistorCodes.read(listOf(YELLOW, VIOLET, RED, GOLD)))
        assertEquals(BandReading(10_000.0, 1.0, null), ResistorCodes.read(listOf(BROWN, BLACK, BLACK, RED, BROWN)))
        assertEquals(BandReading(470.0, 1.0, 100), ResistorCodes.read(listOf(YELLOW, VIOLET, BLACK, BLACK, BROWN, BROWN)))
        assertEquals(BandReading(22.0, 20.0, null), ResistorCodes.read(listOf(RED, RED, BLACK)))
        assertEquals(0.47, ResistorCodes.read(listOf(YELLOW, VIOLET, SILVER, GOLD))!!.ohms, 1e-12)
    }

    @Test fun rejectsInvalidColours() {
        assertNull(ResistorCodes.read(listOf(GOLD, VIOLET, RED, GOLD)))
        assertNull(ResistorCodes.read(listOf(YELLOW, VIOLET, RED, BLACK)))
                assertNull(ResistorCodes.read(listOf(YELLOW, VIOLET)))
    }

    @Test fun tablesMatchStandard() {
        assertEquals(listOf(1.0, 2.0, 0.05, 0.02, 0.5, 0.25, 0.1, 0.01), listOf(BROWN, RED, ORANGE, YELLOW, GREEN, BLUE, VIOLET, GREY).map { it.tolerance })
        assertEquals(listOf(250, 100, 50, 15, 25, 20, 10, 5, 1), listOf(BLACK, BROWN, RED, ORANGE, YELLOW, GREEN, BLUE, VIOLET, GREY).map { it.tempco })
        assertEquals(0.001, PINK.multiplier!!, 0.0); assertEquals(1e9, WHITE.multiplier!!, 0.0)
        assertEquals(5.0, GOLD.tolerance!!, 0.0); assertEquals(10.0, SILVER.tolerance!!, 0.0); assertEquals(20.0, NONE.tolerance!!, 0.0)
    }

    @Test fun bandsForValues() {
        assertEquals(listOf(YELLOW, VIOLET, RED, GOLD), ResistorCodes.bandsFor(4700.0, 4, GOLD))
        assertNull(ResistorCodes.bandsFor(4750.0, 4, GOLD))
        assertEquals(listOf(YELLOW, VIOLET, GREEN, BROWN, BROWN), ResistorCodes.bandsFor(4750.0, 5, BROWN))
        assertEquals(listOf(YELLOW, VIOLET, SILVER, GOLD), ResistorCodes.bandsFor(0.47, 4, GOLD))
        assertEquals(listOf(RED, RED, BLACK), ResistorCodes.bandsFor(22.0, 3, GOLD))
        assertEquals(listOf(YELLOW, VIOLET, BLACK, GOLD, BROWN, BROWN), ResistorCodes.bandsFor(47.0, 6, BROWN))
        assertEquals(listOf(YELLOW, VIOLET, BLACK, BLACK, BROWN, BROWN), ResistorCodes.bandsFor(470.0, 6, BROWN))
        assertNull(ResistorCodes.bandsFor(1e12, 4, GOLD))
    }

    @Test fun smdCodes() {
        assertEquals(4700.0, ResistorCodes.smdDecode("472")!!, 1e-9); assertEquals(47_000.0, ResistorCodes.smdDecode("4702")!!, 1e-9)
        assertEquals(4.7, ResistorCodes.smdDecode("4R7")!!, 1e-12); assertEquals(0.1, ResistorCodes.smdDecode("R10")!!, 1e-12)
        assertEquals(0.0, ResistorCodes.smdDecode("0")!!, 0.0); assertEquals(10_000.0, ResistorCodes.smdDecode("01C")!!, 1e-9)
        assertEquals(49.9, ResistorCodes.smdDecode("68X")!!, 1e-9); assertNull(ResistorCodes.smdDecode("97A"))
        assertTrue("01C" in ResistorCodes.smdEncode(10_000.0) && "103" in ResistorCodes.smdEncode(10_000.0))
    }

    @Test fun smdEncodeOrderAndNotation() {
                assertEquals(listOf("472", "4701"), ResistorCodes.smdEncode(4700.0))
        assertEquals(listOf("4R7"), ResistorCodes.smdEncode(4.7))
        assertEquals(listOf("R10", "01Z"), ResistorCodes.smdEncode(0.1))
        assertEquals("47R", ResistorCodes.smdEncode(47.0).last { it.endsWith("R") })
        assertEquals(listOf("0"), ResistorCodes.smdEncode(0.0))
        assertTrue("68X" in ResistorCodes.smdEncode(49.9))
        assertEquals(49.9, ResistorCodes.smdDecode("49R9")!!, 1e-9)
        assertEquals(1.0, ResistorCodes.smdDecode("1R0")!!, 0.0)
        assertEquals(0.1, ResistorCodes.smdDecode("01Z")!!, 1e-12)
    }

    @Test fun standardValues() {
        assertEquals(4700.0 to 5100.0, ResistorCodes.nearest(5000.0, 24))
        assertEquals(24, ESeries.mantissas(24).size); assertEquals(192, ESeries.mantissas(192).size)
        assertEquals(9.20, ESeries.mantissas(192)[185], 0.0); assertEquals(9.76, ESeries.mantissas(96).last(), 0.0)
    }

    @Test fun seriesAreTheStandardOnes() {
        assertEquals(listOf(1.0, 2.2, 4.7), ESeries.mantissas(3))
        assertEquals(listOf(1.0, 1.5, 2.2, 3.3, 4.7, 6.8), ESeries.mantissas(6))
        assertEquals(listOf(1.0, 1.2, 1.5, 1.8, 2.2, 2.7, 3.3, 3.9, 4.7, 5.6, 6.8, 8.2), ESeries.mantissas(12))
        assertEquals(listOf(2.7, 3.0, 3.3, 3.6, 3.9, 4.3, 4.7), ESeries.mantissas(24).subList(10, 17))
        assertEquals(48, ESeries.mantissas(48).size); assertEquals(96, ESeries.mantissas(96).size)
        // Spot values from IEC 60063.
        val e96 = ESeries.mantissas(96)
        assertEquals(listOf(1.00, 1.02, 2.67, 4.99, 6.81, 9.31), listOf(e96[0], e96[1], e96[41], e96[67], e96[80], e96[93]))
        assertEquals(listOf(1.00, 1.05, 2.49, 4.87, 9.53), listOf(0, 1, 19, 33, 47).map { ESeries.mantissas(48)[it] })
        val e192 = ESeries.mantissas(192)
        assertEquals(listOf(1.00, 1.01, 3.12, 9.20, 9.88), listOf(e192[0], e192[1], e192[95], e192[185], e192[191]))
        // The even entries of E192 are E96, and every E96 value is a multiple of 0.01.
        assertEquals(e96, e192.filterIndexed { i, _ -> i % 2 == 0 })
        assertEquals(ESeries.mantissas(48), e96.filterIndexed { i, _ -> i % 2 == 0 })
        for (s in listOf(3, 6, 12, 24, 48, 96, 192)) assertEquals(ESeries.mantissas(s).sorted(), ESeries.mantissas(s))
    }

    @Test fun nearestAcrossDecades() {
        assertEquals(1000.0 to 1000.0, ResistorCodes.nearest(1000.0, 96))
        assertEquals(9.1 to 10.0, ResistorCodes.nearest(9.5, 24))
        assertEquals(0.047 to 0.1, ResistorCodes.nearest(0.095, 3))
        assertEquals(4700.0 to 4700.0, ResistorCodes.nearest(4700.0, 12))
    }
}
