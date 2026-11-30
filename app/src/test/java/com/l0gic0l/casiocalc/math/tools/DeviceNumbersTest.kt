package com.l0gic0l.casiocalc.math.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Names checked against https://en.wikipedia.org/wiki/ANSI_device_numbers (IEEE C37.2 list), 2026-11-30
class DeviceNumbersTest {
    @Test fun everyNumberOneToNinetyNine() = assertEquals((1..99).toList(), DeviceNumbers.all.map { it.number })

    @Test fun wellKnownNames() {
        assertEquals("Distance relay", DeviceNumbers.all[20].name); assertEquals("AC inverse time overcurrent relay", DeviceNumbers.all[50].name)
        assertEquals("Lockout relay", DeviceNumbers.all[85].name); assertEquals("Differential protective relay", DeviceNumbers.all[86].name)
    }

    @Test fun explainsNumbersWithSuffixes() {
        val e = DeviceNumbers.explain("51G").single(); assertEquals(51, e.device!!.number); assertEquals("G", e.suffixes.single().code)
        assertEquals(listOf(50, 51), DeviceNumbers.explain("50/51N").map { it.device!!.number })
        assertEquals("T", DeviceNumbers.explain("87T").single().suffixes.single().code)
        assertEquals("a", DeviceNumbers.explain("52a").single().suffixes.single().code)
        assertEquals("J", DeviceNumbers.explain("51J").single().unknown)
    }

    @Test fun longestSuffixFirst() {
        assertEquals(listOf("BF"), DeviceNumbers.explain("50BF").single().suffixes.map { it.code })
        assertEquals(listOf("G", "T"), DeviceNumbers.explain("87GT").single().suffixes.map { it.code })
        assertEquals(listOf("BF"), DeviceNumbers.explain("50bf").single().suffixes.map { it.code })
        assertEquals(listOf("b"), DeviceNumbers.explain("52b").single().suffixes.map { it.code })
        assertEquals(listOf("N"), DeviceNumbers.explain("50/51N")[1].suffixes.map { it.code })
    }

    @Test fun unknownInputDoesNotCrash() {
        for (s in listOf("", "/", "abc", "0", "100", "51-1", "999999999999", "5 1 g", "51GJ", "\u0000")) DeviceNumbers.explain(s)
        assertNull(DeviceNumbers.explain("abc").single().device)
        assertEquals("abc", DeviceNumbers.explain("abc").single().unknown)
        assertEquals("J", DeviceNumbers.explain("51GJ").single().unknown)
        assertEquals(listOf("G"), DeviceNumbers.explain("51GJ").single().suffixes.map { it.code })
    }

    @Test fun searchesWords() {
        assertTrue(DeviceNumbers.search("lockout").any { it.number == 86 })
        assertEquals(listOf(51), DeviceNumbers.search("51G").map { it.number })
        assertEquals(99, DeviceNumbers.search("").size)
    }
}
