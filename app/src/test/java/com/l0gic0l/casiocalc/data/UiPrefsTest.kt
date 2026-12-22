package com.l0gic0l.casiocalc.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiPrefsTest {
    private val json = StateJson

    /** Before the split, one Particles switch covered both; switching it off must still mean no sparkles. */
    @Test fun answerSparklesFollowTheOldParticlesSwitch() {
        val old = json.decodeFromString<UiPrefs>("""{"particles":false}""")
        assertFalse(old.showHomeParticles)
        assertFalse(old.showResultParticles)
        assertTrue(UiPrefs().showResultParticles)
        // Once set, the two are independent, and survive a save.
        val split = json.decodeFromString<UiPrefs>(json.encodeToString(UiPrefs.serializer(), old.copy(resultParticles = true)))
        assertFalse(split.showHomeParticles)
        assertTrue(split.showResultParticles)
        assertFalse(split.copy(reduceMotion = true).showResultParticles)
    }

    @Test fun oldPrefsHaveNothingHidden() {
        assertEquals(emptySet<String>(), json.decodeFromString<UiPrefs>("""{"particles":false}""").hiddenApps)
    }

    /** Settings saved by 1.0.0 keep their look: the new choices start at their defaults. */
    @Test fun oldPrefsGetTheDefaults() {
        val old = json.decodeFromString<UiPrefs>("""{"theme":"DARK","accent":"ROSE","keyShape":"PILL","particles":true}""")
        assertEquals(UiPrefs(theme = old.theme, accent = AccentColor.ROSE, keyShape = KeyShape.PILL, particles = true), old)
        assertEquals(MenuBackground.SPARKS, old.menuBackground)
        assertEquals(MenuBackground.NONE, old.copy(particles = false).menuBackground)
        assertEquals(MenuBackground.WAVES, old.copy(particles = false, background = MenuBackground.WAVES).menuBackground)
    }

    /** A choice this version does not know must not lose the rest of the settings. */
    @Test fun unknownChoicesFallBack() {
        val newer = json.decodeFromString<UiPrefs>("""{"accent":"ULTRAVIOLET","motionSpeed":"WARP","keepScreenOn":true,"someday":1}""")
        assertEquals(UiPrefs(keepScreenOn = true), newer)
    }

    @Test fun customAccentTurnsByItsOwnHue() {
        assertEquals(33f, UiPrefs(accent = AccentColor.CUSTOM, customHue = 33f).accentHue, 0f)
        assertEquals(AccentColor.TEAL.hueShift, UiPrefs(accent = AccentColor.TEAL, customHue = 33f).accentHue, 0f)
    }
}
