package com.l0gic0l.casiocalc.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class LookPresetTest {
    private val mine = UiPrefs(
        hiddenApps = setOf("rf"), favourites = listOf("run"), startApp = "ohm", haptics = false, contrast = Contrast.HIGH,
        historyLimit = 500, toolDigits = 4, reduceMotion = true, keypadSize = KeypadSize.TALL, displaySize = TextScale.LARGE,
    )

    /** [p] with its look taken away, which leaves the settings a look must not touch. */
    private fun rest(p: UiPrefs) = p.withLookOf(UiPrefs())

    @Test
    fun looksLeaveTheOtherSettingsAlone() {
        for (preset in LookPreset.entries) assertEquals(preset.label, rest(mine), rest(preset.applyTo(mine)))
    }

    @Test
    fun aLookDoesNotDependOnTheOneBefore() {
        for (first in LookPreset.entries) for (then in LookPreset.entries) {
            assertEquals("$first, $then", then.applyTo(mine), then.applyTo(first.applyTo(mine)))
        }
    }

    @Test
    fun classyIsTheDefaultLook() {
        assertEquals(UiPrefs(), LookPreset.CLASSY.applyTo(LookPreset.TERMINAL.applyTo(UiPrefs())))
    }

    @Test
    fun everyLookIsDifferent() {
        assertEquals(LookPreset.entries.size, LookPreset.entries.map { it.applyTo(UiPrefs()) }.distinct().size)
    }

    @Test
    fun aSurpriseKeepsWhatPeopleRelyOn() {
        val random = Random(1)
        val looks = List(50) { mine.surprise(random) }
        for (p in looks) {
            assertEquals(Contrast.HIGH, p.contrast)
            assertEquals(true, p.reduceMotion)
            assertEquals(mine.hiddenApps, p.hiddenApps)
            assertNotEquals(MenuBackground.NONE, p.menuBackground)
        }
        assertNotEquals(1, looks.distinct().size)
    }
}
