package com.l0gic0l.casiocalc.ui.stat

import com.l0gic0l.casiocalc.data.StatSettings
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which lists move along when one is sorted. */
class PairedListsTest {
    private val sizes = mapOf(1 to 4, 2 to 4, 3 to 4, 4 to 4, 5 to 2)
    private fun paired(n: Int, x: Int, y: Int, freq: Int) = pairedWith(n, StatSettings(xList = x, yList = y, freqList = freq)) { sizes[it] ?: 0 }

    @Test fun rowsStayTogether() {
        assertEquals(listOf(2), paired(1, x = 1, y = 2, freq = 0))
        assertEquals(listOf(1, 3), paired(2, x = 1, y = 2, freq = 3))
    }

    @Test fun aListOfItsOwnMovesAlone() = assertEquals(emptyList<Int>(), paired(4, x = 1, y = 2, freq = 3))

    @Test fun listsOfAnotherLengthStayAsTheyAre() = assertEquals(listOf(2), paired(1, x = 1, y = 2, freq = 5))

    @Test fun oneListForEverythingIsSortedOnce() = assertEquals(emptyList<Int>(), paired(1, x = 1, y = 1, freq = 1))
}
