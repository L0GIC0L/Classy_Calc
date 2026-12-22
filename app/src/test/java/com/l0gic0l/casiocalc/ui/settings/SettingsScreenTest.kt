package com.l0gic0l.casiocalc.ui.settings

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.AnswerMotion
import com.l0gic0l.casiocalc.data.HapticStrength
import com.l0gic0l.casiocalc.data.KeyShape
import com.l0gic0l.casiocalc.data.LookPreset
import com.l0gic0l.casiocalc.math.eval.DisplayFormat
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val vm by lazy { CalcViewModel(ApplicationProvider.getApplicationContext<Application>()) }
    private val noActions = SettingsActions({}, {}, {}, {}, {})
    private fun pages() = settingsPages(vm, noActions, "1.0")

    private fun page(id: String) = compose.setContent { CasioCalcTheme(vm.prefs) { SettingsPageScreen(vm, id, {}) } }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun everyPageOpensFromTheList() {
        var open by mutableStateOf<String?>(null)
        compose.setContent {
            CasioCalcTheme(vm.prefs) {
                val id = open
                if (id == null) SettingsScreen(vm, {}, onOpen = { open = it }) else key(id) { SettingsPageScreen(vm, id, {}) }
            }
        }
        for (p in pages()) {
            tap(p.title)
            assertEquals(p.id, open)
            // The About page's first row carries the version, which differs here.
            assertTrue(p.id, compose.onAllNodesWithText(p.groups.first().rows.first().title.removeSuffix(" 1.0"), substring = true).fetchSemanticsNodes().isNotEmpty())
            open = null
            compose.waitForIdle()
        }
    }

    @Test
    fun everySettingIsFoundByItsTitle() {
        for (p in pages()) for (row in p.groups.flatMap { it.rows }) {
            assertTrue(row.title, findSettings(pages(), row.title).any { (_, rows) -> rows.any { it.title == row.title } })
        }
        assertEquals(listOf("Look"), findSettings(pages(), "accent color").map { it.first.title })
        assertTrue(findSettings(pages(), "terminal").single().second.single().title == "Ready-made looks")
        assertTrue(findSettings(pages(), "no such thing").isEmpty())
    }

    @Test
    fun titlesAreUnique() {
        // The same title twice would leave a search with two rows nobody can tell apart.
        for (p in pages()) assertEquals(p.groups.flatMap { it.rows }.map { it.title }.distinct().size, p.groups.sumOf { it.rows.size })
    }

    @Test
    fun aSettingCanBeChangedInTheSearch() {
        compose.setContent { CasioCalcTheme(vm.prefs) { SettingsScreen(vm, {}) } }
        compose.onNodeWithText("Search settings").performClick()
        compose.onNodeWithContentDescription("Search settings").performTextInput("key shape")
        compose.onNodeWithText("Pill").performClick()
        assertEquals(KeyShape.PILL, vm.prefs.keyShape)
    }

    @Test
    fun theDisplayTakesDigitsOnlyWhereItHasAny() {
        page("calc")
        compose.onNodeWithContentDescription("Digits").assertDoesNotExist()
        tap("Fix")
        compose.onNodeWithContentDescription("Digits").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(3f) }
        assertEquals(DisplayFormat(DisplayFormat.Kind.FIX, 3), vm.settings.display)
        // Ten significant digits are Sci 0, as on the calculator.
        tap("Sci")
        compose.onNodeWithContentDescription("Digits").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(10f) }
        assertEquals(DisplayFormat(DisplayFormat.Kind.SCI, 0), vm.settings.display)
        tap("Norm 2")
        assertEquals(DisplayFormat.Kind.NORM2, vm.settings.display.kind)
    }

    @Test
    fun motionPageChangesTheAnswers() {
        page("motion")
        tap("Flip")
        assertEquals(AnswerMotion.FLIP, vm.prefs.answerMotion)
        tap("Answer sparkles")
        assertFalse(vm.prefs.answerSparkles)
        // The background of the menu has a setting of its own.
        assertTrue(vm.prefs.showHomeParticles)
        tap("Reduce motion")
        assertTrue(vm.prefs.reduceMotion)
    }

    @Test
    fun vibrationStrengthGoesWithVibration() {
        page("keypad")
        tap("Strong")
        assertEquals(HapticStrength.STRONG, vm.prefs.hapticStrength)
        tap("Key vibration")
        assertFalse(vm.prefs.haptics)
        compose.onNodeWithText("Vibration strength").assertDoesNotExist()
    }

    @Test
    fun aLookSetsSeveralThingsAndNothingElse() {
        vm.updatePrefs { it.copy(hiddenApps = setOf("ohm"), historyLimit = 200) }
        page("look")
        compose.onNodeWithText("Paper").performScrollTo().performClick()
        assertEquals(LookPreset.PAPER.applyTo(vm.prefs), vm.prefs)
        assertEquals(setOf("ohm"), vm.prefs.hiddenApps)
        assertEquals(200, vm.prefs.historyLimit)
    }

    @Test
    fun theKeypadPreviewTypes() {
        page("keypad")
        compose.onNodeWithText("Try the keys").assertIsDisplayed()
        compose.onNodeWithText("7").performClick()
        compose.onNodeWithText("Try the keys").assertDoesNotExist()
    }

    @Test
    fun resetAsksFirst() {
        vm.updatePrefs { it.copy(keyShape = KeyShape.SQUARE) }
        page("data")
        tap("Reset settings")
        assertEquals(KeyShape.SQUARE, vm.prefs.keyShape)
        compose.onNodeWithText("Reset").performClick()
        assertEquals(KeyShape.ROUNDED, vm.prefs.keyShape)
    }

    @Test
    fun subAppsCanBeHiddenAndStarred() {
        page("menu")
        tap("Sub-apps on the menu")
        compose.onNodeWithText("Graph").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Table in the favourites").performScrollTo().performClick()
        assertEquals(setOf("graph"), vm.prefs.hiddenApps)
        assertEquals(listOf("table"), vm.prefs.favourites)
    }

    @Test
    fun startScreenIsPickedFromEverySubApp() {
        page("menu")
        tap("Open the app on")
        compose.onNodeWithText("Statistics").performClick()
        assertEquals("stat", vm.prefs.startId)
        assertEquals(1, compose.onAllNodesWithText("Statistics").fetchSemanticsNodes().size)
    }
}
