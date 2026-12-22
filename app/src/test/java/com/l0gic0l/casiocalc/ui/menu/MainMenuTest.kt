package com.l0gic0l.casiocalc.ui.menu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasScrollToNodeAction
import com.l0gic0l.casiocalc.data.MenuLayout
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class MainMenuTest {
    @get:Rule val compose = createComposeRule()
    private var prefs by mutableStateOf(UiPrefs(dynamicColor = false))
    private val opened = mutableListOf<String>()

    private fun menu() = compose.setContent {
        CasioCalcTheme(prefs) { MainMenuScreen(prefs, "Deg", onPrefs = { prefs = it(prefs) }, onOpen = { opened += it }) }
    }

    @Test fun searchOpensACalculatorInsideAGroup() {
        menu()
        compose.onNodeWithText("Search $calculatorCount calculators").performClick()
        compose.onNodeWithContentDescription("Search calculators").performTextInput("dew")
        compose.onNodeWithText("Humidity and dew point").performClick()
        assertEquals(listOf("tool/dewpoint"), opened)
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithText("loan").performClick()
        compose.onNodeWithText("Financial").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close search").performClick()
        compose.onNodeWithText("Run-Matrix").assertIsDisplayed()
    }

    @Test fun longPressPinsAndHides() {
        menu()
        compose.onNodeWithText("Graph").performTouchInput { longClick() }
        compose.onNodeWithText("Add to favourites").performClick()
        assertEquals(listOf("graph"), prefs.favourites)
        compose.waitForIdle()
        // The chip and the heading.
        assertEquals(2, compose.onAllNodesWithText("Favourites").fetchSemanticsNodes().size)
        compose.onNodeWithText("Table").performTouchInput { longClick() }
        compose.onNodeWithText("Hide from the menu").performClick()
        assertEquals(setOf("table"), prefs.hiddenApps)
        compose.onNodeWithText("Equation").performTouchInput { longClick() }
        compose.onNodeWithText("Start the app here").performClick()
        assertEquals("equation", prefs.startId)
    }

    @Test fun chipsJumpToTheirSection() {
        menu()
        compose.onNodeWithText("Electronics").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Resistor codes").assertIsDisplayed()
    }

    /** The section on the screen always has its chip in sight. */
    @Test fun chipsFollowTheMenu() {
        menu()
        fun chip(title: String) = compose.onNode(hasText(title) and hasClickAction())
        chip("Science").assertIsNotDisplayed()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Planets"))
        compose.waitForIdle()
        chip("Science").assertIsDisplayed()
        chip("Calculator").assertIsNotDisplayed()
    }

    @Test fun everyLayoutReachesTheLastTile() {
        menu()
        for (layout in MenuLayout.entries) {
            prefs = prefs.copy(menuLayout = layout)
            compose.waitForIdle()
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Photography"))
            compose.onNodeWithText("Photography").assertIsDisplayed()
        }
    }
}
